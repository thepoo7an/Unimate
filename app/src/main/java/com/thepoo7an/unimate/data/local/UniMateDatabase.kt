package com.thepoo7an.unimate.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.local.dao.StudyNoteDao
import com.thepoo7an.unimate.data.local.dao.TaskDao
import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity

/**
 * Explicit schema migration registry. Destructive fallback migrations are intentionally prohibited.
 */
object UniMateMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}

@Database(
    entities = [
        SemesterEntity::class,
        CourseEntity::class,
        ClassSessionEntity::class,
        AssessmentEntity::class,
        AttendanceEntity::class,
        TaskEntity::class,
        StudyNoteEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(UniMateTypeConverters::class)
abstract class UniMateDatabase : RoomDatabase() {
    abstract fun semesterDao(): SemesterDao
    abstract fun courseDao(): CourseDao
    abstract fun classSessionDao(): ClassSessionDao
    abstract fun assessmentDao(): AssessmentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun taskDao(): TaskDao
    abstract fun studyNoteDao(): StudyNoteDao

    companion object {
        const val DATABASE_NAME = "unimate.db"
    }
}
