package com.thepoo7an.unimate.domain.notification

/**
 * Abstraction for synchronizing weekly class reminder / Auto-DND alarms and
 * refreshing the home-screen widget after schedule or preference changes.
 */
interface ClassScheduleSync {
    suspend fun rescheduleAll()
    fun cancelSession(sessionId: String)
    fun refreshWidget()
}
