package com.thepoo7an.unimate.data.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thepoo7an.unimate.data.preferences.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Automatically enables Do Not Disturb (Alarms only) when a scheduled class starts and
 * restores the user's previous interruption filter when the class ends.
 * Safely no-ops if Notification Policy access has not been granted.
 */
@AndroidEntryPoint
class AutoDndReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    @Inject
    lateinit var scheduler: ClassScheduleAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (manager.isNotificationPolicyAccessGranted) {
                    when (action) {
                        ClassScheduleAlarmScheduler.ACTION_DND_START -> {
                            val previous = manager.currentInterruptionFilter
                            val shouldSwitch = settingsDataStore.acquireAutoDnd(previous)
                            if (shouldSwitch) {
                                runCatching {
                                    manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                                }
                            }
                        }
                        ClassScheduleAlarmScheduler.ACTION_DND_END -> {
                            val restoreFilter = settingsDataStore.releaseAutoDnd()
                            if (restoreFilter != null) {
                                runCatching {
                                    manager.setInterruptionFilter(restoreFilter)
                                }
                            }
                        }
                    }
                }
                scheduler.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
