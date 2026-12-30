package com.thepoo7an.unimate.presentation.focus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles Focus timer notification actions (Pause/Resume, Save & Finish, Reset)
 * and AlarmManager completion triggers even when the app is in the background.
 */
@AndroidEntryPoint
class FocusTimerActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var controller: FocusTimerController

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                controller.awaitHydration()
                when (action) {
                    FocusTimerNotificationHelper.ACTION_FOCUS_TOGGLE -> controller.toggle()
                    FocusTimerNotificationHelper.ACTION_FOCUS_FINISH -> controller.finish()
                    FocusTimerNotificationHelper.ACTION_FOCUS_RESET -> controller.reset()
                    FocusTimerNotificationHelper.ACTION_FOCUS_COMPLETE -> controller.onAlarmComplete()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
