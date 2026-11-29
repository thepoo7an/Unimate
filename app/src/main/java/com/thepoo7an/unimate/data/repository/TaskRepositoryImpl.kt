package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.local.dao.TaskDao
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<StudyTask>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): StudyTask? =
        taskDao.getById(id)?.toDomain()

    override suspend fun upsertTask(
        id: String?,
        courseId: String?,
        title: String,
        notes: String,
        deadline: Long?,
        isDone: Boolean,
        reminderMinutesBefore: Int?
    ): StudyTask {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title must not be blank" }
        require(reminderMinutesBefore == null || reminderMinutesBefore >= 0) {
            "Reminder offset must be non-negative"
        }

        val now = System.currentTimeMillis()
        val existing = id?.let { taskDao.getById(it) }
        val normalizedReminder = if (deadline != null) reminderMinutesBefore else null

        val entity = if (existing != null) {
            existing.copy(
                courseId = courseId,
                title = trimmedTitle,
                notes = notes.trim(),
                deadline = deadline,
                isDone = isDone,
                reminderMinutesBefore = normalizedReminder,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            TaskEntity(
                id = id ?: UUID.randomUUID().toString(),
                courseId = courseId,
                title = trimmedTitle,
                notes = notes.trim(),
                deadline = deadline,
                isDone = isDone,
                reminderMinutesBefore = normalizedReminder,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        taskDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun setTaskDone(id: String, isDone: Boolean): StudyTask? {
        val existing = taskDao.getById(id) ?: return null
        val updated = existing.copy(
            isDone = isDone,
            updatedAt = System.currentTimeMillis(),
            syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                SyncStatus.LOCAL_ONLY
            } else {
                SyncStatus.PENDING
            }
        )
        taskDao.upsert(updated)
        return updated.toDomain()
    }

    override suspend fun softDeleteTask(id: String) {
        taskDao.softDeleteById(id = id, deletedAt = System.currentTimeMillis())
    }
}
