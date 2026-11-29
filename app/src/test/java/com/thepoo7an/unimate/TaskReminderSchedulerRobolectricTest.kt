package com.thepoo7an.unimate

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.thepoo7an.unimate.data.notification.AlarmTaskReminderScheduler
import com.thepoo7an.unimate.domain.model.StudyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaskReminderSchedulerRobolectricTest {

    @Test
    fun `schedule sets alarm for future task and cancel removes it`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        val scheduler = AlarmTaskReminderScheduler(context)

        val futureDeadline = System.currentTimeMillis() + 3_600_000L
        val task = StudyTask(
            id = "task-1",
            courseId = null,
            title = "تحویل پروژه",
            notes = "فاز ۴",
            deadline = futureDeadline,
            isDone = false,
            reminderMinutesBefore = 15,
            createdAt = 1_000L,
            updatedAt = 1_000L
        )

        scheduler.schedule(task)
        val scheduled = shadowAlarm.nextScheduledAlarm
        assertNotNull(scheduled)
        assertEquals(futureDeadline - 15 * 60_000L, scheduled!!.triggerAtTime)

        scheduler.cancel(task.id)
        assertNull(shadowAlarm.nextScheduledAlarm)
    }

    @Test
    fun `rescheduleAll skips completed or past tasks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        val scheduler = AlarmTaskReminderScheduler(context)

        val now = System.currentTimeMillis()
        val tasks = listOf(
            StudyTask(
                id = "done-task",
                title = "انجام‌شده",
                notes = "",
                deadline = now + 7_200_000L,
                isDone = true,
                reminderMinutesBefore = 30,
                createdAt = now,
                updatedAt = now
            ),
            StudyTask(
                id = "past-task",
                title = "گذشته",
                notes = "",
                deadline = now - 60_000L,
                isDone = false,
                reminderMinutesBefore = 0,
                createdAt = now,
                updatedAt = now
            ),
            StudyTask(
                id = "active-future",
                title = "آینده",
                notes = "",
                deadline = now + 7_200_000L,
                isDone = false,
                reminderMinutesBefore = 60,
                createdAt = now,
                updatedAt = now
            )
        )

        scheduler.rescheduleAll(tasks)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)
        assertEquals(now + 7_200_000L - 3_600_000L, shadowAlarm.nextScheduledAlarm!!.triggerAtTime)
    }
}
