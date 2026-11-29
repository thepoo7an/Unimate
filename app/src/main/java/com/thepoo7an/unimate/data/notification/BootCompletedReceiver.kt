package com.thepoo7an.unimate.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thepoo7an.unimate.data.local.dao.TaskDao
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restores scheduled offline task alarms after device reboot or app update.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var taskDao: TaskDao

    @Inject
    lateinit var reminderScheduler: TaskReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pendingTasks = taskDao.getPendingReminders().map { it.toDomain() }
                reminderScheduler.rescheduleAll(pendingTasks)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
