package com.thepoo7an.unimate.domain.repository

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.WeekType
import kotlinx.coroutines.flow.Flow

interface SemesterRepository {
    fun observeSemesters(): Flow<List<Semester>>
    fun observeActiveSemester(): Flow<Semester?>
    suspend fun getById(id: String): Semester?
    suspend fun createSemester(
        title: String,
        startDate: Long,
        endDate: Long,
        makeActive: Boolean
    ): Semester

    suspend fun updateSemester(
        id: String,
        title: String,
        startDate: Long,
        endDate: Long,
        isActive: Boolean
    )

    suspend fun setActiveSemester(id: String)
    suspend fun softDeleteSemester(id: String)
}

interface CourseRepository {
    fun observeAllCourses(): Flow<List<Course>>
    fun observeCoursesBySemester(semesterId: String): Flow<List<Course>>
    suspend fun getById(id: String): Course?
    suspend fun upsertCourse(
        id: String? = null,
        semesterId: String,
        code: String,
        name: String,
        units: Int,
        type: CourseType,
        instructor: String,
        status: CourseStatus,
        finalGrade: Double?,
        countInGpa: Boolean
    ): Course

    suspend fun softDeleteCourse(id: String)
}

interface ClassSessionRepository {
    fun observeAllSessions(): Flow<List<ClassSession>>
    fun observeSessionsByCourse(courseId: String): Flow<List<ClassSession>>
    suspend fun getById(id: String): ClassSession?
    suspend fun upsertSession(
        id: String? = null,
        courseId: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ): ClassSession

    suspend fun softDeleteSession(id: String)
}

interface AssessmentRepository {
    fun observeAllAssessments(): Flow<List<Assessment>>
    fun observeAssessmentsByCourse(courseId: String): Flow<List<Assessment>>
    suspend fun getById(id: String): Assessment?
    suspend fun upsertAssessment(
        id: String? = null,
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
    ): Assessment

    suspend fun softDeleteAssessment(id: String)
}

interface StudyNoteRepository {
    fun observeAllNotes(): Flow<List<StudyNote>>
    suspend fun getById(id: String): StudyNote?
    suspend fun upsertNote(
        id: String? = null,
        courseId: String?,
        title: String,
        content: String,
        fileUri: String?
    ): StudyNote

    suspend fun softDeleteNote(id: String)
}

interface AttendanceRepository {
    fun observeAllRecords(): Flow<List<AttendanceRecord>>
    fun observeRecordsByCourse(courseId: String): Flow<List<AttendanceRecord>>
    suspend fun recordAttendance(
        id: String? = null,
        courseId: String,
        date: Long,
        status: AttendanceStatus
    ): AttendanceRecord

    suspend fun softDeleteRecord(id: String)
}

interface TaskRepository {
    fun observeAllTasks(): Flow<List<StudyTask>>
    suspend fun getById(id: String): StudyTask?
    suspend fun upsertTask(
        id: String? = null,
        courseId: String?,
        title: String,
        notes: String,
        deadline: Long?,
        isDone: Boolean,
        reminderMinutesBefore: Int?
    ): StudyTask

    suspend fun setTaskDone(id: String, isDone: Boolean): StudyTask?
    suspend fun softDeleteTask(id: String)
}
