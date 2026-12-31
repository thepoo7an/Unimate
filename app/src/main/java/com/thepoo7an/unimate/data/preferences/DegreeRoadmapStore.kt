package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.OnboardingPlanSnapshot
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

enum class DegreeLevel(val storageKey: String) {
    ASSOCIATE("ASSOCIATE"),
    BACHELOR("BACHELOR"),
    MASTER("MASTER"),
    PHD("PHD");

    companion object {
        fun fromKey(raw: String?): DegreeLevel {
            return entries.firstOrNull { it.storageKey == raw } ?: BACHELOR
        }
    }
}

data class StudentProfile(
    val fullName: String = "",
    val universityName: String = "",
    val studentId: String = "",
    val entryYear: String = "",
    val degreeLevel: DegreeLevel = DegreeLevel.BACHELOR,
    val selectedMajorId: String? = null,
    val customMajorName: String = "",
    val currentTerm: Int? = null
) {
    val isComplete: Boolean
        get() = fullName.isNotBlank() && (selectedMajorId != null || customMajorName.isNotBlank()) && currentTerm != null

    val hasAnyIdentity: Boolean
        get() = fullName.isNotBlank() ||
            universityName.isNotBlank() ||
            studentId.isNotBlank() ||
            entryYear.isNotBlank() ||
            selectedMajorId != null ||
            customMajorName.isNotBlank() ||
            currentTerm != null

    val avatarInitial: String?
        get() = fullName.trim().firstOrNull()?.uppercaseChar()?.toString()
}

/** Stores Degree Roadmap targets, course category tags, prerequisites, and local student profile in DataStore. */
@Singleton
class DegreeRoadmapStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val TARGETS = stringPreferencesKey("degree_roadmap_targets")
        val ASSIGNMENTS = stringPreferencesKey("degree_roadmap_assignments")
        val PREREQUISITES = stringPreferencesKey("degree_roadmap_prerequisites")
        val SELECTED_MAJOR_ID = stringPreferencesKey("degree_roadmap_selected_major_id")
        val CURRENT_TERM = intPreferencesKey("degree_roadmap_current_term")
        val PRIOR_CUMULATIVE_GPA = doublePreferencesKey("degree_roadmap_prior_gpa")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_PLAN_SNAPSHOT = stringPreferencesKey("onboarding_plan_snapshot")
        val STUDENT_NAME = stringPreferencesKey("student_profile_full_name")
        val UNIVERSITY_NAME = stringPreferencesKey("student_profile_university_name")
        val STUDENT_ID = stringPreferencesKey("student_profile_student_id")
        val ENTRY_YEAR = stringPreferencesKey("student_profile_entry_year")
        val DEGREE_LEVEL = stringPreferencesKey("student_profile_degree_level")
        val CUSTOM_MAJOR_NAME = stringPreferencesKey("student_profile_custom_major_name")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val studentProfile: Flow<StudentProfile> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            StudentProfile(
                fullName = prefs[Keys.STUDENT_NAME].orEmpty(),
                universityName = prefs[Keys.UNIVERSITY_NAME].orEmpty(),
                studentId = prefs[Keys.STUDENT_ID].orEmpty(),
                entryYear = prefs[Keys.ENTRY_YEAR].orEmpty(),
                degreeLevel = DegreeLevel.fromKey(prefs[Keys.DEGREE_LEVEL]),
                selectedMajorId = prefs[Keys.SELECTED_MAJOR_ID]?.takeIf { it.isNotBlank() },
                customMajorName = prefs[Keys.CUSTOM_MAJOR_NAME].orEmpty(),
                currentTerm = prefs[Keys.CURRENT_TERM]?.takeIf { it in 1..12 }
            )
        }

    val onboardingDismissed: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.ONBOARDING_DISMISSED] ?: false }

    val onboardingCompleted: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.ONBOARDING_COMPLETED] ?: false }

    val onboardingPlanSnapshot: Flow<OnboardingPlanSnapshot?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.ONBOARDING_PLAN_SNAPSHOT].orEmpty()
            if (raw.isBlank()) null
            else runCatching { json.decodeFromString<OnboardingPlanSnapshot>(raw) }.getOrNull()
        }

    val selectedMajorId: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.SELECTED_MAJOR_ID]?.takeIf { it.isNotBlank() } }

    val currentTerm: Flow<Int?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.CURRENT_TERM]?.takeIf { it in 1..12 } }

    val priorCumulativeGpa: Flow<Double?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.PRIOR_CUMULATIVE_GPA]?.takeIf { it.isFinite() && it >= 0.0 } }

    val targets: Flow<DegreeRoadmapTargets> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.TARGETS].orEmpty()
            if (raw.isBlank()) DegreeRoadmapTargets()
            else runCatching { json.decodeFromString<DegreeRoadmapTargets>(raw) }.getOrDefault(DegreeRoadmapTargets())
        }

    val assignments: Flow<Map<String, DegreeCategory>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.ASSIGNMENTS].orEmpty()
            if (raw.isBlank()) emptyMap()
            else runCatching { json.decodeFromString<Map<String, DegreeCategory>>(raw) }.getOrDefault(emptyMap())
        }

    val prerequisites: Flow<List<PrerequisiteRule>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.PREREQUISITES].orEmpty()
            if (raw.isBlank()) emptyList()
            else runCatching { json.decodeFromString<List<PrerequisiteRule>>(raw) }.getOrDefault(emptyList())
        }

    suspend fun saveStudentProfile(profile: StudentProfile) {
        dataStore.edit { prefs ->
            val cleanName = profile.fullName.trim()
            if (cleanName.isEmpty()) prefs.remove(Keys.STUDENT_NAME) else prefs[Keys.STUDENT_NAME] = cleanName

            val cleanUni = profile.universityName.trim()
            if (cleanUni.isEmpty()) prefs.remove(Keys.UNIVERSITY_NAME) else prefs[Keys.UNIVERSITY_NAME] = cleanUni

            val cleanId = profile.studentId.trim()
            if (cleanId.isEmpty()) prefs.remove(Keys.STUDENT_ID) else prefs[Keys.STUDENT_ID] = cleanId

            val cleanYear = profile.entryYear.trim()
            if (cleanYear.isEmpty()) prefs.remove(Keys.ENTRY_YEAR) else prefs[Keys.ENTRY_YEAR] = cleanYear

            prefs[Keys.DEGREE_LEVEL] = profile.degreeLevel.storageKey

            val cleanMajorId = profile.selectedMajorId?.takeIf { it.isNotBlank() }
            if (cleanMajorId == null) prefs.remove(Keys.SELECTED_MAJOR_ID) else prefs[Keys.SELECTED_MAJOR_ID] = cleanMajorId

            val cleanCustomMajor = profile.customMajorName.trim()
            if (cleanCustomMajor.isEmpty() || cleanMajorId != null) prefs.remove(Keys.CUSTOM_MAJOR_NAME)
            else prefs[Keys.CUSTOM_MAJOR_NAME] = cleanCustomMajor

            val term = profile.currentTerm
            if (term == null || term !in 1..12) prefs.remove(Keys.CURRENT_TERM) else prefs[Keys.CURRENT_TERM] = term
        }
    }

    suspend fun saveSelectedMajorId(majorId: String?) {
        dataStore.edit { prefs ->
            if (majorId.isNullOrBlank()) prefs.remove(Keys.SELECTED_MAJOR_ID)
            else prefs[Keys.SELECTED_MAJOR_ID] = majorId
        }
    }

    suspend fun saveCurrentTerm(term: Int?) {
        dataStore.edit { prefs ->
            if (term == null || term !in 1..12) prefs.remove(Keys.CURRENT_TERM)
            else prefs[Keys.CURRENT_TERM] = term
        }
    }

    suspend fun savePriorCumulativeGpa(gpa: Double?) {
        dataStore.edit { prefs ->
            if (gpa == null || !gpa.isFinite() || gpa < 0.0) prefs.remove(Keys.PRIOR_CUMULATIVE_GPA)
            else prefs[Keys.PRIOR_CUMULATIVE_GPA] = gpa
        }
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DISMISSED] = dismissed
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            if (completed) {
                prefs[Keys.ONBOARDING_DISMISSED] = true
            }
        }
    }

    suspend fun saveOnboardingPlanSnapshot(snapshot: OnboardingPlanSnapshot) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_PLAN_SNAPSHOT] = json.encodeToString(snapshot)
        }
    }

    suspend fun saveTargets(value: DegreeRoadmapTargets) {
        dataStore.edit { it[Keys.TARGETS] = json.encodeToString(value) }
    }

    suspend fun setCourseCategory(courseId: String, category: DegreeCategory) {
        setCourseCategories(mapOf(courseId to category))
    }

    suspend fun setCourseCategories(updates: Map<String, DegreeCategory>) {
        if (updates.isEmpty()) return
        dataStore.edit { prefs ->
            val raw = prefs[Keys.ASSIGNMENTS].orEmpty()
            val map = if (raw.isBlank()) mutableMapOf()
            else runCatching { json.decodeFromString<Map<String, DegreeCategory>>(raw).toMutableMap() }
                .getOrDefault(mutableMapOf())
            map.putAll(updates)
            prefs[Keys.ASSIGNMENTS] = json.encodeToString(map)
        }
    }

    suspend fun savePrerequisites(rules: List<PrerequisiteRule>) {
        dataStore.edit { it[Keys.PREREQUISITES] = json.encodeToString(rules) }
    }

    suspend fun exportSnapshot(): DegreeRoadmapSnapshot {
        val prefs = dataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        return prefsToSnapshot(prefs)
    }

    private fun prefsToSnapshot(prefs: Preferences): DegreeRoadmapSnapshot {
        val profile = StudentProfile(
            fullName = prefs[Keys.STUDENT_NAME].orEmpty(),
            universityName = prefs[Keys.UNIVERSITY_NAME].orEmpty(),
            studentId = prefs[Keys.STUDENT_ID].orEmpty(),
            entryYear = prefs[Keys.ENTRY_YEAR].orEmpty(),
            degreeLevel = DegreeLevel.fromKey(prefs[Keys.DEGREE_LEVEL]),
            selectedMajorId = prefs[Keys.SELECTED_MAJOR_ID]?.takeIf { it.isNotBlank() },
            customMajorName = prefs[Keys.CUSTOM_MAJOR_NAME].orEmpty(),
            currentTerm = prefs[Keys.CURRENT_TERM]?.takeIf { it in 1..12 }
        )
        val targetsRaw = prefs[Keys.TARGETS].orEmpty()
        val assignmentsRaw = prefs[Keys.ASSIGNMENTS].orEmpty()
        val prereqsRaw = prefs[Keys.PREREQUISITES].orEmpty()
        val planRaw = prefs[Keys.ONBOARDING_PLAN_SNAPSHOT].orEmpty()
        return DegreeRoadmapSnapshot(
            profile = profile,
            priorCumulativeGpa = prefs[Keys.PRIOR_CUMULATIVE_GPA]?.takeIf { it.isFinite() && it >= 0.0 },
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            onboardingPlanSnapshot = if (planRaw.isBlank()) null
            else runCatching { json.decodeFromString<OnboardingPlanSnapshot>(planRaw) }.getOrNull(),
            targets = if (targetsRaw.isBlank()) DegreeRoadmapTargets()
            else runCatching { json.decodeFromString<DegreeRoadmapTargets>(targetsRaw) }.getOrDefault(DegreeRoadmapTargets()),
            assignments = if (assignmentsRaw.isBlank()) emptyMap()
            else runCatching { json.decodeFromString<Map<String, DegreeCategory>>(assignmentsRaw) }.getOrDefault(emptyMap()),
            prerequisites = if (prereqsRaw.isBlank()) emptyList()
            else runCatching { json.decodeFromString<List<PrerequisiteRule>>(prereqsRaw) }.getOrDefault(emptyList())
        )
    }

    suspend fun restoreSnapshot(snapshot: DegreeRoadmapSnapshot) {
        dataStore.edit { prefs ->
            val profile = snapshot.profile
            val cleanName = profile.fullName.trim()
            if (cleanName.isEmpty()) prefs.remove(Keys.STUDENT_NAME) else prefs[Keys.STUDENT_NAME] = cleanName

            val cleanUni = profile.universityName.trim()
            if (cleanUni.isEmpty()) prefs.remove(Keys.UNIVERSITY_NAME) else prefs[Keys.UNIVERSITY_NAME] = cleanUni

            val cleanId = profile.studentId.trim()
            if (cleanId.isEmpty()) prefs.remove(Keys.STUDENT_ID) else prefs[Keys.STUDENT_ID] = cleanId

            val cleanYear = profile.entryYear.trim()
            if (cleanYear.isEmpty()) prefs.remove(Keys.ENTRY_YEAR) else prefs[Keys.ENTRY_YEAR] = cleanYear

            prefs[Keys.DEGREE_LEVEL] = profile.degreeLevel.storageKey

            val cleanMajorId = profile.selectedMajorId?.takeIf { it.isNotBlank() }
            if (cleanMajorId == null) prefs.remove(Keys.SELECTED_MAJOR_ID) else prefs[Keys.SELECTED_MAJOR_ID] = cleanMajorId

            val cleanCustomMajor = profile.customMajorName.trim()
            if (cleanCustomMajor.isEmpty() || cleanMajorId != null) prefs.remove(Keys.CUSTOM_MAJOR_NAME)
            else prefs[Keys.CUSTOM_MAJOR_NAME] = cleanCustomMajor

            val term = profile.currentTerm
            if (term == null || term !in 1..12) prefs.remove(Keys.CURRENT_TERM) else prefs[Keys.CURRENT_TERM] = term

            val priorGpa = snapshot.priorCumulativeGpa
            if (priorGpa == null || !priorGpa.isFinite() || priorGpa < 0.0) prefs.remove(Keys.PRIOR_CUMULATIVE_GPA)
            else prefs[Keys.PRIOR_CUMULATIVE_GPA] = priorGpa

            prefs[Keys.ONBOARDING_COMPLETED] = snapshot.onboardingCompleted
            prefs[Keys.ONBOARDING_DISMISSED] = snapshot.onboardingDismissed || snapshot.onboardingCompleted

            val plan = snapshot.onboardingPlanSnapshot
            if (plan == null) prefs.remove(Keys.ONBOARDING_PLAN_SNAPSHOT)
            else prefs[Keys.ONBOARDING_PLAN_SNAPSHOT] = json.encodeToString(plan)

            prefs[Keys.TARGETS] = json.encodeToString(snapshot.targets)
            prefs[Keys.ASSIGNMENTS] = json.encodeToString(snapshot.assignments)
            prefs[Keys.PREREQUISITES] = json.encodeToString(snapshot.prerequisites)
        }
    }
}

data class DegreeRoadmapSnapshot(
    val profile: StudentProfile = StudentProfile(),
    val priorCumulativeGpa: Double? = null,
    val onboardingCompleted: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val onboardingPlanSnapshot: OnboardingPlanSnapshot? = null,
    val targets: DegreeRoadmapTargets = DegreeRoadmapTargets(),
    val assignments: Map<String, DegreeCategory> = emptyMap(),
    val prerequisites: List<PrerequisiteRule> = emptyList()
)
