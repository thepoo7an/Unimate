package com.thepoo7an.unimate.di

import com.thepoo7an.unimate.data.notification.AlarmTaskReminderScheduler
import com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler
import com.thepoo7an.unimate.data.repository.AssessmentRepositoryImpl
import com.thepoo7an.unimate.data.repository.AttendanceRepositoryImpl
import com.thepoo7an.unimate.data.repository.BackupRepositoryImpl
import com.thepoo7an.unimate.data.repository.ClassSessionRepositoryImpl
import com.thepoo7an.unimate.data.repository.CourseRepositoryImpl
import com.thepoo7an.unimate.data.repository.CrashReportRepositoryImpl
import com.thepoo7an.unimate.data.repository.SemesterRepositoryImpl
import com.thepoo7an.unimate.data.repository.SettingsRepositoryImpl
import com.thepoo7an.unimate.data.repository.StudyNoteRepositoryImpl
import com.thepoo7an.unimate.data.repository.TaskRepositoryImpl
import com.thepoo7an.unimate.domain.notification.ClassScheduleSync
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.AttendanceRepository
import com.thepoo7an.unimate.domain.repository.BackupRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.CrashReportRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.repository.StudyNoteRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSemesterRepository(impl: SemesterRepositoryImpl): SemesterRepository

    @Binds
    @Singleton
    abstract fun bindCourseRepository(impl: CourseRepositoryImpl): CourseRepository

    @Binds
    @Singleton
    abstract fun bindClassSessionRepository(impl: ClassSessionRepositoryImpl): ClassSessionRepository

    @Binds
    @Singleton
    abstract fun bindAssessmentRepository(impl: AssessmentRepositoryImpl): AssessmentRepository

    @Binds
    @Singleton
    abstract fun bindStudyNoteRepository(impl: StudyNoteRepositoryImpl): StudyNoteRepository

    @Binds
    @Singleton
    abstract fun bindAttendanceRepository(impl: AttendanceRepositoryImpl): AttendanceRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindTaskReminderScheduler(impl: AlarmTaskReminderScheduler): TaskReminderScheduler

    @Binds
    @Singleton
    abstract fun bindClassScheduleSync(impl: ClassScheduleAlarmScheduler): ClassScheduleSync

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindCrashReportRepository(impl: CrashReportRepositoryImpl): CrashReportRepository

    @Binds
    @Singleton
    abstract fun bindAppUpdateGateway(
        impl: com.thepoo7an.unimate.data.update.AppUpdateRepository
    ): com.thepoo7an.unimate.data.update.AppUpdateGateway

    @Binds
    @Singleton
    abstract fun bindStudentNewsGateway(
        impl: com.thepoo7an.unimate.data.news.StudentNewsRepository
    ): com.thepoo7an.unimate.data.news.StudentNewsGateway
}
