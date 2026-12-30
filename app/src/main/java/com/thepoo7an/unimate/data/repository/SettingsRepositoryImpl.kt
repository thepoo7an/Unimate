package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.preferences.SettingsDataStore
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : SettingsRepository {

    override val preferences: Flow<UserPreferences> = settingsDataStore.preferencesFlow

    override suspend fun setLanguage(language: AppLanguage) {
        settingsDataStore.setLanguage(language)
    }

    override suspend fun setCalendarType(calendarType: CalendarType) {
        settingsDataStore.setCalendarType(calendarType)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        settingsDataStore.setThemeMode(themeMode)
    }

    override suspend fun updateGradingRules(rules: GradingRules) {
        settingsDataStore.updateGradingRules(rules)
    }

    override suspend fun resetGradingRulesToDefault() {
        settingsDataStore.updateGradingRules(GradingRules())
    }

    override suspend fun setLastBackupExportAt(epochMillis: Long) {
        settingsDataStore.setLastBackupExportAt(epochMillis)
    }

    override suspend fun setBackupReminderSnoozedUntil(epochMillis: Long) {
        settingsDataStore.setBackupReminderSnoozedUntil(epochMillis)
    }

    override suspend fun setClassRemindersEnabled(enabled: Boolean) {
        settingsDataStore.setClassRemindersEnabled(enabled)
    }

    override suspend fun setClassReminderMinutesBefore(minutes: Int) {
        settingsDataStore.setClassReminderMinutesBefore(minutes)
    }

    override suspend fun setAutoDndEnabled(enabled: Boolean) {
        settingsDataStore.setAutoDndEnabled(enabled)
    }
}
