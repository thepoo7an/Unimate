package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClassSessionRepositoryImpl @Inject constructor(
    private val classSessionDao: ClassSessionDao
) : ClassSessionRepository {

    override fun observeAllSessions(): Flow<List<ClassSession>> =
        classSessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSessionsByCourse(courseId: String): Flow<List<ClassSession>> =
        classSessionDao.observeByCourse(courseId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): ClassSession? =
        classSessionDao.getById(id)?.toDomain()

    override suspend fun upsertSession(
        id: String?,
        courseId: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ): ClassSession {
        require(dayOfWeek in 0..6) { "dayOfWeek must be in 0..6 (Saturday..Friday)" }
        require(startTime in 0 until 1440 && endTime in 1..1440 && endTime > startTime) {
            "Invalid session time range: $startTime..$endTime"
        }

        val now = System.currentTimeMillis()
        val existing = id?.let { classSessionDao.getById(it) }
        val entity = if (existing != null) {
            existing.copy(
                courseId = courseId,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                location = location.trim(),
                weekType = weekType,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            ClassSessionEntity(
                id = id ?: UUID.randomUUID().toString(),
                courseId = courseId,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                location = location.trim(),
                weekType = weekType,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        classSessionDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun softDeleteSession(id: String) {
        classSessionDao.softDeleteById(id = id, deletedAt = System.currentTimeMillis())
    }
}
