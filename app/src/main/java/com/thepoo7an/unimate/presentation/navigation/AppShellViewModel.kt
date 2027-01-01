package com.thepoo7an.unimate.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.news.StudentNewsGateway
import com.thepoo7an.unimate.data.update.ApkUpdateState
import com.thepoo7an.unimate.data.update.AppUpdateGateway
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.presentation.util.DateFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppShellViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val dateFormatter: DateFormatter,
    private val appUpdateRepository: AppUpdateGateway,
    private val studentNewsGateway: StudentNewsGateway
) : ViewModel() {

    val updateState: StateFlow<ApkUpdateState> = appUpdateRepository.state
    val newsUnreadCount: StateFlow<Int> = studentNewsGateway.unreadCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    init {
        viewModelScope.launch {
            runCatching { appUpdateRepository.checkSilentlyIfDue() }
        }
        viewModelScope.launch {
            runCatching { studentNewsGateway.refreshIfStale() }
        }
    }

    private val referenceUtcMillis: Long = System.currentTimeMillis()

    val uiState: StateFlow<AppShellUiState.Ready> = settingsRepository.preferences
        .map { prefs -> prefs.toShellState(isPreferencesLoaded = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences().toShellState(isPreferencesLoaded = false)
        )

    val isReady: StateFlow<Boolean> = uiState
        .map { it.isPreferencesLoaded }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun setCalendarType(calendarType: CalendarType) {
        viewModelScope.launch {
            settingsRepository.setCalendarType(calendarType)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }

    private fun UserPreferences.toShellState(
        isPreferencesLoaded: Boolean
    ): AppShellUiState.Ready {
        return AppShellUiState.Ready(
            language = language,
            calendarType = calendarType,
            themeMode = themeMode,
            gradingRules = gradingRules,
            todayFormatted = dateFormatter.formatDate(
                epochMillisUtc = referenceUtcMillis,
                language = language,
                calendarType = calendarType
            ),
            isPreferencesLoaded = isPreferencesLoaded
        )
    }
}
