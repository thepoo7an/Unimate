package com.thepoo7an.unimate.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.thepoo7an.unimate.MainActivity
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.data.preferences.SettingsDataStore
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.StudyPlanBuilder
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.ceil

/**
 * Dedicated home screen widget showing the next upcoming ungraded exam with its date,
 * time/location, and live days/hours countdown badge.
 */
@AndroidEntryPoint
class ExamCountdownWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var semesterDao: SemesterDao

    @Inject
    lateinit var courseDao: CourseDao

    @Inject
    lateinit var assessmentDao: AssessmentDao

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

    private suspend fun loadSnapshot(context: Context): ExamCountdownSnapshot {
        val prefs = settingsDataStore.preferencesFlow.first()
        val lang = prefs.language
        val calendarType = prefs.calendarType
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

        val nearest = assessmentDao.observeAll().first()
            .map { it.toDomain() }
            .filter { it.deletedAt == null && it.score == null }
            .mapNotNull { exam ->
                val course = courseMap[exam.courseId] ?: return@mapNotNull null
                val startMillis = exam.date + (exam.startTime.coerceAtLeast(0) * 60_000L)
                if (startMillis < now - 3L * 3_600_000L) return@mapNotNull null
                val days = StudyPlanBuilder.daysUntil(exam.date, now, zone)
                val hours = ceil(((startMillis - now).coerceAtLeast(0L)) / 3_600_000.0).toInt()
                Triple(startMillis, Pair(days, hours), Pair(course.name, exam))
            }
            .minByOrNull { it.first }

        if (nearest == null) {
            return ExamCountdownSnapshot(
                courseName = context.getString(R.string.exam_widget_empty_title),
                metaText = context.getString(R.string.exam_widget_empty_desc),
                countdownText = "—",
                isUrgent = false
            )
        }

        val (_, counts, info) = nearest
        val (days, hours) = counts
        val (courseName, exam) = info
        val isUrgent = hours <= 48

        val countdownText = when {
            hours <= 0 -> context.getString(R.string.exam_widget_today)
            hours <= 48 -> context.getString(
                R.string.exam_widget_hours_left,
                PersianDigits.formatNumber(hours, lang)
            )
            days == 0L -> context.getString(R.string.exam_widget_today)
            else -> context.getString(
                R.string.exam_widget_days_left,
                PersianDigits.formatNumber(days, lang)
            )
        }

        val dateText = JalaliDateFormatter.formatDate(exam.date, lang, calendarType)
        val timeText = if (exam.startTime >= 0) {
            val mins = exam.startTime.coerceIn(0, 1439)
            PersianDigits.format("%02d:%02d".format(mins / 60, mins % 60), lang)
        } else {
            ""
        }
        val metaParts = buildList {
            if (exam.title.isNotBlank()) add(exam.title)
            add(if (timeText.isNotBlank()) "$dateText ($timeText)" else dateText)
            if (exam.location.isNotBlank()) add(exam.location)
        }

        return ExamCountdownSnapshot(
            courseName = courseName,
            metaText = metaParts.joinToString(" • "),
            countdownText = countdownText,
            isUrgent = isUrgent
        )
    }

    private fun buildViews(context: Context, snapshot: ExamCountdownSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_exam_countdown)
        views.setTextViewText(R.id.exam_widget_label, context.getString(R.string.exam_widget_title))
        views.setTextViewText(R.id.exam_widget_course_name, snapshot.courseName)
        views.setTextViewText(R.id.exam_widget_meta, snapshot.metaText)
        views.setTextViewText(R.id.exam_widget_countdown_pill, snapshot.countdownText)
        views.setInt(
            R.id.exam_widget_countdown_pill,
            "setBackgroundResource",
            if (snapshot.isUrgent) R.drawable.widget_pill_urgent else R.drawable.widget_pill_bg
        )
        views.setTextColor(
            R.id.exam_widget_countdown_pill,
            if (snapshot.isUrgent) Color.parseColor("#FFE4E6") else Color.parseColor("#E2EEFF")
        )

        val openAppIntent = PendingIntent.getActivity(
            context,
            5201,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.exam_widget_root, openAppIntent)
        return views
    }

    private data class ExamCountdownSnapshot(
        val courseName: String,
        val metaText: String,
        val countdownText: String,
        val isUrgent: Boolean
    )
}
