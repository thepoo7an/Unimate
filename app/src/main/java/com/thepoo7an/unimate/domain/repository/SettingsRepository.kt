package com.thepoo7an.unimate.domain.repository

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val preferences: Flow<UserPreferences>

    suspend fun setLanguage(language: AppLanguage)
    suspend fun setCalendarType(calendarType: CalendarType)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun updateGradingRules(rules: GradingRules)
    suspend fun resetGradingRulesToDefault()
    suspend fun setLastBackupExportAt(epochMillis: Long)
    suspend fun setBackupReminderSnoozedUntil(epochMillis: Long)
    suspend fun setClassRemindersEnabled(enabled: Boolean)
    suspend fun setClassReminderMinutesBefore(minutes: Int)
    suspend fun setAutoDndEnabled(enabled: Boolean)
}
