package com.thepoo7an.unimate.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.thepoo7an.unimate.MainActivity
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler
import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.data.preferences.SettingsDataStore
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.FocusSummaryBuilder
import com.thepoo7an.unimate.domain.planning.StudyPlanBuilder
import com.thepoo7an.unimate.presentation.focus.FocusTimerActionReceiver
import com.thepoo7an.unimate.presentation.focus.FocusTimerNotificationHelper
import com.thepoo7an.unimate.presentation.util.PersianDigits
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * Home screen widget showing the next class (with room and time), nearest exam countdown,
 * today's focus study minutes, and a quick button to start/pause the Pomodoro timer.
 */
@AndroidEntryPoint
class UniMateWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var semesterDao: SemesterDao

    @Inject
    lateinit var courseDao: CourseDao

    @Inject
    lateinit var sessionDao: ClassSessionDao

    @Inject
    lateinit var assessmentDao: AssessmentDao

    @Inject
    lateinit var focusSessionStore: FocusSessionStore

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = loadSnapshot(context)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, buildViews(context, snapshot))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val prefs = settingsDataStore.preferencesFlow.first()
        val lang = prefs.language
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()

        val activeSemester = semesterDao.observeActive().first()?.toDomain()
        val courses = if (activeSemester != null) {
            courseDao.observeBySemester(activeSemester.id).first()
                .map { it.toDomain() }
                .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
        } else {
            emptyList()
        }
        val courseMap = courses.associateBy { it.id }

        val sessions = sessionDao.observeAll().first().map { it.toDomain() }
        val nextClass = if (activeSemester != null && courses.isNotEmpty()) {
            val semesterStart = Instant.ofEpochMilli(activeSemester.startDate).atZone(zone).toLocalDate()
            sessions.mapNotNull { session ->
                val course = courseMap[session.courseId] ?: return@mapNotNull null
                val window = ClassScheduleAlarmScheduler.nextSessionWindowMillis(
                    dayOfWeekIndex = session.dayOfWeek,
                    startMinutes = session.startTime,
                    endMinutes = session.endTime,
                    weekType = session.weekType,
                    semesterStartDate = semesterStart,
                    nowMillis = now,
                    zone = zone
                ) ?: return@mapNotNull null
                Triple(window.startMillis, course.name, session)
            }.minByOrNull { it.first }
        } else {
            null
        }

        val exams = assessmentDao.observeAll().first()
            .map { it.toDomain() }
            .filter { it.deletedAt == null && it.score == null }
        val nearestExam = exams.mapNotNull { exam ->
            val days = StudyPlanBuilder.daysUntil(exam.date, now, zone)
            if (days < 0) return@mapNotNull null
            val courseName = courseMap[exam.courseId]?.name ?: return@mapNotNull null
            Triple(days, courseName, exam.title)
        }.minByOrNull { it.first }

        val focusSessions = focusSessionStore.getAll()
        val focusSummary = FocusSummaryBuilder.summarize(focusSessions, now, zone)
        val timerState = focusSessionStore.readTimerState()
        val isRunning = timerState.endAtMillis != null && timerState.endAtMillis > now

        return WidgetSnapshot(
            language = lang,
            nextClassTitle = nextClass?.second ?: context.getString(R.string.widget_no_class),
            nextClassMeta = nextClass?.let { (startMillis, _, session) ->
                val startTime = Instant.ofEpochMilli(startMillis).atZone(zone)
                val timeStr = PersianDigits.format("%02d:%02d".format(startTime.hour, startTime.minute), lang)
                if (session.location.isNotBlank()) {
                    "$timeStr • ${session.location}"
                } else {
                    timeStr
                }
            } ?: context.getString(R.string.widget_open_to_manage),
            examPillText = nearestExam?.let { (days, courseName, _) ->
                val daysStr = PersianDigits.formatNumber(days, lang)
                if (days == 0L) {
                    context.getString(R.string.widget_exam_today, courseName)
                } else {
                    context.getString(R.string.widget_exam_in_days, courseName, daysStr)
                }
            } ?: context.getString(R.string.widget_no_exam),
            todayFocusText = context.getString(
                R.string.widget_focus_today,
                PersianDigits.formatNumber(focusSummary.todayMinutes, lang)
            ),
            focusButtonLabel = context.getString(
                if (isRunning) R.string.focus_pause else R.string.widget_start_focus
            )
        )
    }

    private fun buildViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_unimate)
        views.setTextViewText(R.id.widget_brand, context.getString(R.string.app_name))
        views.setTextViewText(R.id.widget_next_class_title, snapshot.nextClassTitle)
        views.setTextViewText(R.id.widget_next_class_meta, snapshot.nextClassMeta)
        views.setTextViewText(R.id.widget_next_exam_pill, snapshot.examPillText)
        views.setTextViewText(R.id.widget_focus_pill, snapshot.todayFocusText)
        views.setTextViewText(R.id.widget_focus_button, snapshot.focusButtonLabel)

        val openAppIntent = PendingIntent.getActivity(
            context,
            5101,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)

        val toggleFocusIntent = PendingIntent.getBroadcast(
            context,
            5102,
            Intent(context, FocusTimerActionReceiver::class.java).apply {
                action = FocusTimerNotificationHelper.ACTION_FOCUS_TOGGLE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_focus_button, toggleFocusIntent)
        return views
    }

    private data class WidgetSnapshot(
        val language: AppLanguage,
        val nextClassTitle: String,
        val nextClassMeta: String,
        val examPillText: String,
        val todayFocusText: String,
        val focusButtonLabel: String
    )
}
