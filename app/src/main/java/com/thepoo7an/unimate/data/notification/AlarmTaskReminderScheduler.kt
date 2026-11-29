package com.thepoo7an.unimate.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules Doze-safe local task reminders via AlarmManager without requiring
 * restricted exact-alarm permissions.
 */
@Singleton
class AlarmTaskReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) : TaskReminderScheduler {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun schedule(task: StudyTask) {
        val deadline = task.deadline
        val minutesBefore = task.reminderMinutesBefore
        if (task.deletedAt != null || task.isDone || deadline == null || minutesBefore == null) {
            cancel(task.id)
            return
        }

        val triggerAtMillis = deadline - (minutesBefore * 60_000L)
        if (triggerAtMillis <= System.currentTimeMillis()) {
            cancel(task.id)
            return
        }

        val manager = alarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
            putExtra(EXTRA_TASK_NOTES, task.notes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(task.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    override fun cancel(taskId: String) {
        val manager = alarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    override fun rescheduleAll(tasks: List<StudyTask>) {
        tasks.forEach(::schedule)
    }

    private fun requestCodeFor(taskId: String): Int = taskId.hashCode()

    companion object {
        const val ACTION_TASK_REMINDER = "com.thepoo7an.unimate.ACTION_TASK_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_TASK_NOTES = "extra_task_notes"
    }
}
