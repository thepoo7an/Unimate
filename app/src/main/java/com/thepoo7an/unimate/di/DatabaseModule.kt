package com.thepoo7an.unimate.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.local.UniMateMigrations
import com.thepoo7an.unimate.data.local.dao.AssessmentDao
import com.thepoo7an.unimate.data.local.dao.AttendanceDao
import com.thepoo7an.unimate.data.local.dao.ClassSessionDao
import com.thepoo7an.unimate.data.local.dao.CourseDao
import com.thepoo7an.unimate.data.local.dao.SemesterDao
import com.thepoo7an.unimate.data.local.dao.StudyNoteDao
import com.thepoo7an.unimate.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "unimate_settings"
)

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.userPreferencesDataStore

    @Provides
    @Singleton
    fun provideUniMateDatabase(
        @ApplicationContext context: Context
    ): UniMateDatabase {
        return Room.databaseBuilder(
            context,
            UniMateDatabase::class.java,
            UniMateDatabase.DATABASE_NAME
        )
            .addMigrations(*UniMateMigrations.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    fun provideSemesterDao(database: UniMateDatabase): SemesterDao = database.semesterDao()

    @Provides
    fun provideCourseDao(database: UniMateDatabase): CourseDao = database.courseDao()

    @Provides
    fun provideClassSessionDao(database: UniMateDatabase): ClassSessionDao = database.classSessionDao()

    @Provides
    fun provideAssessmentDao(database: UniMateDatabase): AssessmentDao = database.assessmentDao()

    @Provides
    fun provideAttendanceDao(database: UniMateDatabase): AttendanceDao = database.attendanceDao()

    @Provides
    fun provideTaskDao(database: UniMateDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideStudyNoteDao(database: UniMateDatabase): StudyNoteDao = database.studyNoteDao()
}
