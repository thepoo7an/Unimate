package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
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
        val CLASS_REMINDERS_ENABLED = booleanPreferencesKey("class_reminders_enabled")
        val CLASS_REMINDER_MINUTES = intPreferencesKey("class_reminder_minutes_before")
        val AUTO_DND_ENABLED = booleanPreferencesKey("auto_dnd_enabled")
        val DND_PREVIOUS_FILTER = intPreferencesKey("dnd_previous_filter")
        val DND_ACTIVE_COUNT = intPreferencesKey("dnd_active_count")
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
                backupReminderSnoozedUntil = prefs[Keys.BACKUP_REMINDER_SNOOZED_UNTIL] ?: 0L,
                classRemindersEnabled = prefs[Keys.CLASS_REMINDERS_ENABLED] ?: false,
                classReminderMinutesBefore = prefs[Keys.CLASS_REMINDER_MINUTES] ?: 10,
                autoDndEnabled = prefs[Keys.AUTO_DND_ENABLED] ?: false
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

    suspend fun setClassRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CLASS_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setClassReminderMinutesBefore(minutes: Int) {
        dataStore.edit { it[Keys.CLASS_REMINDER_MINUTES] = minutes.coerceIn(5, 60) }
    }

    suspend fun setAutoDndEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_DND_ENABLED] = enabled }
    }

    /** Records DND activation and returns true if this call was the first active class session. */
    suspend fun acquireAutoDnd(currentFilter: Int): Boolean {
        var shouldChange = false
        dataStore.edit { prefs ->
            val count = prefs[Keys.DND_ACTIVE_COUNT] ?: 0
            if (count == 0) {
                prefs[Keys.DND_PREVIOUS_FILTER] = currentFilter
                shouldChange = true
            }
            prefs[Keys.DND_ACTIVE_COUNT] = count + 1
        }
        return shouldChange
    }

    /** Releases DND activation and returns the saved interruption filter if all classes ended. */
    suspend fun releaseAutoDnd(): Int? {
        var restoreFilter: Int? = null
        dataStore.edit { prefs ->
            val count = prefs[Keys.DND_ACTIVE_COUNT] ?: 0
            if (count <= 1) {
                restoreFilter = prefs[Keys.DND_PREVIOUS_FILTER]
                prefs[Keys.DND_ACTIVE_COUNT] = 0
                prefs.remove(Keys.DND_PREVIOUS_FILTER)
            } else {
                prefs[Keys.DND_ACTIVE_COUNT] = count - 1
            }
        }
        return restoreFilter
    }

    suspend fun readAutoDndState(): Pair<Int, Int?> {
        val prefs = dataStore.data.first()
        return (prefs[Keys.DND_ACTIVE_COUNT] ?: 0) to prefs[Keys.DND_PREVIOUS_FILTER]
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(defaultValue: T): T {
        if (this == null) return defaultValue
        return enumValues<T>().firstOrNull { it.name == this } ?: defaultValue
    }
}
