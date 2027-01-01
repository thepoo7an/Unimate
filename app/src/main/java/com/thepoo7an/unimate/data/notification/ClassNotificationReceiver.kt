package com.thepoo7an.unimate.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.thepoo7an.unimate.MainActivity
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Posts pre-class reminders and post-class attendance prompts with interactive
 * Present / Absent buttons that write directly to Room without opening the app.
 */
@AndroidEntryPoint
class ClassNotificationReceiver : BroadcastReceiver() {

    @Inject
    lateinit var attendanceDao: AttendanceDao

    @Inject
    lateinit var scheduler: ClassScheduleAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ClassScheduleAlarmScheduler.ACTION_CLASS_REMINDER -> {
                        showPreClassReminder(context, intent)
                        scheduler.rescheduleAll()
                    }
                    ClassScheduleAlarmScheduler.ACTION_CLASS_ATTENDANCE_PROMPT -> {
                        showAttendancePrompt(context, intent)
                        scheduler.rescheduleAll()
                    }
                    ClassScheduleAlarmScheduler.ACTION_MARK_ATTENDANCE -> {
                        recordQuickAttendance(context, intent)
                    }
                    ClassScheduleAlarmScheduler.ACTION_EXAM_EVE_REMINDER -> {
                        showExamEveReminder(context, intent)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showPreClassReminder(context: Context, intent: Intent) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val sessionId = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_SESSION_ID) ?: return
        val courseName = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_NAME).orEmpty()
            .ifBlank { context.getString(R.string.notification_class_fallback_title) }
        val location = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_LOCATION).orEmpty()
        val startTime = intent.getIntExtra(ClassScheduleAlarmScheduler.EXTRA_START_TIME, 0)
        val timeText = "%02d:%02d".format(startTime / 60, startTime % 60)

        val body = if (location.isNotBlank()) {
            context.getString(R.string.notification_class_upcoming_body_room, timeText, location)
        } else {
            context.getString(R.string.notification_class_upcoming_body, timeText)
        }

        val notificationId = sessionId.hashCode() xor 0x1000
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(courseName)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, notificationId))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked before posting.
        }
    }

    private fun showExamEveReminder(context: Context, intent: Intent) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val examId = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_EXAM_ID) ?: return
        val courseName = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_NAME).orEmpty()
            .ifBlank { context.getString(R.string.notification_class_fallback_title) }
        val examTitle = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_EXAM_TITLE).orEmpty()
        val label = if (examTitle.isNotBlank()) "$courseName — $examTitle" else courseName

        val notificationId = examId.hashCode() xor 0x3000
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(R.string.notification_exam_eve_title, label))
            .setContentText(context.getString(R.string.notification_exam_eve_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, notificationId))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked before posting.
        }
    }

    private fun showAttendancePrompt(context: Context, intent: Intent) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val sessionId = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_SESSION_ID) ?: return
        val courseId = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_ID) ?: return
        val courseName = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_NAME).orEmpty()
            .ifBlank { context.getString(R.string.notification_class_fallback_title) }

        val notificationId = sessionId.hashCode() xor 0x2000

        val presentIntent = PendingIntent.getBroadcast(
            context,
            notificationId xor 1,
            Intent(context, ClassNotificationReceiver::class.java).apply {
                action = ClassScheduleAlarmScheduler.ACTION_MARK_ATTENDANCE
                putExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_ID, courseId)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_NAME, courseName)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_ATTENDANCE_STATUS, AttendanceStatus.PRESENT.name)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val absentIntent = PendingIntent.getBroadcast(
            context,
            notificationId xor 2,
            Intent(context, ClassNotificationReceiver::class.java).apply {
                action = ClassScheduleAlarmScheduler.ACTION_MARK_ATTENDANCE
                putExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_ID, courseId)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_NAME, courseName)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_ATTENDANCE_STATUS, AttendanceStatus.ABSENT.name)
                putExtra(ClassScheduleAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(R.string.notification_attendance_title, courseName))
            .setContentText(context.getString(R.string.notification_attendance_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, notificationId))
            .addAction(0, context.getString(R.string.attendance_present), presentIntent)
            .addAction(0, context.getString(R.string.attendance_absent), absentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked before posting.
        }
    }

    private suspend fun recordQuickAttendance(context: Context, intent: Intent) {
        val courseId = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_COURSE_ID) ?: return
        val statusRaw = intent.getStringExtra(ClassScheduleAlarmScheduler.EXTRA_ATTENDANCE_STATUS) ?: return
        val status = runCatching { AttendanceStatus.valueOf(statusRaw) }.getOrNull() ?: return
        val notificationId = intent.getIntExtra(ClassScheduleAlarmScheduler.EXTRA_NOTIFICATION_ID, 0)
        val now = System.currentTimeMillis()

        attendanceDao.upsert(
            AttendanceEntity(
                id = UUID.randomUUID().toString(),
                courseId = courseId,
                date = now,
                status = status,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )

        if (notificationId != 0) {
            runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
        }
        WidgetUpdater.requestUpdate(context)
    }

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_classes_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_classes_desc)
            }
        )
    }

    companion object {
        const val CHANNEL_ID = "unimate_class_reminders"
    }
}
