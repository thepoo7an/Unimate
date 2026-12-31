package com.thepoo7an.unimate.presentation.focus

import android.content.Context
import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.data.preferences.PersistedFocusTimerState
import com.thepoo7an.unimate.domain.planning.FocusSession
import com.thepoo7an.unimate.widget.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.max

enum class FocusMode { WORK, BREAK }

/**
 * Timer state. [endAtMillis] is set while running, so the clock stays correct even when the
 * ticker is late or the app restarts. [tickMillis] changes every second so collectors refresh the clock.
 */
data class FocusTimerState(
    val mode: FocusMode = FocusMode.WORK,
    val remainingSeconds: Int = FocusTimerController.WORK_SECONDS,
    val endAtMillis: Long? = null,
    val courseId: String? = null,
    val tickMillis: Long = 0L
) {
    val running: Boolean get() = endAtMillis != null

    fun secondsLeft(nowMillis: Long): Int {
        val end = endAtMillis ?: return remainingSeconds
        return max(0, ceil((end - nowMillis) / 1000.0).toInt())
    }
}

/**
 * Pomodoro timer (25 min work, 5 min break). Persists running/paused state in DataStore so it
 * survives process death, shows an ongoing countdown notification with Pause/Resume/Finish/Reset,
 * and schedules an alarm when a phase finishes.
 */
@Singleton
class FocusTimerController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: FocusSessionStore,
    private val notificationHelper: FocusTimerNotificationHelper
) {
    companion object {
        const val WORK_SECONDS = 25 * 60
        const val BREAK_SECONDS = 5 * 60
        const val MIN_SAVE_MINUTES = 1
    }

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val hydrated = CompletableDeferred<Unit>()
    private var tickJob: Job? = null

    init {
        scope.launch {
            try {
                hydrate()
            } finally {
                hydrated.complete(Unit)
            }
        }
    }

    suspend fun awaitHydration() {
        hydrated.await()
    }

    private suspend fun hydrate() {
        val saved = store.readTimerState()
        val mode = if (saved.mode == FocusMode.BREAK.name) FocusMode.BREAK else FocusMode.WORK
        val now = System.currentTimeMillis()
        val endAt = saved.endAtMillis
        if (endAt != null && endAt <= now) {
            // Phase finished while the app process was dead.
            if (mode == FocusMode.WORK) {
                store.add(FocusSession(saved.courseId, WORK_SECONDS / 60, endAt))
                WidgetUpdater.requestUpdate(context)
            }
            val nextMode = if (mode == FocusMode.WORK) FocusMode.BREAK else FocusMode.WORK
            val nextState = FocusTimerState(
                mode = nextMode,
                remainingSeconds = if (nextMode == FocusMode.WORK) WORK_SECONDS else BREAK_SECONDS,
                endAtMillis = null,
                courseId = saved.courseId,
                tickMillis = now
            )
            _state.value = nextState
            persist(nextState)
            notificationHelper.cancelNotification()
            notificationHelper.cancelCompletionAlarm()
        } else {
            val restored = FocusTimerState(
                mode = mode,
                remainingSeconds = saved.remainingSeconds.coerceIn(0, WORK_SECONDS),
                endAtMillis = endAt,
                courseId = saved.courseId,
                tickMillis = now
            )
            _state.value = restored
            if (endAt != null) {
                startTicker()
                notificationHelper.updateNotification(restored)
            }
        }
    }

    fun setCourse(courseId: String?) {
        val current = _state.value
        if (!current.running) {
            val updated = current.copy(courseId = courseId)
            _state.value = updated
            persistAsync(updated)
        }
    }

    /** Starts a Pomodoro work session bound to [courseId], or toggles pause/resume if already active for it. */
    fun startFocusForCourse(courseId: String) {
        val now = System.currentTimeMillis()
        val current = _state.value
        if (current.courseId == courseId && current.mode == FocusMode.WORK) {
            toggle()
            return
        }
        stopTicker()
        val next = FocusTimerState(
            mode = FocusMode.WORK,
            remainingSeconds = WORK_SECONDS,
            endAtMillis = now + WORK_SECONDS * 1000L,
            courseId = courseId,
            tickMillis = now
        )
        startTicker()
        _state.value = next
        persistAsync(next)
        notificationHelper.updateNotification(next)
        WidgetUpdater.requestUpdate(context)
    }

    fun toggle() {
        val now = System.currentTimeMillis()
        val current = _state.value
        val updated = if (current.running) {
            stopTicker()
            current.copy(
                remainingSeconds = current.secondsLeft(now),
                endAtMillis = null,
                tickMillis = now
            )
        } else {
            val next = current.copy(
                endAtMillis = now + current.remainingSeconds * 1000L,
                tickMillis = now
            )
            startTicker()
            next
        }
        _state.value = updated
        persistAsync(updated)
        notificationHelper.updateNotification(updated)
    }

    /** Saves the worked minutes of the current work phase (if any) and resets the timer. */
    fun finish() {
        val now = System.currentTimeMillis()
        val current = _state.value
        if (current.mode == FocusMode.WORK) {
            val workedSeconds = WORK_SECONDS - current.secondsLeft(now)
            saveMinutes(current.courseId, workedSeconds / 60, now)
        }
        stopTicker()
        val resetState = FocusTimerState(courseId = current.courseId, tickMillis = now)
        _state.value = resetState
        persistAsync(resetState)
        notificationHelper.cancelNotification()
        notificationHelper.cancelCompletionAlarm()
    }

    fun reset() {
        stopTicker()
        val resetState = FocusTimerState(courseId = _state.value.courseId)
        _state.value = resetState
        persistAsync(resetState)
        notificationHelper.cancelNotification()
        notificationHelper.cancelCompletionAlarm()
    }

    fun onAlarmComplete() {
        val now = System.currentTimeMillis()
        val current = _state.value
        if (!current.running) return
        completePhase(current, now)
    }

    private fun startTicker() {
        stopTicker()
        tickJob = scope.launch {
            while (isActive) {
                delay(1000)
                onTick()
            }
        }
    }

    private fun stopTicker() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun onTick() {
        val now = System.currentTimeMillis()
        val current = _state.value
        if (!current.running) {
            stopTicker()
            return
        }
        if (current.secondsLeft(now) > 0) {
            _state.value = current.copy(tickMillis = now)
            return
        }
        completePhase(current, now)
    }

    private fun completePhase(current: FocusTimerState, now: Long) {
        val wasWork = current.mode == FocusMode.WORK
        stopTicker()
        if (wasWork) saveMinutes(current.courseId, WORK_SECONDS / 60, now)
        val nextMode = if (wasWork) FocusMode.BREAK else FocusMode.WORK
        val nextState = current.copy(
            mode = nextMode,
            remainingSeconds = if (nextMode == FocusMode.WORK) WORK_SECONDS else BREAK_SECONDS,
            endAtMillis = null,
            tickMillis = now
        )
        _state.value = nextState
        persistAsync(nextState)
        notificationHelper.cancelCompletionAlarm()
        notificationHelper.showPhaseComplete(finishedWork = wasWork)
    }

    private fun saveMinutes(courseId: String?, minutes: Int, endedAtMillis: Long) {
        if (minutes < MIN_SAVE_MINUTES) return
        scope.launch {
            store.add(FocusSession(courseId, minutes, endedAtMillis))
            WidgetUpdater.requestUpdate(context)
        }
    }

    private fun persistAsync(state: FocusTimerState) {
        scope.launch { persist(state) }
    }

    private suspend fun persist(state: FocusTimerState) {
        store.saveTimerState(
            PersistedFocusTimerState(
                mode = state.mode.name,
                remainingSeconds = state.remainingSeconds,
                endAtMillis = state.endAtMillis,
                courseId = state.courseId
            )
        )
    }
}
