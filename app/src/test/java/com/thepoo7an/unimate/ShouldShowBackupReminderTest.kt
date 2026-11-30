package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.usecase.ShouldShowBackupReminder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShouldShowBackupReminderTest {

    private val now = 1_760_000_000_000L
    private val dayMs = ShouldShowBackupReminder.MILLIS_PER_DAY
    private val useCase = ShouldShowBackupReminder(nowProvider = { now })

    @Test
    fun `never exported with courses or tasks returns true`() {
        assertTrue(
            useCase(
                hasCourseOrTask = true,
                lastBackupExportAt = null,
                snoozedUntil = 0L
            )
        )
    }

    @Test
    fun `29 days since last export returns false while 31 days returns true`() {
        assertFalse(
            useCase(
                hasCourseOrTask = true,
                lastBackupExportAt = now - 29L * dayMs,
                snoozedUntil = 0L
            )
        )
        assertTrue(
            useCase(
                hasCourseOrTask = true,
                lastBackupExportAt = now - 31L * dayMs,
                snoozedUntil = 0L
            )
        )
    }

    @Test
    fun `snoozed reminder is suppressed until snoozedUntil expires`() {
        assertFalse(
            useCase(
                hasCourseOrTask = true,
                lastBackupExportAt = null,
                snoozedUntil = now + 1_000L
            )
        )
        assertTrue(
            useCase(
                hasCourseOrTask = true,
                lastBackupExportAt = null,
                snoozedUntil = now
            )
        )
    }

    @Test
    fun `empty data never shows backup reminder`() {
        assertFalse(
            useCase(
                hasCourseOrTask = false,
                lastBackupExportAt = null,
                snoozedUntil = 0L
            )
        )
        assertFalse(
            useCase(
                hasCourseOrTask = false,
                lastBackupExportAt = now - 60L * dayMs,
                snoozedUntil = 0L
            )
        )
    }
}
