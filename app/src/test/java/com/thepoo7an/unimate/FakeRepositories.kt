package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupExportResult
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.domain.model.BackupOperationResult
import com.thepoo7an.unimate.domain.model.BackupSummary
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.model.UserPreferences
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.notification.ClassScheduleSync
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.AttendanceRepository
import com.thepoo7an.unimate.domain.repository.BackupRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.CrashReportRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.repository.StudyNoteRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setLanguage(language: AppLanguage) {
        state.value = state.value.copy(language = language)
    }

    override suspend fun setCalendarType(calendarType: CalendarType) {
        state.value = state.value.copy(calendarType = calendarType)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }

    override suspend fun updateGradingRules(rules: GradingRules) {
        state.value = state.value.copy(gradingRules = rules)
    }

    override suspend fun resetGradingRulesToDefault() {
        state.value = state.value.copy(gradingRules = GradingRules())
    }

    override suspend fun setLastBackupExportAt(epochMillis: Long) {
        state.value = state.value.copy(lastBackupExportAt = epochMillis)
    }

    override suspend fun setBackupReminderSnoozedUntil(epochMillis: Long) {
        state.value = state.value.copy(backupReminderSnoozedUntil = epochMillis)
    }

    override suspend fun setClassRemindersEnabled(enabled: Boolean) {
        state.value = state.value.copy(classRemindersEnabled = enabled)
    }

    override suspend fun setClassReminderMinutesBefore(minutes: Int) {
        state.value = state.value.copy(classReminderMinutesBefore = minutes)
    }

    override suspend fun setAutoDndEnabled(enabled: Boolean) {
        state.value = state.value.copy(autoDndEnabled = enabled)
    }
}

class FakeSemesterRepository : SemesterRepository {
    private val items = MutableStateFlow<List<Semester>>(emptyList())

    override fun observeSemesters(): Flow<List<Semester>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override fun observeActiveSemester(): Flow<Semester?> = items.map { list ->
        list.firstOrNull { it.deletedAt == null && it.isActive }
    }

    override suspend fun getById(id: String): Semester? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun createSemester(
        title: String,
        startDate: Long,
        endDate: Long,
        makeActive: Boolean
    ): Semester {
        val now = System.currentTimeMillis()
        val activate = makeActive || items.value.none { it.deletedAt == null }
        val created = Semester(
            id = UUID.randomUUID().toString(),
            title = title,
            startDate = startDate,
            endDate = endDate,
            isActive = activate,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.map {
            if (activate) it.copy(isActive = false) else it
        } + created
        return created
    }

    override suspend fun updateSemester(
        id: String,
        title: String,
        startDate: Long,
        endDate: Long,
        isActive: Boolean
    ) {
        items.value = items.value.map { sem ->
            when {
                sem.id == id -> sem.copy(
                    title = title,
                    startDate = startDate,
                    endDate = endDate,
                    isActive = isActive
                )
                isActive -> sem.copy(isActive = false)
                else -> sem
            }
        }
    }

    override suspend fun setActiveSemester(id: String) {
        items.value = items.value.map { it.copy(isActive = it.id == id) }
    }

    override suspend fun softDeleteSemester(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now, isActive = false) else it
        }
    }
}

class FakeCourseRepository : CourseRepository {
    private val items = MutableStateFlow<List<Course>>(emptyList())

    override fun observeAllCourses(): Flow<List<Course>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override fun observeCoursesBySemester(semesterId: String): Flow<List<Course>> = items.map { list ->
        list.filter { it.deletedAt == null && it.semesterId == semesterId }
    }

    override suspend fun getById(id: String): Course? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun upsertCourse(
        id: String?,
        semesterId: String,
        code: String,
        name: String,
        units: Int,
        type: CourseType,
        instructor: String,
        status: CourseStatus,
        finalGrade: Double?,
        countInGpa: Boolean
    ): Course {
        val now = System.currentTimeMillis()
        val existing = id?.let { targetId -> items.value.firstOrNull { it.id == targetId } }
        val course = existing?.copy(
            semesterId = semesterId,
            code = code,
            name = name,
            units = units,
            type = type,
            instructor = instructor,
            status = status,
            finalGrade = finalGrade,
            countInGpa = countInGpa,
            updatedAt = now
        ) ?: Course(
            id = id ?: UUID.randomUUID().toString(),
            semesterId = semesterId,
            code = code,
            name = name,
            units = units,
            type = type,
            instructor = instructor,
            status = status,
            finalGrade = finalGrade,
            countInGpa = countInGpa,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == course.id } + course
        return course
    }

    override suspend fun softDeleteCourse(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeClassSessionRepository : ClassSessionRepository {
    private val items = MutableStateFlow<List<ClassSession>>(emptyList())

    override fun observeAllSessions(): Flow<List<ClassSession>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override fun observeSessionsByCourse(courseId: String): Flow<List<ClassSession>> = items.map { list ->
        list.filter { it.deletedAt == null && it.courseId == courseId }
    }

    override suspend fun getById(id: String): ClassSession? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun upsertSession(
        id: String?,
        courseId: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ): ClassSession {
        val now = System.currentTimeMillis()
        val session = ClassSession(
            id = id ?: UUID.randomUUID().toString(),
            courseId = courseId,
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            location = location,
            weekType = weekType,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == session.id } + session
        return session
    }

    override suspend fun softDeleteSession(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeAssessmentRepository : AssessmentRepository {
    private val items = MutableStateFlow<List<Assessment>>(emptyList())

    override fun observeAllAssessments(): Flow<List<Assessment>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override fun observeAssessmentsByCourse(courseId: String): Flow<List<Assessment>> = items.map { list ->
        list.filter { it.deletedAt == null && it.courseId == courseId }
    }

    override suspend fun getById(id: String): Assessment? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun upsertAssessment(
        id: String?,
        courseId: String,
        type: AssessmentType,
        title: String,
        date: Long,
        startTime: Int,
        location: String,
        seatNumber: String,
        score: Double?,
        maxScore: Double,
        weight: Double
    ): Assessment {
        val now = System.currentTimeMillis()
        val assessment = Assessment(
            id = id ?: UUID.randomUUID().toString(),
            courseId = courseId,
            type = type,
            title = title,
            date = date,
            startTime = startTime,
            location = location,
            seatNumber = seatNumber,
            score = score,
            maxScore = maxScore,
            weight = weight,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == assessment.id } + assessment
        return assessment
    }

    override suspend fun softDeleteAssessment(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeStudyNoteRepository : StudyNoteRepository {
    private val items = MutableStateFlow<List<StudyNote>>(emptyList())

    override fun observeAllNotes(): Flow<List<StudyNote>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override suspend fun getById(id: String): StudyNote? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun upsertNote(
        id: String?,
        courseId: String?,
        title: String,
        content: String,
        fileUri: String?
    ): StudyNote {
        val now = System.currentTimeMillis()
        val note = StudyNote(
            id = id ?: UUID.randomUUID().toString(),
            courseId = courseId,
            title = title,
            content = content,
            fileUri = fileUri,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == note.id } + note
        return note
    }

    override suspend fun softDeleteNote(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeAttendanceRepository : AttendanceRepository {
    private val items = MutableStateFlow<List<AttendanceRecord>>(emptyList())

    override fun observeAllRecords(): Flow<List<AttendanceRecord>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override fun observeRecordsByCourse(courseId: String): Flow<List<AttendanceRecord>> = items.map { list ->
        list.filter { it.deletedAt == null && it.courseId == courseId }
    }

    override suspend fun recordAttendance(
        id: String?,
        courseId: String,
        date: Long,
        status: AttendanceStatus
    ): AttendanceRecord {
        val now = System.currentTimeMillis()
        val record = AttendanceRecord(
            id = id ?: UUID.randomUUID().toString(),
            courseId = courseId,
            date = date,
            status = status,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == record.id } + record
        return record
    }

    override suspend fun softDeleteRecord(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeTaskRepository : TaskRepository {
    private val items = MutableStateFlow<List<StudyTask>>(emptyList())

    override fun observeAllTasks(): Flow<List<StudyTask>> = items.map { list ->
        list.filter { it.deletedAt == null }
    }

    override suspend fun getById(id: String): StudyTask? =
        items.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun upsertTask(
        id: String?,
        courseId: String?,
        title: String,
        notes: String,
        deadline: Long?,
        isDone: Boolean,
        reminderMinutesBefore: Int?
    ): StudyTask {
        val now = System.currentTimeMillis()
        val task = StudyTask(
            id = id ?: UUID.randomUUID().toString(),
            courseId = courseId,
            title = title,
            notes = notes,
            deadline = deadline,
            isDone = isDone,
            reminderMinutesBefore = if (deadline != null) reminderMinutesBefore else null,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value.filterNot { it.id == task.id } + task
        return task
    }

    override suspend fun setTaskDone(id: String, isDone: Boolean): StudyTask? {
        var updated: StudyTask? = null
        items.value = items.value.map { task ->
            if (task.id == id) {
                task.copy(isDone = isDone, updatedAt = System.currentTimeMillis()).also { updated = it }
            } else {
                task
            }
        }
        return updated
    }

    override suspend fun softDeleteTask(id: String) {
        val now = System.currentTimeMillis()
        items.value = items.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
    }
}

class FakeTaskReminderScheduler : TaskReminderScheduler {
    val scheduledTaskIds = mutableSetOf<String>()
    val cancelledTaskIds = mutableListOf<String>()

    override fun schedule(task: StudyTask) {
        if (!task.isDone && task.deadline != null && task.reminderMinutesBefore != null) {
            scheduledTaskIds.add(task.id)
        } else {
            cancel(task.id)
        }
    }

    override fun cancel(taskId: String) {
        scheduledTaskIds.remove(taskId)
        cancelledTaskIds.add(taskId)
    }

    override fun rescheduleAll(tasks: List<StudyTask>) {
        tasks.forEach(::schedule)
    }
}

class FakeClassScheduleSync : ClassScheduleSync {
    var rescheduleCount: Int = 0
    val cancelledSessionIds = mutableListOf<String>()
    var widgetRefreshCount: Int = 0

    override suspend fun rescheduleAll() {
        rescheduleCount += 1
    }

    override fun cancelSession(sessionId: String) {
        cancelledSessionIds.add(sessionId)
    }

    override fun refreshWidget() {
        widgetRefreshCount += 1
    }
}

class FakeBackupRepository(
    private val settingsRepository: SettingsRepository? = null
) : BackupRepository {
    var nextInspectionResult: BackupInspectionResult = BackupInspectionResult.Valid(
        rawJson = "{}",
        summary = BackupSummary(
            schemaVersion = 1,
            exportedAtUtc = 1_760_000_000_000L,
            semesterCount = 1,
            courseCount = 2,
            sessionCount = 3,
            assessmentCount = 1,
            attendanceCount = 2,
            taskCount = 2,
            noteCount = 1
        )
    )
    var nextExportResult: BackupOperationResult = BackupOperationResult.Success(
        BackupSummary(
            schemaVersion = 1,
            exportedAtUtc = 1_760_000_000_000L,
            semesterCount = 1,
            courseCount = 2,
            sessionCount = 3,
            assessmentCount = 1,
            attendanceCount = 2,
            taskCount = 2,
            noteCount = 1
        )
    )
    var restoredGradingRulesOnImport: GradingRules? = null

    override suspend fun exportToJson(): BackupExportResult =
        BackupExportResult.Failure(BackupError.IoFailure)

    override suspend fun exportToUri(uriString: String): BackupOperationResult {
        if (nextExportResult is BackupOperationResult.Success) {
            settingsRepository?.setLastBackupExportAt(System.currentTimeMillis())
        }
        return nextExportResult
    }

    override suspend fun inspectBackupJson(rawJson: String): BackupInspectionResult =
        nextInspectionResult

    override suspend fun inspectBackupFromUri(uriString: String): BackupInspectionResult =
        nextInspectionResult

    override suspend fun restoreFromJson(rawJson: String): BackupOperationResult {
        return when (val inspection = nextInspectionResult) {
            is BackupInspectionResult.Invalid -> BackupOperationResult.Failure(inspection.error)
            is BackupInspectionResult.Valid -> {
                restoredGradingRulesOnImport?.let { rules ->
                    settingsRepository?.updateGradingRules(rules)
                }
                BackupOperationResult.Success(inspection.summary)
            }
        }
    }
}

class FakeCrashReportRepository(
    initialReport: String? = null
) : CrashReportRepository {
    var reportText: String? = initialReport
    var clearedCount: Int = 0

    override fun hasCrashReports(): Boolean = !reportText.isNullOrEmpty()

    override fun getLatestCrashReportText(maxBytes: Int): String? {
        val current = reportText ?: return null
        return if (current.toByteArray(Charsets.UTF_8).size <= maxBytes) {
            current
        } else {
            current.take(maxBytes)
        }
    }

    override fun clearCrashReports() {
        reportText = null
        clearedCount += 1
    }
}
