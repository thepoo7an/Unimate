package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AssessmentRepositoryImpl @Inject constructor(
    private val assessmentDao: AssessmentDao
) : AssessmentRepository {

    override fun observeAllAssessments(): Flow<List<Assessment>> =
        assessmentDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeAssessmentsByCourse(courseId: String): Flow<List<Assessment>> =
        assessmentDao.observeByCourse(courseId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Assessment? =
        assessmentDao.getById(id)?.toDomain()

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
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Assessment title must not be blank" }
        require(maxScore > 0.0) { "Assessment maxScore must be positive" }
        require(weight >= 0.0) { "Assessment weight must be non-negative" }

        val now = System.currentTimeMillis()
        val existing = id?.let { assessmentDao.getById(it) }
        val entity = if (existing != null) {
            existing.copy(
                courseId = courseId,
                type = type,
                title = trimmedTitle,
                date = date,
                startTime = startTime.coerceIn(0, 1439),
                location = location.trim(),
                seatNumber = seatNumber.trim(),
                score = score,
                maxScore = maxScore,
                weight = weight,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            AssessmentEntity(
                id = id ?: UUID.randomUUID().toString(),
                courseId = courseId,
                type = type,
                title = trimmedTitle,
                date = date,
                startTime = startTime.coerceIn(0, 1439),
                location = location.trim(),
                seatNumber = seatNumber.trim(),
                score = score,
                maxScore = maxScore,
                weight = weight,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        assessmentDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun softDeleteAssessment(id: String) {
        assessmentDao.softDeleteById(id = id, deletedAt = System.currentTimeMillis())
    }
}
