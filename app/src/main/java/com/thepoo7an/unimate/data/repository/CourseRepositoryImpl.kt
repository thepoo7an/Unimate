package com.thepoo7an.unimate.data.repository

import androidx.room.withTransaction
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.mapper.toDomain
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.repository.CourseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CourseRepositoryImpl @Inject constructor(
    private val database: UniMateDatabase,
    private val courseDao: CourseDao,
    private val classSessionDao: ClassSessionDao,
    private val assessmentDao: AssessmentDao,
    private val attendanceDao: AttendanceDao
) : CourseRepository {

    override fun observeAllCourses(): Flow<List<Course>> =
        courseDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCoursesBySemester(semesterId: String): Flow<List<Course>> =
        courseDao.observeBySemester(semesterId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Course? =
        courseDao.getById(id)?.toDomain()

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
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Course name must not be blank" }
        require(units > 0) { "Course units must be positive" }

        val now = System.currentTimeMillis()
        val existing = id?.let { courseDao.getById(it) }
        val normalizedGrade = if (status == CourseStatus.IN_PROGRESS || status == CourseStatus.DROPPED) {
            null
        } else {
            finalGrade
        }
        val entity = if (existing != null) {
            existing.copy(
                semesterId = semesterId,
                code = code.trim(),
                name = trimmedName,
                units = units,
                type = type,
                instructor = instructor.trim(),
                status = status,
                finalGrade = normalizedGrade,
                countInGpa = countInGpa,
                updatedAt = now,
                syncStatus = if (existing.syncStatus == SyncStatus.LOCAL_ONLY) {
                    SyncStatus.LOCAL_ONLY
                } else {
                    SyncStatus.PENDING
                }
            )
        } else {
            CourseEntity(
                id = id ?: UUID.randomUUID().toString(),
                semesterId = semesterId,
                code = code.trim(),
                name = trimmedName,
                units = units,
                type = type,
                instructor = instructor.trim(),
                status = status,
                finalGrade = normalizedGrade,
                countInGpa = countInGpa,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
        courseDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun softDeleteCourse(id: String) {
        database.withTransaction {
            val now = System.currentTimeMillis()
            attendanceDao.softDeleteByCourseId(id, now)
            assessmentDao.softDeleteByCourseId(id, now)
            classSessionDao.softDeleteByCourseId(id, now)
            courseDao.softDeleteById(id, now)
        }
    }
}
