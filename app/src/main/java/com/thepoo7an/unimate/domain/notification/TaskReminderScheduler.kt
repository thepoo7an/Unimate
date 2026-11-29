package com.thepoo7an.unimate.domain.notification

import com.thepoo7an.unimate.domain.model.StudyTask

interface TaskReminderScheduler {
    fun schedule(task: StudyTask)
    fun cancel(taskId: String)
    fun rescheduleAll(tasks: List<StudyTask>)
}
