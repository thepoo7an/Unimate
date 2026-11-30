package com.thepoo7an.unimate.domain.model

/**
 * Persisted user preferences and university grading rules.
 */
data class UserPreferences(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val calendarType: CalendarType = CalendarType.JALALI,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val gradingRules: GradingRules = GradingRules(),
    val lastBackupExportAt: Long? = null,
    val backupReminderSnoozedUntil: Long = 0L
)
