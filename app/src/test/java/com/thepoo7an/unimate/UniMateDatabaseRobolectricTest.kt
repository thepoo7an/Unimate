package com.thepoo7an.unimate

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thepoo7an.unimate.data.local.UniMateDatabase
import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import com.thepoo7an.unimate.data.repository.CourseRepositoryImpl
import com.thepoo7an.unimate.data.repository.SemesterRepositoryImpl
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.WeekType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = UniMateApplication::class)
class UniMateDatabaseRobolectricTest {

    private lateinit var database: UniMateDatabase
    private lateinit var semesterRepository: SemesterRepositoryImpl
    private lateinit var courseRepository: CourseRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, UniMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        semesterRepository = SemesterRepositoryImpl(
            database = database,
            semesterDao = database.semesterDao(),
            courseDao = database.courseDao(),
            classSessionDao = database.classSessionDao(),
            assessmentDao = database.assessmentDao(),
            attendanceDao = database.attendanceDao()
        )
        courseRepository = CourseRepositoryImpl(
            database = database,
            courseDao = database.courseDao(),
            classSessionDao = database.classSessionDao(),
            assessmentDao = database.assessmentDao(),
            attendanceDao = database.attendanceDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `semester switching and cascading soft delete filter deleted rows from all queries`() = runTest {
        val sem1 = semesterRepository.createSemester("پاییز ۱۴۰۵", 1000L, 2000L, makeActive = true)
        val sem2 = semesterRepository.createSemester("بهار ۱۴۰۶", 3000L, 4000L, makeActive = false)

        assertEquals(sem1.id, semesterRepository.observeActiveSemester().first()?.id)

        semesterRepository.setActiveSemester(sem2.id)
        assertEquals(sem2.id, semesterRepository.observeActiveSemester().first()?.id)

        val course = courseRepository.upsertCourse(
            id = null,
            semesterId = sem1.id,
            code = "CE-202",
            name = "ساختمان داده‌ها",
            units = 3,
            type = CourseType.THEORY,
            instructor = "دکتر حسینی",
            status = CourseStatus.PASSED,
            finalGrade = 18.25,
            countInGpa = true
        )

        val now = System.currentTimeMillis()
        database.classSessionDao().upsert(
            ClassSessionEntity(
                id = "sess-1",
                courseId = course.id,
                dayOfWeek = 0,
                startTime = 480,
                endTime = 570,
                location = "کلاس ۱۰۲",
                weekType = WeekType.ODD,
                createdAt = now,
                updatedAt = now
            )
        )
        database.assessmentDao().upsert(
            AssessmentEntity(
                id = "exam-1",
                courseId = course.id,
                type = AssessmentType.FINAL,
                title = "پایان‌ترم",
                date = 1500L,
                startTime = 540,
                location = "تالار اصلی",
                seatNumber = "۱۲",
                score = null,
                maxScore = 20.0,
                weight = 0.5,
                createdAt = now,
                updatedAt = now
            )
        )
        database.attendanceDao().upsert(
            AttendanceEntity(
                id = "att-1",
                courseId = course.id,
                date = 1100L,
                status = AttendanceStatus.ABSENT,
                createdAt = now,
                updatedAt = now
            )
        )

        semesterRepository.softDeleteSemester(sem1.id)

        val visibleSemesters = semesterRepository.observeSemesters().first()
        assertEquals(1, visibleSemesters.size)
        assertEquals(sem2.id, visibleSemesters.first().id)

        assertNull(courseRepository.getById(course.id))
        assertTrue(courseRepository.observeAllCourses().first().isEmpty())
        assertTrue(database.classSessionDao().observeAll().first().isEmpty())
        assertTrue(database.assessmentDao().observeAll().first().isEmpty())
        assertTrue(database.attendanceDao().observeAll().first().isEmpty())
    }

    @Test
    fun `tasks and study notes filter soft deleted rows`() = runTest {
        val now = System.currentTimeMillis()
        database.taskDao().upsert(
            TaskEntity(
                id = "task-1",
                courseId = null,
                title = "تمرین ۱",
                notes = "تحویل PDF",
                deadline = now + 10_000L,
                isDone = false,
                reminderMinutesBefore = 30,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )
        database.studyNoteDao().upsert(
            StudyNoteEntity(
                id = "note-1",
                courseId = null,
                title = "خلاصه فصل اول",
                content = "نکات مهم",
                fileUri = null,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )

        assertEquals(1, database.taskDao().observeAll().first().size)
        assertEquals(1, database.studyNoteDao().observeAll().first().size)

        database.taskDao().softDeleteById("task-1", now + 500L)
        database.studyNoteDao().softDeleteById("note-1", now + 500L)

        assertTrue(database.taskDao().observeAll().first().isEmpty())
        assertTrue(database.studyNoteDao().observeAll().first().isEmpty())
    }
}
