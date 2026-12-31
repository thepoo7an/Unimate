package com.thepoo7an.unimate.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.data.preferences.SettingsDataStore
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.notification.ClassScheduleSync
import com.thepoo7an.unimate.widget.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SessionWindow(
    val startMillis: Long,
    val endMillis: Long
)

/**
 * Schedules Doze-safe weekly alarms for:
 *  - Pre-class reminders (configurable lead time before class start)
 *  - Post-class attendance prompts with Present / Absent action buttons
 *  - Auto-DND activation at class start and restoration at class end
 */
@Singleton
class ClassScheduleAlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val sessionDao: ClassSessionDao,
    private val assessmentDao: AssessmentDao,
    private val settingsDataStore: SettingsDataStore
) : ClassScheduleSync {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override suspend fun rescheduleAll() = rescheduleAll(System.currentTimeMillis())

    override fun refreshWidget() {
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun rescheduleAll(nowMillis: Long) {
        val prefs = settingsDataStore.preferencesFlow.first()
        val activeSemester = semesterDao.observeActive().first()?.toDomain()
        val allSessions = sessionDao.observeAll().first().map { it.toDomain() }

        // Always cancel old alarms for known sessions first so toggles take effect immediately.
        allSessions.forEach { cancelSession(it.id) }

        if (activeSemester == null) return
        if (!prefs.classRemindersEnabled && !prefs.autoDndEnabled) return

        val courses = courseDao.observeBySemester(activeSemester.id).first()
            .map { it.toDomain() }
            .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
            .associateBy { it.id }

        val zone = ZoneId.systemDefault()
        val semesterStartDate = Instant.ofEpochMilli(activeSemester.startDate).atZone(zone).toLocalDate()

        for (session in allSessions) {
            val course = courses[session.courseId] ?: continue
            val window = nextSessionWindowMillis(
                dayOfWeekIndex = session.dayOfWeek,
                startMinutes = session.startTime,
                endMinutes = session.endTime,
                weekType = session.weekType,
                semesterStartDate = semesterStartDate,
                nowMillis = nowMillis,
                zone = zone
            ) ?: continue

            if (prefs.classRemindersEnabled) {
                val reminderAt = window.startMillis - (prefs.classReminderMinutesBefore * 60_000L)
                if (reminderAt > nowMillis) {
                    scheduleClassBroadcast(
                        action = ACTION_CLASS_REMINDER,
                        requestCode = requestCode(RC_PREFIX_REMINDER, session.id),
                        triggerAtMillis = reminderAt,
                        session = session,
                        courseName = course.name
                    )
                }
                if (window.endMillis > nowMillis) {
                    scheduleClassBroadcast(
                        action = ACTION_CLASS_ATTENDANCE_PROMPT,
                        requestCode = requestCode(RC_PREFIX_ATTENDANCE, session.id),
                        triggerAtMillis = window.endMillis,
                        session = session,
                        courseName = course.name
                    )
                }
            }

            if (prefs.autoDndEnabled) {
                if (window.startMillis > nowMillis) {
                    scheduleDndBroadcast(
                        action = ACTION_DND_START,
                        requestCode = requestCode(RC_PREFIX_DND_START, session.id),
                        triggerAtMillis = window.startMillis,
                        sessionId = session.id
                    )
                }
                if (window.endMillis > nowMillis) {
                    scheduleDndBroadcast(
                        action = ACTION_DND_END,
                        requestCode = requestCode(RC_PREFIX_DND_END, session.id),
                        triggerAtMillis = window.endMillis,
                        sessionId = session.id
                    )
                }
            }
        }

        // Schedule offline exam-eve study reminders for upcoming ungraded exams.
        val allAssessments = assessmentDao.observeAll().first().map { it.toDomain() }
        for (exam in allAssessments) {
            cancelBroadcast(
                ClassNotificationReceiver::class.java,
                ACTION_EXAM_EVE_REMINDER,
                requestCode(RC_PREFIX_EXAM_EVE, exam.id)
            )
            if (!prefs.classRemindersEnabled) continue
            if (exam.deletedAt != null || exam.score != null) continue
            if (exam.type != AssessmentType.FINAL && exam.type != AssessmentType.MIDTERM && exam.type != AssessmentType.QUIZ) continue
            val course = courses[exam.courseId] ?: continue
            val triggerAt = computeExamEveReminderMillis(
                examDateMillis = exam.date,
                examStartMinutes = exam.startTime,
                nowMillis = nowMillis,
                zone = zone
            ) ?: continue
            scheduleExamEveBroadcast(
                requestCode = requestCode(RC_PREFIX_EXAM_EVE, exam.id),
                triggerAtMillis = triggerAt,
                examId = exam.id,
                courseName = course.name,
                examTitle = exam.title
            )
        }
    }

    override fun cancelSession(sessionId: String) {
        cancelBroadcast(ClassNotificationReceiver::class.java, ACTION_CLASS_REMINDER, requestCode(RC_PREFIX_REMINDER, sessionId))
        cancelBroadcast(ClassNotificationReceiver::class.java, ACTION_CLASS_ATTENDANCE_PROMPT, requestCode(RC_PREFIX_ATTENDANCE, sessionId))
        cancelBroadcast(AutoDndReceiver::class.java, ACTION_DND_START, requestCode(RC_PREFIX_DND_START, sessionId))
        cancelBroadcast(AutoDndReceiver::class.java, ACTION_DND_END, requestCode(RC_PREFIX_DND_END, sessionId))
    }

    private fun scheduleClassBroadcast(
        action: String,
        requestCode: Int,
        triggerAtMillis: Long,
        session: ClassSession,
        courseName: String
    ) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ClassNotificationReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SESSION_ID, session.id)
            putExtra(EXTRA_COURSE_ID, session.courseId)
            putExtra(EXTRA_COURSE_NAME, courseName)
            putExtra(EXTRA_LOCATION, session.location)
            putExtra(EXTRA_START_TIME, session.startTime)
            putExtra(EXTRA_END_TIME, session.endTime)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun scheduleExamEveBroadcast(
        requestCode: Int,
        triggerAtMillis: Long,
        examId: String,
        courseName: String,
        examTitle: String
    ) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ClassNotificationReceiver::class.java).apply {
            action = ACTION_EXAM_EVE_REMINDER
            putExtra(EXTRA_EXAM_ID, examId)
            putExtra(EXTRA_COURSE_NAME, courseName)
            putExtra(EXTRA_EXAM_TITLE, examTitle)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun scheduleDndBroadcast(
        action: String,
        requestCode: Int,
        triggerAtMillis: Long,
        sessionId: String
    ) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AutoDndReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SESSION_ID, sessionId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun cancelBroadcast(target: Class<*>, action: String, requestCode: Int) {
        val manager = alarmManager ?: return
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, target).apply { this.action = action },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun requestCode(prefix: Int, sessionId: String): Int =
        prefix xor (sessionId.hashCode() and 0x00FF_FFFF)

    companion object {
        const val ACTION_CLASS_REMINDER = "com.thepoo7an.unimate.ACTION_CLASS_REMINDER"
        const val ACTION_CLASS_ATTENDANCE_PROMPT = "com.thepoo7an.unimate.ACTION_CLASS_ATTENDANCE_PROMPT"
        const val ACTION_MARK_ATTENDANCE = "com.thepoo7an.unimate.ACTION_MARK_ATTENDANCE"
        const val ACTION_DND_START = "com.thepoo7an.unimate.ACTION_DND_START"
        const val ACTION_DND_END = "com.thepoo7an.unimate.ACTION_DND_END"
        const val ACTION_EXAM_EVE_REMINDER = "com.thepoo7an.unimate.ACTION_EXAM_EVE_REMINDER"

        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_EXAM_TITLE = "extra_exam_title"
        const val EXTRA_COURSE_ID = "extra_course_id"
        const val EXTRA_COURSE_NAME = "extra_course_name"
        const val EXTRA_LOCATION = "extra_location"
        const val EXTRA_START_TIME = "extra_start_time"
        const val EXTRA_END_TIME = "extra_end_time"
        const val EXTRA_ATTENDANCE_STATUS = "extra_attendance_status"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        private const val RC_PREFIX_REMINDER = 0x1100_0000
        private const val RC_PREFIX_ATTENDANCE = 0x2200_0000
        private const val RC_PREFIX_DND_START = 0x3300_0000
        private const val RC_PREFIX_DND_END = 0x4400_0000
        private const val RC_PREFIX_EXAM_EVE = 0x5500_0000

        private val ACADEMIC_DAYS = listOf(
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )

        /**
         * Returns the next upcoming [SessionWindow] whose end time is strictly after [nowMillis],
         * respecting Saturday-first academic day indexing and ODD/EVEN academic weeks relative to
         * [semesterStartDate].
         */
        fun nextSessionWindowMillis(
            dayOfWeekIndex: Int,
            startMinutes: Int,
            endMinutes: Int,
            weekType: WeekType,
            semesterStartDate: LocalDate,
            nowMillis: Long,
            zone: ZoneId = ZoneId.systemDefault()
        ): SessionWindow? {
            val targetDay = ACADEMIC_DAYS.getOrNull(dayOfWeekIndex) ?: return null
            val startTime = LocalTime.of((startMinutes / 60).coerceIn(0, 23), (startMinutes % 60).coerceIn(0, 59))
            val endTime = LocalTime.of(
                ((endMinutes.coerceAtMost(1439)) / 60).coerceIn(0, 23),
                ((endMinutes.coerceAtMost(1439)) % 60).coerceIn(0, 59)
            )
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val startWeekMondayOrSaturday = alignToSaturdayStart(semesterStartDate)

            for (offset in 0L..28L) {
                val candidateDate = today.plusDays(offset)
                if (candidateDate.dayOfWeek != targetDay) continue
                if (weekType != WeekType.EVERY) {
                    val candidateWeekStart = alignToSaturdayStart(candidateDate)
                    val weekIndex = ChronoUnit.WEEKS.between(startWeekMondayOrSaturday, candidateWeekStart)
                    val isOddWeek = Math.floorMod(weekIndex, 2L) == 0L
                    if (weekType == WeekType.ODD && !isOddWeek) continue
                    if (weekType == WeekType.EVEN && isOddWeek) continue
                }
                val startMillis = ZonedDateTime.of(candidateDate, startTime, zone).toInstant().toEpochMilli()
                val endMillis = if (endMinutes >= 1440) {
                    ZonedDateTime.of(candidateDate.plusDays(1), LocalTime.MIDNIGHT, zone).toInstant().toEpochMilli()
                } else {
                    ZonedDateTime.of(candidateDate, endTime, zone).toInstant().toEpochMilli()
                }
                if (endMillis > nowMillis) {
                    return SessionWindow(startMillis = startMillis, endMillis = endMillis)
                }
            }
            return null
        }

        private fun alignToSaturdayStart(date: LocalDate): LocalDate {
            val daysSinceSaturday = (date.dayOfWeek.value + 1) % 7
            return date.minusDays(daysSinceSaturday.toLong())
        }

        /**
         * Computes the offline exam-eve study reminder trigger time: 19:00 the evening before the exam,
         * or 3 hours before exam start if 19:00 has already passed (returns null if exam already started/passed).
         */
        fun computeExamEveReminderMillis(
            examDateMillis: Long,
            examStartMinutes: Int,
            nowMillis: Long,
            zone: ZoneId = ZoneId.systemDefault()
        ): Long? {
            val examDate = Instant.ofEpochMilli(examDateMillis).atZone(zone).toLocalDate()
            val startHour = (examStartMinutes / 60).coerceIn(0, 23)
            val startMin = (examStartMinutes % 60).coerceIn(0, 59)
            val examStartMillis = ZonedDateTime.of(examDate, LocalTime.of(startHour, startMin), zone)
                .toInstant()
                .toEpochMilli()
            if (examStartMillis <= nowMillis) return null

            val eveAtSevenPm = ZonedDateTime.of(examDate.minusDays(1), LocalTime.of(19, 0), zone)
                .toInstant()
                .toEpochMilli()
            if (eveAtSevenPm > nowMillis && eveAtSevenPm < examStartMillis) return eveAtSevenPm

            val threeHoursBefore = examStartMillis - 3L * 3_600_000L
            return if (threeHoursBefore > nowMillis) threeHoursBefore else null
        }
    }
}
