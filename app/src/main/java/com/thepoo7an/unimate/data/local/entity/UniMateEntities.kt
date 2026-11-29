package com.thepoo7an.unimate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.WeekType

@Entity(
    tableName = "semesters",
    indices = [Index(value = ["deletedAt"]), Index(value = ["isActive"])]
)
data class SemesterEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["semesterId"]),
        Index(value = ["deletedAt"])
    ]
)
data class CourseEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "class_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["dayOfWeek"]),
        Index(value = ["deletedAt"])
    ]
)
data class ClassSessionEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "assessments",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["date"]),
        Index(value = ["deletedAt"])
    ]
)
data class AssessmentEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["date"]),
        Index(value = ["deletedAt"])
    ]
)
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val date: Long,
    val status: AttendanceStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["deadline"]),
        Index(value = ["deletedAt"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "study_notes",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["deletedAt"])
    ]
)
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val courseId: String? = null,
    val title: String,
    val content: String,
    val fileUri: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)
