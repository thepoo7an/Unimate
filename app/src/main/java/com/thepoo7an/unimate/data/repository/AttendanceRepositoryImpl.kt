package com.thepoo7an.unimate.data.repository

import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.AttendanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepositoryImpl @Inject constructor(
    private val attendanceDao: AttendanceDao
) : AttendanceRepository {

    override fun observeAllRecords(): Flow<List<AttendanceRecord>> =
        attendanceDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRecordsByCourse(courseId: String): Flow<List<AttendanceRecord>> =
        attendanceDao.observeByCourse(courseId).map { list -> list.map { it.toDomain() } }

    override suspend fun recordAttendance(
        id: String?,
        courseId: String,
        date: Long,
        status: AttendanceStatus
    ): AttendanceRecord {
        val now = System.currentTimeMillis()
        val existing = id?.let { attendanceDao.getById(it) }
        val entity = if (existing != null) {
            existing.copy(
                courseId = courseId,
                date = date,
                status = status,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            AttendanceEntity(
                id = id ?: UUID.randomUUID().toString(),
                courseId = courseId,
                date = date,
                status = status,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        attendanceDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun softDeleteRecord(id: String) {
        attendanceDao.softDeleteById(id = id, deletedAt = System.currentTimeMillis())
    }
}
