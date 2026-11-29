package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.local.dao.StudyNoteDao
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.StudyNoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyNoteRepositoryImpl @Inject constructor(
    private val studyNoteDao: StudyNoteDao
) : StudyNoteRepository {

    override fun observeAllNotes(): Flow<List<StudyNote>> =
        studyNoteDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): StudyNote? =
        studyNoteDao.getById(id)?.toDomain()

    override suspend fun upsertNote(
        id: String?,
        courseId: String?,
        title: String,
        content: String,
        fileUri: String?
    ): StudyNote {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Note title must not be blank" }

        val now = System.currentTimeMillis()
        val existing = id?.let { studyNoteDao.getById(it) }
        val normalizedFileUri = fileUri?.trim()?.takeIf { it.isNotEmpty() }
        val entity = if (existing != null) {
            existing.copy(
                courseId = courseId,
                title = trimmedTitle,
                content = content.trim(),
                fileUri = normalizedFileUri,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            StudyNoteEntity(
                id = id ?: UUID.randomUUID().toString(),
                courseId = courseId,
                title = trimmedTitle,
                content = content.trim(),
                fileUri = normalizedFileUri,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        studyNoteDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun softDeleteNote(id: String) {
        studyNoteDao.softDeleteById(id = id, deletedAt = System.currentTimeMillis())
    }
}
