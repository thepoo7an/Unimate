package com.thepoo7an.unimate.presentation.focus

import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.domain.planning.FocusSession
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
 * ticker is late. [tickMillis] changes every second so collectors refresh the clock.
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
 * Pomodoro timer (25 min work, 5 min break). Kept as a singleton so it keeps running when the
 * user switches tabs, like the web timer module. Work time is saved when a work phase ends or
 * when the user finishes. A process restart resets the timer, as on the web.
 * All state changes run on the main dispatcher, so they do not race with the ticker.
 */
@Singleton
class FocusTimerController @Inject constructor(
    private val store: FocusSessionStore
) {
    companion object {
        const val WORK_SECONDS = 25 * 60
        const val BREAK_SECONDS = 5 * 60
        const val MIN_SAVE_MINUTES = 1
    }

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    fun setCourse(courseId: String?) {
        val current = _state.value
        if (!current.running) _state.value = current.copy(courseId = courseId)
    }

    fun toggle() {
        val now = System.currentTimeMillis()
        val current = _state.value
        if (current.running) {
            stopTicker()
            _state.value = current.copy(
                remainingSeconds = current.secondsLeft(now),
                endAtMillis = null,
                tickMillis = now
            )
        } else {
            _state.value = current.copy(endAtMillis = now + current.remainingSeconds * 1000L, tickMillis = now)
            startTicker()
        }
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
        _state.value = FocusTimerState(courseId = current.courseId, tickMillis = now)
    }

    fun reset() {
        stopTicker()
        _state.value = FocusTimerState(courseId = _state.value.courseId)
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
        // Phase finished: save a work phase, then switch to the next phase, idle.
        val wasWork = current.mode == FocusMode.WORK
        stopTicker()
        if (wasWork) saveMinutes(current.courseId, WORK_SECONDS / 60, now)
        val nextMode = if (wasWork) FocusMode.BREAK else FocusMode.WORK
        _state.value = current.copy(
            mode = nextMode,
            remainingSeconds = if (nextMode == FocusMode.WORK) WORK_SECONDS else BREAK_SECONDS,
            endAtMillis = null,
            tickMillis = now
        )
    }

    private fun saveMinutes(courseId: String?, minutes: Int, endedAtMillis: Long) {
        if (minutes < MIN_SAVE_MINUTES) return
        scope.launch { store.add(FocusSession(courseId, minutes, endedAtMillis)) }
    }
}
