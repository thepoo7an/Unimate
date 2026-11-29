package com.thepoo7an.unimate.domain.model

data class Semester(
    val id: String,
    val title: String,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class Course(
    val id: String,
    val semesterId: String,
    val code: String,
    val name: String,
    val units: Int,
    val type: CourseType,
    val instructor: String,
    val status: CourseStatus,
    val finalGrade: Double? = null,
    val countInGpa: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class ClassSession(
    val id: String,
    val courseId: String,
    val dayOfWeek: Int,
    val startTime: Int,
    val endTime: Int,
    val location: String,
    val weekType: WeekType,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class Assessment(
    val id: String,
    val courseId: String,
    val type: AssessmentType,
    val title: String,
    val date: Long,
    val startTime: Int,
    val location: String,
    val seatNumber: String,
    val score: Double? = null,
    val maxScore: Double,
    val weight: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class AttendanceRecord(
    val id: String,
    val courseId: String,
    val date: Long,
    val status: AttendanceStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class StudyTask(
    val id: String,
    val courseId: String? = null,
    val title: String,
    val notes: String,
    val deadline: Long? = null,
    val isDone: Boolean = false,
    val reminderMinutesBefore: Int? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class StudyNote(
    val id: String,
    val courseId: String? = null,
    val title: String,
    val content: String,
    val fileUri: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)
