package com.thepoo7an.unimate

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thepoo7an.unimate.data.backup.JsonBackupManager
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.data.preferences.ExamSurvivalStore
import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.data.repository.BackupRepositoryImpl
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.FocusSession
import com.thepoo7an.unimate.domain.planning.OnboardingPlanSnapshot
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import com.thepoo7an.unimate.domain.planning.TermLoadLevel
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupExportResult
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.domain.model.BackupOperationResult
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UniMateBackupSchema
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationError
import com.thepoo7an.unimate.domain.usecase.ValidateGradingRulesUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = UniMateApplication::class)
class JsonBackupRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: UniMateDatabase
    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var reminderScheduler: FakeTaskReminderScheduler
    private lateinit var focusSessionStore: FocusSessionStore
    private lateinit var degreeRoadmapStore: DegreeRoadmapStore
    private lateinit var examSurvivalStore: ExamSurvivalStore
    private lateinit var dataStoreFile: java.io.File
    private lateinit var backupRepository: BackupRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, UniMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepository = FakeSettingsRepository()
        reminderScheduler = FakeTaskReminderScheduler()
        dataStoreFile = java.io.File.createTempFile("focus_test_", ".preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { dataStoreFile }
        )
        focusSessionStore = FocusSessionStore(dataStore)
        degreeRoadmapStore = DegreeRoadmapStore(dataStore)
        examSurvivalStore = ExamSurvivalStore(dataStore)
        backupRepository = BackupRepositoryImpl(
            context = context,
            database = database,
            settingsRepository = settingsRepository,
            reminderScheduler = reminderScheduler,
            jsonBackupManager = JsonBackupManager(ValidateGradingRulesUseCase()),
            focusSessionStore = focusSessionStore,
            degreeRoadmapStore = degreeRoadmapStore,
            examSurvivalStore = examSurvivalStore
        )
    }

    @After
    fun tearDown() {
        database.close()
        if (::dataStoreFile.isInitialized) {
            dataStoreFile.delete()
        }
    }

    @Test
    fun `full backup round-trip restores preferences, all Room tables, tombstones, and task reminders`() = runTest {
        val now = 1_760_000_000_000L
        settingsRepository.setLanguage(AppLanguage.ENGLISH)
        settingsRepository.setCalendarType(CalendarType.GREGORIAN)
        settingsRepository.setThemeMode(ThemeMode.DARK)
        val customRules = GradingRules(
            passingGrade = 12.0,
            maxGrade = 20.0,
            probationThreshold = 13.0,
            totalSessionsPerCourse = 14,
            maxAbsences = 2,
            repeatedCoursePolicy = RepeatedCoursePolicy.BEST
        )
        settingsRepository.updateGradingRules(customRules)

        database.semesterDao().upsert(
            SemesterEntity(
                id = "sem-1",
                title = "پاییز ۱۴۰۵",
                startDate = now,
                endDate = now + 90L * 86_400_000L,
                isActive = true,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING
            )
        )
        database.courseDao().upsert(
            CourseEntity(
                id = "course-1",
                semesterId = "sem-1",
                code = "CE301",
                name = "سیستم‌های عامل",
                units = 3,
                type = CourseType.THEORY,
                instructor = "دکتر کریمی",
                status = CourseStatus.IN_PROGRESS,
                finalGrade = null,
                countInGpa = true,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )
        database.classSessionDao().upsert(
            ClassSessionEntity(
                id = "sess-1",
                courseId = "course-1",
                dayOfWeek = 0,
                startTime = 540,
                endTime = 630,
                location = "تالار ۱",
                weekType = WeekType.ODD,
                createdAt = now,
                updatedAt = now
            )
        )
        database.assessmentDao().upsert(
            AssessmentEntity(
                id = "exam-1",
                courseId = "course-1",
                type = AssessmentType.FINAL,
                title = "پایان‌ترم",
                date = now + 30L * 86_400_000L,
                startTime = 540,
                location = "سالن امتحانات",
                seatNumber = "۲۴",
                score = 18.5,
                maxScore = 20.0,
                weight = 60.0,
                createdAt = now,
                updatedAt = now
            )
        )
        database.attendanceDao().upsert(
            AttendanceEntity(
                id = "att-1",
                courseId = "course-1",
                date = now + 86_400_000L,
                status = AttendanceStatus.ABSENT,
                createdAt = now,
                updatedAt = now
            )
        )
        database.taskDao().upsertAll(
            listOf(
                TaskEntity(
                    id = "task-active",
                    courseId = "course-1",
                    title = "پروژه زمان‌بندی",
                    notes = "ارسال در LMS",
                    deadline = now + 7L * 86_400_000L,
                    isDone = false,
                    reminderMinutesBefore = 60,
                    createdAt = now,
                    updatedAt = now
                ),
                TaskEntity(
                    id = "task-deleted",
                    courseId = null,
                    title = "تکلیف حذف‌شده",
                    notes = "",
                    deadline = null,
                    isDone = false,
                    reminderMinutesBefore = null,
                    createdAt = now,
                    updatedAt = now,
                    deletedAt = now + 5_000L,
                    syncStatus = SyncStatus.PENDING
                )
            )
        )
        database.studyNoteDao().upsert(
            StudyNoteEntity(
                id = "note-1",
                courseId = "course-1",
                title = "جزوه بن‌بست",
                content = "الگوریتم بانکدار",
                fileUri = "content://docs/os.pdf",
                createdAt = now,
                updatedAt = now
            )
        )

        focusSessionStore.add(
            FocusSession(courseId = "course-1", minutes = 25, endedAtMillis = now + 2_000L)
        )
        val savedProfile = StudentProfile(
            fullName = "سارا احمدی",
            universityName = "دانشگاه تهران",
            studentId = "40212345",
            entryYear = "1402",
            degreeLevel = DegreeLevel.BACHELOR,
            selectedMajorId = "ce",
            currentTerm = 5
        )
        degreeRoadmapStore.saveStudentProfile(savedProfile)
        degreeRoadmapStore.savePriorCumulativeGpa(16.75)
        degreeRoadmapStore.setOnboardingCompleted(true)
        degreeRoadmapStore.saveOnboardingPlanSnapshot(
            OnboardingPlanSnapshot(
                loadLevel = TermLoadLevel.BALANCED,
                currentTermUnits = 18,
                creditCeiling = 20,
                weeklyStudyHours = 24,
                dailyPomodoros = 4,
                estimatedSemestersLeft = 4,
                remainingUnits = 58
            )
        )
        degreeRoadmapStore.saveTargets(
            DegreeRoadmapTargets(
                generalUnits = 22,
                basicUnits = 20,
                coreUnits = 60,
                specializedUnits = 42
            )
        )
        degreeRoadmapStore.setCourseCategory("course-1", DegreeCategory.CORE)
        degreeRoadmapStore.savePrerequisites(
            listOf(PrerequisiteRule(id = "pre-1", courseName = "OS", requiredCourseName = "DS"))
        )
        examSurvivalStore.addTopic("exam-1", "فصل اول: فرآیندها")

        val exportResult = backupRepository.exportToJson()
        assertTrue(exportResult is BackupExportResult.Success)
        val exported = exportResult as BackupExportResult.Success
        assertEquals(UniMateBackupSchema.CURRENT_VERSION, exported.summary.schemaVersion)
        assertEquals(1, exported.summary.semesterCount)
        assertEquals(1, exported.summary.courseCount)
        assertEquals(1, exported.summary.taskCount)
        assertEquals(1, exported.summary.focusSessionCount)
        assertEquals(1, exported.summary.examTopicCount)
        assertTrue(exported.summary.hasProfileBackup)
        assertTrue(!exported.json.contains("lastBackupExportAt"))
        assertTrue(!exported.json.contains("backupReminderSnoozedUntil"))

        val tempBackupFile = java.io.File(context.cacheDir, "test_export.json")
        val uriExport = backupRepository.exportToUri(android.net.Uri.fromFile(tempBackupFile).toString())
        assertTrue(uriExport is BackupOperationResult.Success)
        assertTrue(settingsRepository.preferences.first().lastBackupExportAt != null)
        tempBackupFile.delete()

        // Mutate database & settings to simulate restoring onto a different device state
        settingsRepository.setLanguage(AppLanguage.PERSIAN)
        settingsRepository.setThemeMode(ThemeMode.LIGHT)
        settingsRepository.resetGradingRulesToDefault()
        database.studyNoteDao().deleteAllPhysical()
        database.taskDao().deleteAllPhysical()
        database.attendanceDao().deleteAllPhysical()
        database.assessmentDao().deleteAllPhysical()
        database.classSessionDao().deleteAllPhysical()
        database.courseDao().deleteAllPhysical()
        database.semesterDao().deleteAllPhysical()
        database.taskDao().upsert(
            TaskEntity(
                id = "stale-task",
                courseId = null,
                title = "تکلیف قدیمی",
                notes = "",
                deadline = now + 86_400_000L,
                isDone = false,
                reminderMinutesBefore = 15,
                createdAt = now,
                updatedAt = now
            )
        )
        degreeRoadmapStore.saveStudentProfile(StudentProfile(fullName = "کاربر موقت"))
        degreeRoadmapStore.savePriorCumulativeGpa(null)
        degreeRoadmapStore.setOnboardingCompleted(false)
        examSurvivalStore.replaceAll(emptyMap())
        degreeRoadmapStore.saveStudentProfile(StudentProfile(fullName = "کاربر موقت"))
        degreeRoadmapStore.savePriorCumulativeGpa(null)
        degreeRoadmapStore.setOnboardingCompleted(false)
        examSurvivalStore.replaceAll(emptyMap())

        val inspection = backupRepository.inspectBackupJson(exported.json)
        assertTrue(inspection is BackupInspectionResult.Valid)

        val restoreResult = backupRepository.restoreFromJson(exported.json)
        assertTrue(restoreResult is BackupOperationResult.Success)

        val restoredPrefs = settingsRepository.preferences.first()
        assertEquals(AppLanguage.ENGLISH, restoredPrefs.language)
        assertEquals(CalendarType.GREGORIAN, restoredPrefs.calendarType)
        assertEquals(ThemeMode.DARK, restoredPrefs.themeMode)
        assertEquals(customRules, restoredPrefs.gradingRules)

        assertEquals(1, database.semesterDao().getAllRaw().size)
        assertEquals(SyncStatus.PENDING, database.semesterDao().getAllRaw().first().syncStatus)
        assertEquals(1, database.courseDao().getAllRaw().size)
        assertEquals(1, database.classSessionDao().getAllRaw().size)
        assertEquals(1, database.assessmentDao().getAllRaw().size)
        assertEquals("۲۴", database.assessmentDao().getAllRaw().first().seatNumber)
        assertEquals(1, database.attendanceDao().getAllRaw().size)
        assertEquals(2, database.taskDao().getAllRaw().size)
        assertEquals(1, database.taskDao().observeAll().first().size)
        assertEquals(1, database.studyNoteDao().getAllRaw().size)
        val restoredFocus = focusSessionStore.getAll()
        assertEquals(1, restoredFocus.size)
        assertEquals("course-1", restoredFocus.first().courseId)
        assertEquals(25, restoredFocus.first().minutes)

        val restoredProfile = degreeRoadmapStore.studentProfile.first()
        assertEquals("سارا احمدی", restoredProfile.fullName)
        assertEquals("دانشگاه تهران", restoredProfile.universityName)
        assertEquals("40212345", restoredProfile.studentId)
        assertEquals("ce", restoredProfile.selectedMajorId)
        assertEquals(5, restoredProfile.currentTerm)
        assertEquals(16.75, degreeRoadmapStore.priorCumulativeGpa.first() ?: 0.0, 0.001)
        assertTrue(degreeRoadmapStore.onboardingCompleted.first())
        assertEquals(18, degreeRoadmapStore.onboardingPlanSnapshot.first()?.currentTermUnits)
        assertEquals(DegreeCategory.CORE, degreeRoadmapStore.assignments.first()["course-1"])
        assertEquals(1, degreeRoadmapStore.prerequisites.first().size)
        val restoredTopics = examSurvivalStore.getAll()["exam-1"].orEmpty()
        assertEquals(1, restoredTopics.size)
        assertEquals("فصل اول: فرآیندها", restoredTopics.first().title)

        assertTrue(reminderScheduler.cancelledTaskIds.contains("stale-task"))
        assertTrue(reminderScheduler.scheduledTaskIds.contains("task-active"))
    }

    @Test
    fun `invalid schema version, wrong appId, broken foreign keys, and malformed JSON fail without modifying DB`() = runTest {
        val now = 1_760_000_000_000L
        database.semesterDao().upsert(
            SemesterEntity(
                id = "existing-sem",
                title = "ترم فعلی",
                startDate = now,
                endDate = now + 10_000L,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
        val validJson = (backupRepository.exportToJson() as BackupExportResult.Success).json

        val malformed = backupRepository.restoreFromJson("{not valid json")
        assertEquals(BackupOperationResult.Failure(BackupError.InvalidJson), malformed)

        val wrongAppJson = validJson.replace(
            "\"appId\": \"com.thepoo7an.unimate\"",
            "\"appId\": \"com.other.app\""
        )
        assertEquals(
            BackupOperationResult.Failure(BackupError.UnsupportedAppId),
            backupRepository.restoreFromJson(wrongAppJson)
        )

        val unsupportedVersionJson = validJson.replace(
            "\"schemaVersion\": 1",
            "\"schemaVersion\": 99"
        )
        assertEquals(
            BackupOperationResult.Failure(BackupError.UnsupportedSchemaVersion(99)),
            backupRepository.restoreFromJson(unsupportedVersionJson)
        )

        val invalidRulesJson = validJson.replace(
            "\"passingGrade\": 10.0",
            "\"passingGrade\": 25.0"
        )
        assertEquals(
            BackupOperationResult.Failure(
                BackupError.InvalidGradingRules(GradingRuleValidationError.INVALID_PASSING_GRADE)
            ),
            backupRepository.restoreFromJson(invalidRulesJson)
        )

        val brokenFkJson = validJson.replace(
            "\"courses\": []",
            """
            "courses": [
              {
                "id": "orphan-course",
                "semesterId": "non-existent-sem",
                "code": "CS101",
                "name": "مبانی",
                "units": 3,
                "type": "THEORY",
                "instructor": "",
                "status": "IN_PROGRESS",
                "createdAt": 1000,
                "updatedAt": 1000
              }
            ]
            """.trimIndent()
        )
        assertEquals(
            BackupOperationResult.Failure(BackupError.ReferentialIntegrityError),
            backupRepository.restoreFromJson(brokenFkJson)
        )

        // Ensure existing semester remained completely untouched after all failed restores
        val remaining = database.semesterDao().getAllRaw()
        assertEquals(1, remaining.size)
        assertEquals("existing-sem", remaining.first().id)
    }

    @Test
    fun `legacy backup without focusSessions field still validates and restores`() = runTest {
        val now = 1_760_000_000_000L
        database.semesterDao().upsert(
            SemesterEntity(
                id = "legacy-sem",
                title = "بهار ۱۴۰۵",
                startDate = now,
                endDate = now + 86_400_000L,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
        degreeRoadmapStore.saveStudentProfile(StudentProfile(fullName = "علی رضایی", currentTerm = 3))
        val exported = (backupRepository.exportToJson() as BackupExportResult.Success).json
        val jsonParser = kotlinx.serialization.json.Json
        val rootObj = jsonParser.decodeFromString<kotlinx.serialization.json.JsonObject>(exported)
        val withoutNewFields = jsonParser.encodeToString(
            kotlinx.serialization.json.JsonObject.serializer(),
            kotlinx.serialization.json.JsonObject(
                rootObj.filterKeys {
                    it != "focusSessions" && it != "roadmapState" && it != "examTopicsByExamId"
                }
            )
        )
        val inspection = backupRepository.inspectBackupJson(withoutNewFields)
        assertTrue(inspection is BackupInspectionResult.Valid)
        val restore = backupRepository.restoreFromJson(withoutNewFields)
        assertTrue(restore is BackupOperationResult.Success)
        assertEquals(0, focusSessionStore.getAll().size)
        // Legacy backups missing roadmapState keep existing local profile intact
        assertEquals("علی رضایی", degreeRoadmapStore.studentProfile.first().fullName)
    }
}
