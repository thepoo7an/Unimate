package com.thepoo7an.unimate.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.thepoo7an.unimate.data.backup.BackupParseOutcome
import com.thepoo7an.unimate.data.backup.JsonBackupManager
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.data.preferences.ExamSurvivalStore
import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupExportResult
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.domain.model.BackupOperationResult
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import com.thepoo7an.unimate.domain.repository.BackupRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: UniMateDatabase,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: TaskReminderScheduler,
    private val jsonBackupManager: JsonBackupManager,
    private val focusSessionStore: FocusSessionStore,
    private val degreeRoadmapStore: DegreeRoadmapStore,
    private val examSurvivalStore: ExamSurvivalStore
) : BackupRepository {

    override suspend fun exportToJson(): BackupExportResult = withContext(Dispatchers.IO) {
        try {
            val preferences = settingsRepository.preferences.first()
            val semesters = database.semesterDao().getAllRaw()
            val courses = database.courseDao().getAllRaw()
            val sessions = database.classSessionDao().getAllRaw()
            val assessments = database.assessmentDao().getAllRaw()
            val attendance = database.attendanceDao().getAllRaw()
            val tasks = database.taskDao().getAllRaw()
            val notes = database.studyNoteDao().getAllRaw()
            val focusSessions = focusSessionStore.getAll()
            val roadmapState = degreeRoadmapStore.exportSnapshot()
            val examTopics = examSurvivalStore.getAll()

            val (json, summary) = jsonBackupManager.encodeBackup(
                preferences = preferences,
                semesters = semesters,
                courses = courses,
                classSessions = sessions,
                assessments = assessments,
                attendanceRecords = attendance,
                tasks = tasks,
                studyNotes = notes,
                focusSessions = focusSessions,
                roadmapState = roadmapState,
                examTopicsByExamId = examTopics
            )
            BackupExportResult.Success(json = json, summary = summary)
        } catch (_: Exception) {
            BackupExportResult.Failure(BackupError.IoFailure)
        }
    }

    override suspend fun exportToUri(uriString: String): BackupOperationResult = withContext(Dispatchers.IO) {
        when (val exported = exportToJson()) {
            is BackupExportResult.Failure -> BackupOperationResult.Failure(exported.error)
            is BackupExportResult.Success -> {
                try {
                    val uri = Uri.parse(uriString)
                    val outputStream = context.contentResolver.openOutputStream(uri)
                        ?: return@withContext BackupOperationResult.Failure(BackupError.IoFailure)
                    outputStream.use { stream ->
                        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                            writer.write(exported.json)
                        }
                    }
                    settingsRepository.setLastBackupExportAt(System.currentTimeMillis())
                    BackupOperationResult.Success(exported.summary)
                } catch (_: IOException) {
                    BackupOperationResult.Failure(BackupError.IoFailure)
                } catch (_: SecurityException) {
                    BackupOperationResult.Failure(BackupError.IoFailure)
                }
            }
        }
    }

    override suspend fun inspectBackupJson(rawJson: String): BackupInspectionResult = withContext(Dispatchers.Default) {
        when (val outcome = jsonBackupManager.decodeAndValidate(rawJson)) {
            is BackupParseOutcome.Invalid -> BackupInspectionResult.Invalid(outcome.error)
            is BackupParseOutcome.Valid -> BackupInspectionResult.Valid(
                rawJson = rawJson,
                summary = outcome.snapshot.summary
            )
        }
    }

    override suspend fun inspectBackupFromUri(uriString: String): BackupInspectionResult = withContext(Dispatchers.IO) {
        val rawJson = try {
            val uri = Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupInspectionResult.Invalid(BackupError.IoFailure)
            inputStream.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        } catch (_: IOException) {
            return@withContext BackupInspectionResult.Invalid(BackupError.IoFailure)
        } catch (_: SecurityException) {
            return@withContext BackupInspectionResult.Invalid(BackupError.IoFailure)
        }
        inspectBackupJson(rawJson)
    }

    override suspend fun restoreFromJson(rawJson: String): BackupOperationResult = withContext(Dispatchers.IO) {
        val snapshot = when (val outcome = jsonBackupManager.decodeAndValidate(rawJson)) {
            is BackupParseOutcome.Invalid -> return@withContext BackupOperationResult.Failure(outcome.error)
            is BackupParseOutcome.Valid -> outcome.snapshot
        }

        val previousPendingIds = database.taskDao().getPendingReminders().map { it.id }

        try {
            database.withTransaction {
                database.studyNoteDao().deleteAllPhysical()
                database.taskDao().deleteAllPhysical()
                database.attendanceDao().deleteAllPhysical()
                database.assessmentDao().deleteAllPhysical()
                database.classSessionDao().deleteAllPhysical()
                database.courseDao().deleteAllPhysical()
                database.semesterDao().deleteAllPhysical()

                database.semesterDao().upsertAll(snapshot.semesters)
                database.courseDao().upsertAll(snapshot.courses)
                database.classSessionDao().upsertAll(snapshot.classSessions)
                database.assessmentDao().upsertAll(snapshot.assessments)
                database.attendanceDao().upsertAll(snapshot.attendanceRecords)
                database.taskDao().upsertAll(snapshot.tasks)
                database.studyNoteDao().upsertAll(snapshot.studyNotes)
            }
        } catch (_: Exception) {
            return@withContext BackupOperationResult.Failure(BackupError.IoFailure)
        }

        settingsRepository.setLanguage(snapshot.preferences.language)
        settingsRepository.setCalendarType(snapshot.preferences.calendarType)
        settingsRepository.setThemeMode(snapshot.preferences.themeMode)
        settingsRepository.updateGradingRules(snapshot.preferences.gradingRules)
        focusSessionStore.replaceAll(snapshot.focusSessions)
        snapshot.roadmapState?.let { degreeRoadmapStore.restoreSnapshot(it) }
        snapshot.examTopicsByExamId?.let { examSurvivalStore.replaceAll(it) }

        previousPendingIds.forEach(reminderScheduler::cancel)
        val restoredPending = database.taskDao().getPendingReminders().map { it.toDomain() }
        reminderScheduler.rescheduleAll(restoredPending)

        BackupOperationResult.Success(snapshot.summary)
    }
}
