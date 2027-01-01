package com.thepoo7an.unimate.presentation.focus

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.thepoo7an.unimate.MainActivity
import com.thepoo7an.unimate.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shows an ongoing silent countdown notification while a Pomodoro session is active
 * (with Pause/Resume, Save & Finish, and Reset actions) and schedules a completion alarm.
 */
@Singleton
class FocusTimerNotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val notificationManager: NotificationManager?
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun updateNotification(state: FocusTimerState, courseName: String? = null) {
        val endAt = state.endAtMillis
        val isIdleFullWork = !state.running &&
            state.mode == FocusMode.WORK &&
            state.remainingSeconds == FocusTimerController.WORK_SECONDS

        if (isIdleFullWork) {
            cancelNotification()
            cancelCompletionAlarm()
            return
        }

        if (endAt != null) {
            scheduleCompletionAlarm(endAt, state.mode)
        } else {
            cancelCompletionAlarm()
        }

        ensureChannels()
        if (!canPostNotifications()) return

        val contentIntent = PendingIntent.getActivity(
            context,
            REQ_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ROUTE, "calendar")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = actionPendingIntent(ACTION_FOCUS_TOGGLE, REQ_TOGGLE)
        val finishIntent = actionPendingIntent(ACTION_FOCUS_FINISH, REQ_FINISH)
        val resetIntent = actionPendingIntent(ACTION_FOCUS_RESET, REQ_RESET)

        val titleRes = if (state.mode == FocusMode.WORK) {
            R.string.focus_notif_work_title
        } else {
            R.string.focus_notif_break_title
        }
        val subtitle = when {
            !courseName.isNullOrBlank() -> courseName
            state.running -> context.getString(R.string.focus_notif_running)
            else -> context.getString(R.string.focus_notif_paused)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(titleRes))
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setOngoing(state.running)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                context.getString(if (state.running) R.string.focus_pause else R.string.focus_start),
                toggleIntent
            )
            .addAction(
                0,
                context.getString(R.string.focus_save_finish),
                finishIntent
            )
            .addAction(
                0,
                context.getString(R.string.focus_reset),
                resetIntent
            )

        if (endAt != null) {
            builder.setWhen(endAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            val mins = state.remainingSeconds / 60
            val secs = state.remainingSeconds % 60
            builder.setSubText("%02d:%02d".format(mins, secs))
                .setShowWhen(false)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ONGOING_ID, builder.build())
        } catch (_: SecurityException) {
            // Notification permission was revoked before posting.
        }
    }

    fun showPhaseComplete(finishedWork: Boolean) {
        cancelNotification()
        ensureChannels()
        if (!canPostNotifications()) return

        val contentIntent = PendingIntent.getActivity(
            context,
            REQ_COMPLETE_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ROUTE, "calendar")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleRes = if (finishedWork) {
            R.string.focus_notif_work_done_title
        } else {
            R.string.focus_notif_break_done_title
        }
        val bodyRes = if (finishedWork) {
            R.string.focus_notif_work_done_body
        } else {
            R.string.focus_notif_break_done_body
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(titleRes))
            .setContentText(context.getString(bodyRes))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ALERT_ID, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked before posting.
        }
    }

    fun cancelNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ONGOING_ID)
        }
    }

    fun scheduleCompletionAlarm(endAtMillis: Long, mode: FocusMode) {
        val manager = alarmManager ?: return
        if (endAtMillis <= System.currentTimeMillis()) return
        val intent = Intent(context, FocusTimerActionReceiver::class.java).apply {
            action = ACTION_FOCUS_COMPLETE
            putExtra(EXTRA_MODE, mode.name)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pi)
    }

    fun cancelCompletionAlarm() {
        val manager = alarmManager ?: return
        val existing = PendingIntent.getBroadcast(
            context,
            REQ_ALARM,
            Intent(context, FocusTimerActionReceiver::class.java).apply {
                action = ACTION_FOCUS_COMPLETE
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, FocusTimerActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannels() {
        val manager = notificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ONGOING_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ONGOING_ID,
                    context.getString(R.string.notification_channel_focus_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_focus_desc)
                    setShowBadge(false)
                }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_ALERT_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERT_ID,
                    context.getString(R.string.notification_channel_focus_alert_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_focus_alert_desc)
                }
            )
        }
    }

    companion object {
        const val CHANNEL_ONGOING_ID = "unimate_focus_timer"
        const val CHANNEL_ALERT_ID = "unimate_focus_alerts"
        const val NOTIFICATION_ONGOING_ID = 4201
        const val NOTIFICATION_ALERT_ID = 4202
        const val ACTION_FOCUS_TOGGLE = "com.thepoo7an.unimate.ACTION_FOCUS_TOGGLE"
        const val ACTION_FOCUS_FINISH = "com.thepoo7an.unimate.ACTION_FOCUS_FINISH"
        const val ACTION_FOCUS_RESET = "com.thepoo7an.unimate.ACTION_FOCUS_RESET"
        const val ACTION_FOCUS_COMPLETE = "com.thepoo7an.unimate.ACTION_FOCUS_COMPLETE"
        const val EXTRA_MODE = "extra_focus_mode"
        const val EXTRA_OPEN_ROUTE = "extra_open_route"

        private const val REQ_CONTENT = 4210
        private const val REQ_TOGGLE = 4211
        private const val REQ_FINISH = 4212
        private const val REQ_RESET = 4213
        private const val REQ_ALARM = 4214
        private const val REQ_COMPLETE_CONTENT = 4215
    }
}
