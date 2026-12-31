package com.thepoo7an.unimate.data.backup

import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupSummary
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UniMateBackupSchema
import com.thepoo7an.unimate.domain.model.UserPreferences
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapSnapshot
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.ExamTopicItem
import com.thepoo7an.unimate.domain.planning.FocusSession
import com.thepoo7an.unimate.domain.planning.OnboardingPlanSnapshot
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationResult
import com.thepoo7an.unimate.domain.usecase.ValidateGradingRulesUseCase
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupGradingRulesDto(
    val passingGrade: Double,
    val maxGrade: Double,
    val probationThreshold: Double,
    val totalSessionsPerCourse: Int,
    val maxAbsences: Int,
    val repeatedCoursePolicy: String
)

@Serializable
data class BackupPreferencesDto(
    val language: String,
    val calendarType: String,
    val themeMode: String,
    val gradingRules: BackupGradingRulesDto
)

@Serializable
data class BackupSemesterDto(
    val id: String,
    val title: String,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupCourseDto(
    val id: String,
    val semesterId: String,
    val code: String,
    val name: String,
    val units: Int,
    val type: String,
    val instructor: String,
    val status: String,
    val finalGrade: Double? = null,
    val countInGpa: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupClassSessionDto(
    val id: String,
    val courseId: String,
    val dayOfWeek: Int,
    val startTime: Int,
    val endTime: Int,
    val location: String,
    val weekType: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupAssessmentDto(
    val id: String,
    val courseId: String,
    val type: String,
    val title: String,
    val date: Long,
    val startTime: Int,
    val location: String,
    val seatNumber: String,
    val score: Double? = null,
    val maxScore: Double,
    val weight: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupAttendanceDto(
    val id: String,
    val courseId: String,
    val date: Long,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupTaskDto(
    val id: String,
    val courseId: String? = null,
    val title: String,
    val notes: String,
    val deadline: Long? = null,
    val isDone: Boolean = false,
    val reminderMinutesBefore: Int? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupStudyNoteDto(
    val id: String,
    val courseId: String? = null,
    val title: String,
    val content: String,
    val fileUri: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Serializable
data class BackupFocusSessionDto(
    val courseId: String? = null,
    val minutes: Int,
    val endedAtMillis: Long
)

@Serializable
data class BackupStudentProfileDto(
    val fullName: String = "",
    val universityName: String = "",
    val studentId: String = "",
    val entryYear: String = "",
    val degreeLevel: String = DegreeLevel.BACHELOR.storageKey,
    val selectedMajorId: String? = null,
    val customMajorName: String = "",
    val currentTerm: Int? = null
)

@Serializable
data class BackupRoadmapStateDto(
    val profile: BackupStudentProfileDto = BackupStudentProfileDto(),
    val priorCumulativeGpa: Double? = null,
    val onboardingCompleted: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val onboardingPlanSnapshot: OnboardingPlanSnapshot? = null,
    val targets: DegreeRoadmapTargets = DegreeRoadmapTargets(),
    val assignments: Map<String, DegreeCategory> = emptyMap(),
    val prerequisites: List<PrerequisiteRule> = emptyList()
)

@Serializable
data class UniMateBackupEnvelope(
    val schemaVersion: Int,
    val appId: String,
    val exportedAtUtc: Long,
    val preferences: BackupPreferencesDto,
    val semesters: List<BackupSemesterDto> = emptyList(),
    val courses: List<BackupCourseDto> = emptyList(),
    val classSessions: List<BackupClassSessionDto> = emptyList(),
    val assessments: List<BackupAssessmentDto> = emptyList(),
    val attendanceRecords: List<BackupAttendanceDto> = emptyList(),
    val tasks: List<BackupTaskDto> = emptyList(),
    val studyNotes: List<BackupStudyNoteDto> = emptyList(),
    val focusSessions: List<BackupFocusSessionDto> = emptyList(),
    val roadmapState: BackupRoadmapStateDto? = null,
    val examTopicsByExamId: Map<String, List<ExamTopicItem>>? = null
)

data class ValidatedBackupSnapshot(
    val summary: BackupSummary,
    val preferences: UserPreferences,
    val semesters: List<SemesterEntity>,
    val courses: List<CourseEntity>,
    val classSessions: List<ClassSessionEntity>,
    val assessments: List<AssessmentEntity>,
    val attendanceRecords: List<AttendanceEntity>,
    val tasks: List<TaskEntity>,
    val studyNotes: List<StudyNoteEntity>,
    val focusSessions: List<FocusSession> = emptyList(),
    val roadmapState: DegreeRoadmapSnapshot? = null,
    val examTopicsByExamId: Map<String, List<ExamTopicItem>>? = null
)

sealed interface BackupParseOutcome {
    data class Valid(val snapshot: ValidatedBackupSnapshot) : BackupParseOutcome
    data class Invalid(val error: BackupError) : BackupParseOutcome
}

@Singleton
class JsonBackupManager @Inject constructor(
    private val validateGradingRules: ValidateGradingRulesUseCase
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encodeBackup(
        preferences: UserPreferences,
        semesters: List<SemesterEntity>,
        courses: List<CourseEntity>,
        classSessions: List<ClassSessionEntity>,
        assessments: List<AssessmentEntity>,
        attendanceRecords: List<AttendanceEntity>,
        tasks: List<TaskEntity>,
        studyNotes: List<StudyNoteEntity>,
        focusSessions: List<FocusSession> = emptyList(),
        roadmapState: DegreeRoadmapSnapshot? = null,
        examTopicsByExamId: Map<String, List<ExamTopicItem>>? = null,
        exportedAtUtc: Long = System.currentTimeMillis()
    ): Pair<String, BackupSummary> {
        val envelope = UniMateBackupEnvelope(
            schemaVersion = UniMateBackupSchema.CURRENT_VERSION,
            appId = UniMateBackupSchema.EXPECTED_APP_ID,
            exportedAtUtc = exportedAtUtc,
            preferences = BackupPreferencesDto(
                language = preferences.language.name,
                calendarType = preferences.calendarType.name,
                themeMode = preferences.themeMode.name,
                gradingRules = BackupGradingRulesDto(
                    passingGrade = preferences.gradingRules.passingGrade,
                    maxGrade = preferences.gradingRules.maxGrade,
                    probationThreshold = preferences.gradingRules.probationThreshold,
                    totalSessionsPerCourse = preferences.gradingRules.totalSessionsPerCourse,
                    maxAbsences = preferences.gradingRules.maxAbsences,
                    repeatedCoursePolicy = preferences.gradingRules.repeatedCoursePolicy.name
                )
            ),
            semesters = semesters.map {
                BackupSemesterDto(
                    id = it.id,
                    title = it.title,
                    startDate = it.startDate,
                    endDate = it.endDate,
                    isActive = it.isActive,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            courses = courses.map {
                BackupCourseDto(
                    id = it.id,
                    semesterId = it.semesterId,
                    code = it.code,
                    name = it.name,
                    units = it.units,
                    type = it.type.name,
                    instructor = it.instructor,
                    status = it.status.name,
                    finalGrade = it.finalGrade,
                    countInGpa = it.countInGpa,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            classSessions = classSessions.map {
                BackupClassSessionDto(
                    id = it.id,
                    courseId = it.courseId,
                    dayOfWeek = it.dayOfWeek,
                    startTime = it.startTime,
                    endTime = it.endTime,
                    location = it.location,
                    weekType = it.weekType.name,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            assessments = assessments.map {
                BackupAssessmentDto(
                    id = it.id,
                    courseId = it.courseId,
                    type = it.type.name,
                    title = it.title,
                    date = it.date,
                    startTime = it.startTime,
                    location = it.location,
                    seatNumber = it.seatNumber,
                    score = it.score,
                    maxScore = it.maxScore,
                    weight = it.weight,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            attendanceRecords = attendanceRecords.map {
                BackupAttendanceDto(
                    id = it.id,
                    courseId = it.courseId,
                    date = it.date,
                    status = it.status.name,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            tasks = tasks.map {
                BackupTaskDto(
                    id = it.id,
                    courseId = it.courseId,
                    title = it.title,
                    notes = it.notes,
                    deadline = it.deadline,
                    isDone = it.isDone,
                    reminderMinutesBefore = it.reminderMinutesBefore,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            studyNotes = studyNotes.map {
                BackupStudyNoteDto(
                    id = it.id,
                    courseId = it.courseId,
                    title = it.title,
                    content = it.content,
                    fileUri = it.fileUri,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    deletedAt = it.deletedAt,
                    syncStatus = it.syncStatus.name
                )
            },
            focusSessions = focusSessions.map {
                BackupFocusSessionDto(
                    courseId = it.courseId,
                    minutes = it.minutes,
                    endedAtMillis = it.endedAtMillis
                )
            },
            roadmapState = roadmapState?.let { state ->
                BackupRoadmapStateDto(
                    profile = BackupStudentProfileDto(
                        fullName = state.profile.fullName,
                        universityName = state.profile.universityName,
                        studentId = state.profile.studentId,
                        entryYear = state.profile.entryYear,
                        degreeLevel = state.profile.degreeLevel.storageKey,
                        selectedMajorId = state.profile.selectedMajorId,
                        customMajorName = state.profile.customMajorName,
                        currentTerm = state.profile.currentTerm
                    ),
                    priorCumulativeGpa = state.priorCumulativeGpa,
                    onboardingCompleted = state.onboardingCompleted,
                    onboardingDismissed = state.onboardingDismissed,
                    onboardingPlanSnapshot = state.onboardingPlanSnapshot,
                    targets = state.targets,
                    assignments = state.assignments,
                    prerequisites = state.prerequisites
                )
            },
            examTopicsByExamId = examTopicsByExamId
        )

        val summary = BackupSummary(
            schemaVersion = envelope.schemaVersion,
            exportedAtUtc = exportedAtUtc,
            semesterCount = semesters.count { it.deletedAt == null },
            courseCount = courses.count { it.deletedAt == null },
            sessionCount = classSessions.count { it.deletedAt == null },
            assessmentCount = assessments.count { it.deletedAt == null },
            attendanceCount = attendanceRecords.count { it.deletedAt == null },
            taskCount = tasks.count { it.deletedAt == null },
            noteCount = studyNotes.count { it.deletedAt == null },
            focusSessionCount = focusSessions.size,
            examTopicCount = examTopicsByExamId?.values?.sumOf { it.size } ?: 0,
            hasProfileBackup = roadmapState?.profile?.hasAnyIdentity == true
        )
        return json.encodeToString(envelope) to summary
    }

    fun decodeAndValidate(rawJson: String): BackupParseOutcome {
        val envelope = try {
            json.decodeFromString<UniMateBackupEnvelope>(rawJson)
        } catch (_: SerializationException) {
            return BackupParseOutcome.Invalid(BackupError.InvalidJson)
        } catch (_: IllegalArgumentException) {
            return BackupParseOutcome.Invalid(BackupError.InvalidJson)
        }

        if (envelope.appId != UniMateBackupSchema.EXPECTED_APP_ID) {
            return BackupParseOutcome.Invalid(BackupError.UnsupportedAppId)
        }
        if (envelope.schemaVersion < 1 || envelope.schemaVersion > UniMateBackupSchema.CURRENT_VERSION) {
            return BackupParseOutcome.Invalid(BackupError.UnsupportedSchemaVersion(envelope.schemaVersion))
        }

        val language = parseEnum<AppLanguage>(envelope.preferences.language)
            ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
        val calendarType = parseEnum<CalendarType>(envelope.preferences.calendarType)
            ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
        val themeMode = parseEnum<ThemeMode>(envelope.preferences.themeMode)
            ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
        val repeatedPolicy = parseEnum<RepeatedCoursePolicy>(envelope.preferences.gradingRules.repeatedCoursePolicy)
            ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)

        val gradingRules = GradingRules(
            passingGrade = envelope.preferences.gradingRules.passingGrade,
            maxGrade = envelope.preferences.gradingRules.maxGrade,
            probationThreshold = envelope.preferences.gradingRules.probationThreshold,
            totalSessionsPerCourse = envelope.preferences.gradingRules.totalSessionsPerCourse,
            maxAbsences = envelope.preferences.gradingRules.maxAbsences,
            repeatedCoursePolicy = repeatedPolicy
        )
        when (val rulesResult = validateGradingRules(gradingRules)) {
            is GradingRuleValidationResult.Invalid -> {
                return BackupParseOutcome.Invalid(BackupError.InvalidGradingRules(rulesResult.error))
            }
            GradingRuleValidationResult.Valid -> Unit
        }

        val semesterIds = HashSet<String>()
        val semesters = mutableListOf<SemesterEntity>()
        for (dto in envelope.semesters) {
            if (dto.id.isBlank() || dto.title.isBlank() || dto.endDate < dto.startDate || !semesterIds.add(dto.id)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            semesters.add(
                SemesterEntity(
                    id = dto.id,
                    title = dto.title,
                    startDate = dto.startDate,
                    endDate = dto.endDate,
                    isActive = dto.isActive,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val courseIds = HashSet<String>()
        val courses = mutableListOf<CourseEntity>()
        for (dto in envelope.courses) {
            if (dto.id.isBlank() || dto.name.isBlank() || dto.units <= 0 || !courseIds.add(dto.id)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.semesterId !in semesterIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val grade = dto.finalGrade
            if (grade != null && (!grade.isFinite() || grade < 0.0)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            val type = parseEnum<CourseType>(dto.type)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            val status = parseEnum<CourseStatus>(dto.status)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            courses.add(
                CourseEntity(
                    id = dto.id,
                    semesterId = dto.semesterId,
                    code = dto.code,
                    name = dto.name,
                    units = dto.units,
                    type = type,
                    instructor = dto.instructor,
                    status = status,
                    finalGrade = grade,
                    countInGpa = dto.countInGpa,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val sessionIds = HashSet<String>()
        val sessions = mutableListOf<ClassSessionEntity>()
        for (dto in envelope.classSessions) {
            if (
                dto.id.isBlank() ||
                !sessionIds.add(dto.id) ||
                dto.dayOfWeek !in 0..6 ||
                dto.startTime !in 0..1439 ||
                dto.endTime !in 1..1440 ||
                dto.startTime >= dto.endTime
            ) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.courseId !in courseIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val weekType = parseEnum<WeekType>(dto.weekType)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            sessions.add(
                ClassSessionEntity(
                    id = dto.id,
                    courseId = dto.courseId,
                    dayOfWeek = dto.dayOfWeek,
                    startTime = dto.startTime,
                    endTime = dto.endTime,
                    location = dto.location,
                    weekType = weekType,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val assessmentIds = HashSet<String>()
        val assessments = mutableListOf<AssessmentEntity>()
        for (dto in envelope.assessments) {
            if (
                dto.id.isBlank() ||
                dto.title.isBlank() ||
                !assessmentIds.add(dto.id) ||
                dto.startTime !in 0..1439 ||
                !dto.maxScore.isFinite() ||
                dto.maxScore <= 0.0 ||
                !dto.weight.isFinite() ||
                dto.weight < 0.0 ||
                (dto.score != null && (!dto.score.isFinite() || dto.score < 0.0 || dto.score > dto.maxScore))
            ) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.courseId !in courseIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val type = parseEnum<AssessmentType>(dto.type)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            assessments.add(
                AssessmentEntity(
                    id = dto.id,
                    courseId = dto.courseId,
                    type = type,
                    title = dto.title,
                    date = dto.date,
                    startTime = dto.startTime,
                    location = dto.location,
                    seatNumber = dto.seatNumber,
                    score = dto.score,
                    maxScore = dto.maxScore,
                    weight = dto.weight,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val attendanceIds = HashSet<String>()
        val attendanceRecords = mutableListOf<AttendanceEntity>()
        for (dto in envelope.attendanceRecords) {
            if (dto.id.isBlank() || !attendanceIds.add(dto.id)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.courseId !in courseIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val status = parseEnum<AttendanceStatus>(dto.status)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            attendanceRecords.add(
                AttendanceEntity(
                    id = dto.id,
                    courseId = dto.courseId,
                    date = dto.date,
                    status = status,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val taskIds = HashSet<String>()
        val tasks = mutableListOf<TaskEntity>()
        for (dto in envelope.tasks) {
            if (
                dto.id.isBlank() ||
                dto.title.isBlank() ||
                !taskIds.add(dto.id) ||
                (dto.reminderMinutesBefore != null && dto.reminderMinutesBefore < 0)
            ) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.courseId != null && dto.courseId !in courseIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            tasks.add(
                TaskEntity(
                    id = dto.id,
                    courseId = dto.courseId,
                    title = dto.title,
                    notes = dto.notes,
                    deadline = dto.deadline,
                    isDone = dto.isDone,
                    reminderMinutesBefore = dto.reminderMinutesBefore,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val noteIds = HashSet<String>()
        val notes = mutableListOf<StudyNoteEntity>()
        for (dto in envelope.studyNotes) {
            if (dto.id.isBlank() || dto.title.isBlank() || !noteIds.add(dto.id)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            if (dto.courseId != null && dto.courseId !in courseIds) {
                return BackupParseOutcome.Invalid(BackupError.ReferentialIntegrityError)
            }
            val sync = parseEnum<SyncStatus>(dto.syncStatus)
                ?: return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            notes.add(
                StudyNoteEntity(
                    id = dto.id,
                    courseId = dto.courseId,
                    title = dto.title,
                    content = dto.content,
                    fileUri = dto.fileUri,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    deletedAt = dto.deletedAt,
                    syncStatus = sync
                )
            )
        }

        val focusSessions = mutableListOf<FocusSession>()
        for (dto in envelope.focusSessions) {
            if (dto.minutes <= 0 || dto.endedAtMillis <= 0L) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            val safeCourseId = dto.courseId?.takeIf { it in courseIds }
            focusSessions.add(
                FocusSession(
                    courseId = safeCourseId,
                    minutes = dto.minutes,
                    endedAtMillis = dto.endedAtMillis
                )
            )
        }

        val validatedRoadmapState = envelope.roadmapState?.let { dto ->
            val priorGpa = dto.priorCumulativeGpa
            if (priorGpa != null && (!priorGpa.isFinite() || priorGpa < 0.0)) {
                return BackupParseOutcome.Invalid(BackupError.InvalidEntityData)
            }
            val safeTerm = dto.profile.currentTerm?.takeIf { it in 1..12 }
            val safeAssignments = dto.assignments.filterKeys { it.isNotBlank() }
            val safePrereqs = dto.prerequisites.filter {
                it.courseName.isNotBlank() && it.requiredCourseName.isNotBlank()
            }
            DegreeRoadmapSnapshot(
                profile = StudentProfile(
                    fullName = dto.profile.fullName.trim(),
                    universityName = dto.profile.universityName.trim(),
                    studentId = dto.profile.studentId.trim(),
                    entryYear = dto.profile.entryYear.trim(),
                    degreeLevel = DegreeLevel.fromKey(dto.profile.degreeLevel),
                    selectedMajorId = dto.profile.selectedMajorId?.takeIf { it.isNotBlank() },
                    customMajorName = dto.profile.customMajorName.trim(),
                    currentTerm = safeTerm
                ),
                priorCumulativeGpa = priorGpa,
                onboardingCompleted = dto.onboardingCompleted,
                onboardingDismissed = dto.onboardingDismissed || dto.onboardingCompleted,
                onboardingPlanSnapshot = dto.onboardingPlanSnapshot,
                targets = dto.targets,
                assignments = safeAssignments,
                prerequisites = safePrereqs
            )
        }

        val validatedExamTopics = envelope.examTopicsByExamId?.let { rawMap ->
            rawMap.entries
                .filter { (examId, _) -> examId in assessmentIds }
                .mapNotNull { (examId, items) ->
                    val cleaned = items.filter { it.id.isNotBlank() && it.title.isNotBlank() }
                    if (cleaned.isEmpty()) null else examId to cleaned
                }
                .toMap()
        }

        val summary = BackupSummary(
            schemaVersion = envelope.schemaVersion,
            exportedAtUtc = envelope.exportedAtUtc,
            semesterCount = semesters.count { it.deletedAt == null },
            courseCount = courses.count { it.deletedAt == null },
            sessionCount = sessions.count { it.deletedAt == null },
            assessmentCount = assessments.count { it.deletedAt == null },
            attendanceCount = attendanceRecords.count { it.deletedAt == null },
            taskCount = tasks.count { it.deletedAt == null },
            noteCount = notes.count { it.deletedAt == null },
            focusSessionCount = focusSessions.size,
            examTopicCount = validatedExamTopics?.values?.sumOf { it.size } ?: 0,
            hasProfileBackup = validatedRoadmapState?.profile?.hasAnyIdentity == true
        )

        return BackupParseOutcome.Valid(
            ValidatedBackupSnapshot(
                summary = summary,
                preferences = UserPreferences(
                    language = language,
                    calendarType = calendarType,
                    themeMode = themeMode,
                    gradingRules = gradingRules
                ),
                semesters = semesters,
                courses = courses,
                classSessions = sessions,
                assessments = assessments,
                attendanceRecords = attendanceRecords,
                tasks = tasks,
                studyNotes = notes,
                focusSessions = focusSessions,
                roadmapState = validatedRoadmapState,
                examTopicsByExamId = validatedExamTopics
            )
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String): T? {
        return enumValues<T>().firstOrNull { it.name == raw }
    }
}
