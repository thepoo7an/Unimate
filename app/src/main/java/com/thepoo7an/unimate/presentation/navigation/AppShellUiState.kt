package com.thepoo7an.unimate.presentation.navigation

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.ThemeMode

sealed interface AppShellUiState {
    data class Ready(
        val language: AppLanguage = AppLanguage.PERSIAN,
        val calendarType: CalendarType = CalendarType.JALALI,
        val themeMode: ThemeMode = ThemeMode.SYSTEM,
        val gradingRules: GradingRules = GradingRules(),
        val todayFormatted: String = "",
        val isPreferencesLoaded: Boolean = true
    ) : AppShellUiState
}
