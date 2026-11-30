package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CALENDAR = stringPreferencesKey("calendar")
        val THEME = stringPreferencesKey("theme")
        val PASSING_GRADE = doublePreferencesKey("passing_grade")
        val MAX_GRADE = doublePreferencesKey("max_grade")
        val PROBATION_THRESHOLD = doublePreferencesKey("probation_threshold")
        val TOTAL_SESSIONS_PER_COURSE = intPreferencesKey("total_sessions_per_course")
        val MAX_ABSENCES = intPreferencesKey("max_absences")
        val REPEATED_COURSE_POLICY = stringPreferencesKey("repeated_course_policy")
        val LAST_BACKUP_EXPORT_AT = longPreferencesKey("last_backup_export_at")
        val BACKUP_REMINDER_SNOOZED_UNTIL = longPreferencesKey("backup_reminder_snoozed_until")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) {
                emit(emptyPreferences())
            } else {
                throw throwable
            }
        }
        .map { prefs ->
            val defaults = GradingRules()
            UserPreferences(
                language = prefs[Keys.LANGUAGE].toEnumOrDefault(AppLanguage.PERSIAN),
                calendarType = prefs[Keys.CALENDAR].toEnumOrDefault(CalendarType.JALALI),
                themeMode = prefs[Keys.THEME].toEnumOrDefault(ThemeMode.SYSTEM),
                gradingRules = GradingRules(
                    passingGrade = prefs[Keys.PASSING_GRADE] ?: defaults.passingGrade,
                    maxGrade = prefs[Keys.MAX_GRADE] ?: defaults.maxGrade,
                    probationThreshold = prefs[Keys.PROBATION_THRESHOLD] ?: defaults.probationThreshold,
                    totalSessionsPerCourse = prefs[Keys.TOTAL_SESSIONS_PER_COURSE] ?: defaults.totalSessionsPerCourse,
                    maxAbsences = prefs[Keys.MAX_ABSENCES] ?: defaults.maxAbsences,
                    repeatedCoursePolicy = prefs[Keys.REPEATED_COURSE_POLICY]
                        .toEnumOrDefault(defaults.repeatedCoursePolicy)
                ),
                lastBackupExportAt = prefs[Keys.LAST_BACKUP_EXPORT_AT],
                backupReminderSnoozedUntil = prefs[Keys.BACKUP_REMINDER_SNOOZED_UNTIL] ?: 0L
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setCalendarType(calendarType: CalendarType) {
        dataStore.edit { it[Keys.CALENDAR] = calendarType.name }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { it[Keys.THEME] = themeMode.name }
    }

    suspend fun updateGradingRules(rules: GradingRules) {
        dataStore.edit { prefs ->
            prefs[Keys.PASSING_GRADE] = rules.passingGrade
            prefs[Keys.MAX_GRADE] = rules.maxGrade
            prefs[Keys.PROBATION_THRESHOLD] = rules.probationThreshold
            prefs[Keys.TOTAL_SESSIONS_PER_COURSE] = rules.totalSessionsPerCourse
            prefs[Keys.MAX_ABSENCES] = rules.maxAbsences
            prefs[Keys.REPEATED_COURSE_POLICY] = rules.repeatedCoursePolicy.name
        }
    }

    suspend fun setLastBackupExportAt(epochMillis: Long) {
        dataStore.edit { it[Keys.LAST_BACKUP_EXPORT_AT] = epochMillis }
    }

    suspend fun setBackupReminderSnoozedUntil(epochMillis: Long) {
        dataStore.edit { it[Keys.BACKUP_REMINDER_SNOOZED_UNTIL] = epochMillis }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(defaultValue: T): T {
        if (this == null) return defaultValue
        return enumValues<T>().firstOrNull { it.name == this } ?: defaultValue
    }
}
