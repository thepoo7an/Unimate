package com.thepoo7an.unimate.data.repository

import androidx.room.withTransaction
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SemesterRepositoryImpl @Inject constructor(
    private val database: UniMateDatabase,
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val classSessionDao: ClassSessionDao,
    private val assessmentDao: AssessmentDao,
    private val attendanceDao: AttendanceDao
) : SemesterRepository {

    override fun observeSemesters(): Flow<List<Semester>> =
        semesterDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeActiveSemester(): Flow<Semester?> =
        semesterDao.observeActive().map { it?.toDomain() }

    override suspend fun getById(id: String): Semester? =
        semesterDao.getById(id)?.toDomain()

    override suspend fun createSemester(
        title: String,
        startDate: Long,
        endDate: Long,
        makeActive: Boolean
    ): Semester {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Semester title must not be blank" }
        val normalizedEndDate = maxOf(endDate, startDate)

        return database.withTransaction {
            val now = System.currentTimeMillis()
            val shouldActivate = makeActive || semesterDao.countActive() == 0
            val entity = SemesterEntity(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                startDate = startDate,
                endDate = normalizedEndDate,
                isActive = shouldActivate,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
            semesterDao.upsert(entity)
            if (shouldActivate) {
                semesterDao.setActiveSemester(
                    activeId = entity.id,
                    updatedAt = now,
                    syncStatus = SyncStatus.LOCAL_ONLY
                )
            }
            entity.toDomain()
        }
    }

    override suspend fun updateSemester(
        id: String,
        title: String,
        startDate: Long,
        endDate: Long,
        isActive: Boolean
    ) {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Semester title must not be blank" }
        val normalizedEndDate = maxOf(endDate, startDate)

        database.withTransaction {
            val existing = semesterDao.getById(id) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                title = trimmedTitle,
                startDate = startDate,
                endDate = normalizedEndDate,
                isActive = isActive,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
            semesterDao.upsert(updated)
            if (isActive) {
                semesterDao.setActiveSemester(
                    activeId = id,
                    updatedAt = now,
                    syncStatus = updated.syncStatus
                )
            }
        }
    }

    override suspend fun setActiveSemester(id: String) {
        database.withTransaction {
            val target = semesterDao.getById(id) ?: return@withTransaction
            val now = System.currentTimeMillis()
            semesterDao.setActiveSemester(
                activeId = target.id,
                updatedAt = now,
                syncStatus = if (target.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        }
    }

    override suspend fun softDeleteSemester(id: String) {
        database.withTransaction {
            val now = System.currentTimeMillis()
            attendanceDao.softDeleteBySemesterId(id, now)
            assessmentDao.softDeleteBySemesterId(id, now)
            classSessionDao.softDeleteBySemesterId(id, now)
            courseDao.softDeleteBySemesterId(id, now)
            semesterDao.softDeleteById(id, now)

            val remaining = semesterDao.observeAll().first()
            if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                semesterDao.setActiveSemester(
                    activeId = remaining.first().id,
                    updatedAt = now,
                    syncStatus = SyncStatus.LOCAL_ONLY
                )
            }
        }
    }
}
