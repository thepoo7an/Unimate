package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.usecase.AttendanceAlertLevel
import com.thepoo7an.unimate.domain.usecase.CalculateGpaUseCase
import com.thepoo7an.unimate.domain.usecase.ComputeSemesterIntelligenceUseCase
import com.thepoo7an.unimate.domain.usecase.DetectClassConflictUseCase
import com.thepoo7an.unimate.domain.usecase.EvaluateAttendanceUseCase
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationError
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationResult
import com.thepoo7an.unimate.domain.usecase.ShouldShowBackupReminder
import com.thepoo7an.unimate.domain.usecase.ValidateGradingRulesUseCase
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.presentation.calendar.CalendarSection
import com.thepoo7an.unimate.presentation.calendar.CalendarTasksViewModel
import com.thepoo7an.unimate.presentation.courses.CourseFilter
import com.thepoo7an.unimate.presentation.courses.CoursesViewModel
import com.thepoo7an.unimate.presentation.dashboard.DashboardViewModel
import com.thepoo7an.unimate.presentation.gpa.GpaViewModel
import com.thepoo7an.unimate.presentation.navigation.AppShellViewModel
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.presentation.settings.BackupFeedback
import com.thepoo7an.unimate.presentation.settings.SettingsViewModel
import com.thepoo7an.unimate.presentation.timetable.AcademicDay
import com.thepoo7an.unimate.presentation.timetable.TimetableViewModel
import com.thepoo7an.unimate.presentation.util.DateFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalCoroutinesApi::class)
class AppShellViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val fakeFormatter = DateFormatter { _, language, calendarType ->
        "${language.tag}:${calendarType.name}"
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `app shell defaults to persian jalali and system theme`() = runTest {
        val vm = AppShellViewModel(FakeSettingsRepository(), fakeFormatter, FakeAppUpdateGateway(), FakeStudentNewsGateway())
        val job = backgroundScope.launch(testDispatcher) { vm.uiState.collect() }

        val state = vm.uiState.value
        assertEquals(AppLanguage.PERSIAN, state.language)
        assertEquals(CalendarType.JALALI, state.calendarType)
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
        assertEquals("fa:JALALI", state.todayFormatted)
        job.cancel()
    }

    @Test
    fun `updating language calendar and theme persists through settings repository`() = runTest {
        val repo = FakeSettingsRepository()
        val vm = AppShellViewModel(repo, fakeFormatter, FakeAppUpdateGateway(), FakeStudentNewsGateway())
        val job = backgroundScope.launch(testDispatcher) { vm.uiState.collect() }

        vm.setLanguage(AppLanguage.ENGLISH)
        vm.setCalendarType(CalendarType.GREGORIAN)
        vm.setThemeMode(ThemeMode.DARK)

        val state = vm.uiState.value
        assertEquals(AppLanguage.ENGLISH, state.language)
        assertEquals(CalendarType.GREGORIAN, state.calendarType)
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals("en:GREGORIAN", state.todayFormatted)
        job.cancel()
    }

    @Test
    fun `timetable viewmodel starts week on saturday and filters odd even sessions`() = runTest {
        val semesterRepo = FakeSemesterRepository()
        val courseRepo = FakeCourseRepository()
        val sessionRepo = FakeClassSessionRepository()

        val sem = semesterRepo.createSemester("پاییز ۱۴۰۵", 1_700_000_000_000L, 1_710_000_000_000L, makeActive = true)
        val course = courseRepo.upsertCourse(
            semesterId = sem.id,
            code = "CE101",
            name = "مبانی برنامه‌سازی",
            units = 3,
            type = CourseType.THEORY,
            instructor = "دکتر احمدی",
            status = CourseStatus.IN_PROGRESS,
            finalGrade = null,
            countInGpa = true
        )

        val scheduleSync = FakeClassScheduleSync()
        val vm = TimetableViewModel(
            semesterRepository = semesterRepo,
            courseRepository = courseRepo,
            classSessionRepository = sessionRepo,
            assessmentRepository = FakeAssessmentRepository(),
            detectClassConflict = DetectClassConflictUseCase(),
            classScheduleSync = scheduleSync
        )
        val job = backgroundScope.launch(testDispatcher) { vm.uiState.collect() }

        assertEquals(AcademicDay.SATURDAY, vm.uiState.value.selectedDay)
        assertEquals(WeekType.EVERY, vm.uiState.value.selectedWeekParity)

        vm.saveSession(
            editingSessionId = null,
            courseId = course.id,
            dayOfWeek = AcademicDay.TUESDAY.dayIndex,
            startTime = 480,
            endTime = 570,
            location = "کلاس ۱۰۵",
            weekType = WeekType.ODD
        )

        vm.selectDay(AcademicDay.TUESDAY)
        vm.selectWeekParity(WeekType.ODD)
        assertEquals(1, vm.uiState.value.visibleDaySessions.size)

        vm.selectWeekParity(WeekType.EVEN)
        assertEquals(0, vm.uiState.value.visibleDaySessions.size)
        assertTrue(scheduleSync.rescheduleCount >= 1)
        assertTrue(scheduleSync.widgetRefreshCount >= 1)
        job.cancel()
    }

    @Test
    fun `courses calendar and gpa viewmodels manage courses attendance tasks and predictions`() = runTest {
        val semesterRepo = FakeSemesterRepository()
        val courseRepo = FakeCourseRepository()
        val assessmentRepo = FakeAssessmentRepository()
        val noteRepo = FakeStudyNoteRepository()
        val attendanceRepo = FakeAttendanceRepository()
        val taskRepo = FakeTaskRepository()
        val settingsRepo = FakeSettingsRepository()
        val scheduler = FakeTaskReminderScheduler()

        val coursesVm = CoursesViewModel(
            semesterRepository = semesterRepo,
            courseRepository = courseRepo,
            attendanceRepository = attendanceRepo,
            settingsRepository = settingsRepo,
            evaluateAttendance = EvaluateAttendanceUseCase()
        )
        val coursesJob = backgroundScope.launch(testDispatcher) { coursesVm.uiState.collect() }

        coursesVm.saveSemester(
            editingSemesterId = null,
            title = "پاییز ۱۴۰۵",
            startDate = 1_700_000_000_000L,
            endDate = 1_710_000_000_000L,
            makeActive = true
        )
        val semId = coursesVm.uiState.value.selectedSemester!!.id

        coursesVm.saveCourse(
            editingCourseId = null,
            semesterId = semId,
            code = "MATH101",
            name = "ریاضی عمومی ۱",
            units = 3,
            type = CourseType.THEORY,
            instructor = "دکتر رضایی",
            status = CourseStatus.PASSED,
            finalGrade = 17.5,
            countInGpa = true
        )

        coursesVm.selectFilter(CourseFilter.PASSED)
        assertEquals(1, coursesVm.uiState.value.filteredCourses.size)
        val courseId = coursesVm.uiState.value.filteredCourses.first().id

        coursesVm.logAttendance(courseId, 1_700_100_000_000L, AttendanceStatus.ABSENT)
        coursesVm.logAttendance(courseId, 1_700_200_000_000L, AttendanceStatus.ABSENT)
        assertEquals(
            AttendanceAlertLevel.WARNING,
            coursesVm.uiState.value.attendanceByCourse[courseId]?.alertLevel
        )

        val calendarVm = CalendarTasksViewModel(
            semesterRepository = semesterRepo,
            courseRepository = courseRepo,
            assessmentRepository = assessmentRepo,
            studyNoteRepository = noteRepo,
            taskRepository = taskRepo,
            reminderScheduler = scheduler
        )
        val calendarJob = backgroundScope.launch(testDispatcher) { calendarVm.uiState.collect() }

        calendarVm.selectSection(CalendarSection.NOTES)
        assertEquals(CalendarSection.NOTES, calendarVm.uiState.value.selectedSection)

        calendarVm.saveStudyNote(
            editingId = null,
            courseId = courseId,
            title = "خلاصه انتگرال",
            content = "فرمول‌های مهم",
            fileUri = null
        )
        assertEquals(1, calendarVm.uiState.value.notes.size)

        calendarVm.saveTask(
            editingId = null,
            courseId = courseId,
            title = "تمرین سری اول",
            notes = "فصل ۲",
            deadline = System.currentTimeMillis() + 86_400_000L,
            isDone = false,
            reminderMinutesBefore = 60
        )
        assertEquals(1, calendarVm.uiState.value.tasks.size)
        val savedTaskId = calendarVm.uiState.value.tasks.first().task.id
        assertTrue(scheduler.scheduledTaskIds.contains(savedTaskId))

        calendarVm.toggleTaskDone(savedTaskId, true)
        assertTrue(scheduler.cancelledTaskIds.contains(savedTaskId))

        val gpaVm = GpaViewModel(
            semesterRepository = semesterRepo,
            courseRepository = courseRepo,
            settingsRepository = settingsRepo,
            calculateGpa = CalculateGpaUseCase()
        )
        val gpaJob = backgroundScope.launch(testDispatcher) { gpaVm.uiState.collect() }
        assertEquals(17.5, gpaVm.uiState.value.officialSemester.gpa!!, 0.001)

        coursesJob.cancel()
        calendarJob.cancel()
        gpaJob.cancel()
    }

    @Test
    fun `grading rules validation enforces sensible bounds`() {
        val validator = ValidateGradingRulesUseCase()
        assertEquals(GradingRuleValidationResult.Valid, validator(GradingRules()))

        val invalidAbsences = validator(GradingRules(totalSessionsPerCourse = 10, maxAbsences = 12))
        assertTrue(invalidAbsences is GradingRuleValidationResult.Invalid)
        assertEquals(
            GradingRuleValidationError.INVALID_MAX_ABSENCES,
            (invalidAbsences as GradingRuleValidationResult.Invalid).error
        )

        val invalidPassing = validator(GradingRules(passingGrade = 25.0, maxGrade = 20.0))
        assertEquals(
            GradingRuleValidationError.INVALID_PASSING_GRADE,
            (invalidPassing as GradingRuleValidationResult.Invalid).error
        )
    }

    @Test
    fun `settings viewmodel manages backup export, import preview confirmation, crash reports, and error feedback`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val backupRepo = FakeBackupRepository(settingsRepo).apply {
            restoredGradingRulesOnImport = GradingRules(passingGrade = 12.0, maxGrade = 20.0, probationThreshold = 13.0)
        }
        val crashRepo = FakeCrashReportRepository(initialReport = "Stacktrace line 1")
        val scheduleSync = FakeClassScheduleSync()
        val vm = SettingsViewModel(
            settingsRepository = settingsRepo,
            validateGradingRules = ValidateGradingRulesUseCase(),
            backupRepository = backupRepo,
            crashReportRepository = crashRepo,
            classScheduleSync = scheduleSync,
            appUpdateRepository = FakeAppUpdateGateway()
        )

        assertTrue(vm.crashReportState.value.hasReports)
        assertEquals("Stacktrace line 1", vm.getShareableCrashReportText())
        vm.clearCrashReports()
        assertEquals(false, vm.crashReportState.value.hasReports)

        vm.exportBackupToUri("content://backup/export.json")
        assertTrue(vm.backupState.value.feedback is BackupFeedback.Exported)
        assertTrue(vm.backupState.value.lastBackupExportAt != null)

        vm.inspectBackupFromUri("content://backup/import.json")
        assertTrue(vm.backupState.value.pendingImport != null)

        vm.confirmPendingImport()
        assertTrue(vm.backupState.value.pendingImport == null)
        assertTrue(vm.backupState.value.feedback is BackupFeedback.Restored)
        assertEquals("12", vm.rulesState.value.passingGradeInput)

        backupRepo.nextInspectionResult = BackupInspectionResult.Invalid(BackupError.UnsupportedSchemaVersion(99))
        vm.inspectBackupFromUri("content://backup/bad.json")
        val errorFeedback = vm.backupState.value.feedback as BackupFeedback.Error
        assertEquals(BackupError.UnsupportedSchemaVersion(99), errorFeedback.error)

        vm.setClassRemindersEnabled(false)
        assertEquals(false, settingsRepo.preferences.first().classRemindersEnabled)
        assertTrue(scheduleSync.rescheduleCount >= 1)
    }

    @Test
    fun `dashboard viewmodel shows backup reminder when data exists and snoozes on dismiss`() = runTest {
        val semesterRepo = FakeSemesterRepository()
        val courseRepo = FakeCourseRepository()
        val sessionRepo = FakeClassSessionRepository()
        val assessmentRepo = FakeAssessmentRepository()
        val taskRepo = FakeTaskRepository()
        val settingsRepo = FakeSettingsRepository()

        val inMemoryDataStore = object : DataStore<Preferences> {
            private val state = MutableStateFlow(emptyPreferences())
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val updated = transform(state.value)
                state.value = updated
                return updated
            }
        }
        val roadmapStore = DegreeRoadmapStore(inMemoryDataStore)

        val dashboardVm = DashboardViewModel(
            semesterRepository = semesterRepo,
            courseRepository = courseRepo,
            classSessionRepository = sessionRepo,
            assessmentRepository = assessmentRepo,
            taskRepository = taskRepo,
            reminderScheduler = FakeTaskReminderScheduler(),
            settingsRepository = settingsRepo,
            degreeRoadmapStore = roadmapStore,
            shouldShowBackupReminder = ShouldShowBackupReminder(),
            computeSemesterIntelligence = ComputeSemesterIntelligenceUseCase()
        )
        val job = backgroundScope.launch(testDispatcher) { dashboardVm.uiState.collect() }

        assertEquals(false, dashboardVm.uiState.value.showBackupReminder)

        taskRepo.upsertTask(
            id = null,
            courseId = null,
            title = "تکلیف نمونه",
            notes = "",
            deadline = null,
            isDone = false,
            reminderMinutesBefore = null
        )
        assertEquals(true, dashboardVm.uiState.value.showBackupReminder)

        dashboardVm.dismissBackupReminder()
        assertEquals(false, dashboardVm.uiState.value.showBackupReminder)
        assertTrue(settingsRepo.preferences.first().backupReminderSnoozedUntil > System.currentTimeMillis())

        job.cancel()
    }
}

private class FakeAppUpdateGateway : com.thepoo7an.unimate.data.update.AppUpdateGateway {
    override val state = MutableStateFlow<com.thepoo7an.unimate.data.update.ApkUpdateState>(
        com.thepoo7an.unimate.data.update.ApkUpdateState.Idle
    )
    override val prefs: Flow<com.thepoo7an.unimate.data.update.AppUpdatePrefs> =
        MutableStateFlow(com.thepoo7an.unimate.data.update.AppUpdatePrefs())
    override suspend fun setOnlineUpdatesEnabled(enabled: Boolean) = Unit
    override suspend fun dismissAnnouncement(id: String) = Unit
    override suspend fun checkSilentlyIfDue() = Unit
    override suspend fun checkForUpdatesAndSync(manual: Boolean) = Unit
    override suspend fun downloadAndVerifyUpdate(update: com.thepoo7an.unimate.data.update.AvailableUpdate) = Unit
    override fun launchInstaller(apkFile: java.io.File) = com.thepoo7an.unimate.data.update.InstallLaunchResult.Launched
    override fun openReleasesPage(url: String) = Unit
}

private class FakeStudentNewsGateway : com.thepoo7an.unimate.data.news.StudentNewsGateway {
    override val items = MutableStateFlow<List<com.thepoo7an.unimate.data.news.StudentNewsItem>>(emptyList())
    override val lastUpdatedMillis = MutableStateFlow<Long?>(null)
    override val bookmarkedIds = MutableStateFlow<Set<String>>(emptySet())
    override val readIds = MutableStateFlow<Set<String>>(emptySet())
    override val unreadCount: Flow<Int> = MutableStateFlow(0)
    override suspend fun loadCached() = Unit
    override suspend fun refreshIfStale() = Unit
    override suspend fun refresh(manual: Boolean) = com.thepoo7an.unimate.data.news.NewsRefreshResult(true, 0)
    override suspend fun toggleBookmark(itemId: String) = Unit
    override suspend fun markAsRead(itemId: String) = Unit
    override suspend fun markAllRead() = Unit
}
