package com.thepoo7an.unimate.domain.usecase

import javax.inject.Inject

/**
 * Pure, clock-injectable use case that determines whether the offline backup reminder
 * banner should be shown on the Dashboard.
 */
class ShouldShowBackupReminder(
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    @Inject
    constructor() : this(nowProvider = { System.currentTimeMillis() })

    operator fun invoke(
        hasCourseOrTask: Boolean,
        lastBackupExportAt: Long?,
        snoozedUntil: Long
    ): Boolean {
        if (!hasCourseOrTask) return false
        val now = nowProvider()
        if (now < snoozedUntil) return false
        if (lastBackupExportAt == null) return true
        return (now - lastBackupExportAt) > REMINDER_INTERVAL_MILLIS
    }

    companion object {
        const val REMINDER_INTERVAL_DAYS = 30L
        const val SNOOZE_DAYS = 7L
        const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
        const val REMINDER_INTERVAL_MILLIS = REMINDER_INTERVAL_DAYS * MILLIS_PER_DAY
        const val SNOOZE_DURATION_MILLIS = SNOOZE_DAYS * MILLIS_PER_DAY
    }
}
