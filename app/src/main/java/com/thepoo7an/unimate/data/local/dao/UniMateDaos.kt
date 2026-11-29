package com.thepoo7an.unimate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import com.thepoo7an.unimate.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface SemesterDao {
    @Query("SELECT * FROM semesters WHERE deletedAt IS NULL ORDER BY isActive DESC, startDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE deletedAt IS NULL AND isActive = 1 ORDER BY updatedAt DESC LIMIT 1")
    fun observeActive(): Flow<SemesterEntity?>

    @Query("SELECT * FROM semesters WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): SemesterEntity?

    @Query("SELECT COUNT(*) FROM semesters WHERE deletedAt IS NULL")
    suspend fun countActive(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SemesterEntity)

    @Query("UPDATE semesters SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE deletedAt IS NULL")
    suspend fun setActiveSemester(
        activeId: String,
        updatedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE semesters SET isActive = 0, deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM semesters ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<SemesterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SemesterEntity>)

    @Query("DELETE FROM semesters")
    suspend fun deleteAllPhysical()
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses WHERE deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE semesterId = :semesterId AND deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeBySemester(semesterId: String): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CourseEntity)

    @Query("UPDATE courses SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE courses SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE semesterId = :semesterId AND deletedAt IS NULL")
    suspend fun softDeleteBySemesterId(
        semesterId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM courses ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<CourseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CourseEntity>)

    @Query("DELETE FROM courses")
    suspend fun deleteAllPhysical()
}

@Dao
interface ClassSessionDao {
    @Query("SELECT * FROM class_sessions WHERE deletedAt IS NULL ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeAll(): Flow<List<ClassSessionEntity>>

    @Query("SELECT * FROM class_sessions WHERE courseId = :courseId AND deletedAt IS NULL ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeByCourse(courseId: String): Flow<List<ClassSessionEntity>>

    @Query("SELECT * FROM class_sessions WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): ClassSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ClassSessionEntity)

    @Query("UPDATE class_sessions SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE class_sessions SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId = :courseId AND deletedAt IS NULL")
    suspend fun softDeleteByCourseId(
        courseId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE class_sessions SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId IN (SELECT id FROM courses WHERE semesterId = :semesterId) AND deletedAt IS NULL")
    suspend fun softDeleteBySemesterId(
        semesterId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM class_sessions ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<ClassSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ClassSessionEntity>)

    @Query("DELETE FROM class_sessions")
    suspend fun deleteAllPhysical()
}

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM assessments WHERE deletedAt IS NULL ORDER BY date ASC, startTime ASC")
    fun observeAll(): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments WHERE courseId = :courseId AND deletedAt IS NULL ORDER BY date ASC, startTime ASC")
    fun observeByCourse(courseId: String): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): AssessmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AssessmentEntity)

    @Query("UPDATE assessments SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE assessments SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId = :courseId AND deletedAt IS NULL")
    suspend fun softDeleteByCourseId(
        courseId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE assessments SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId IN (SELECT id FROM courses WHERE semesterId = :semesterId) AND deletedAt IS NULL")
    suspend fun softDeleteBySemesterId(
        semesterId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM assessments ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<AssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AssessmentEntity>)

    @Query("DELETE FROM assessments")
    suspend fun deleteAllPhysical()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE courseId = :courseId AND deletedAt IS NULL ORDER BY date DESC")
    fun observeByCourse(courseId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AttendanceEntity)

    @Query("UPDATE attendance_records SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE attendance_records SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId = :courseId AND deletedAt IS NULL")
    suspend fun softDeleteByCourseId(
        courseId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("UPDATE attendance_records SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE courseId IN (SELECT id FROM courses WHERE semesterId = :semesterId) AND deletedAt IS NULL")
    suspend fun softDeleteBySemesterId(
        semesterId: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM attendance_records ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAllPhysical()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY isDone ASC, CASE WHEN deadline IS NULL THEN 1 ELSE 0 END, deadline ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL AND isDone = 0 AND deadline IS NOT NULL AND reminderMinutesBefore IS NOT NULL")
    suspend fun getPendingReminders(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TaskEntity)

    @Query("UPDATE tasks SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM tasks ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TaskEntity>)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllPhysical()
}

@Dao
interface StudyNoteDao {
    @Query("SELECT * FROM study_notes WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE id = :id AND deletedAt IS NULL LIMIT 1")
    suspend fun getById(id: String): StudyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudyNoteEntity)

    @Query("UPDATE study_notes SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(
        id: String,
        deletedAt: Long,
        syncStatus: SyncStatus = SyncStatus.PENDING
    )

    @Query("SELECT * FROM study_notes ORDER BY createdAt ASC")
    suspend fun getAllRaw(): List<StudyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<StudyNoteEntity>)

    @Query("DELETE FROM study_notes")
    suspend fun deleteAllPhysical()
}
