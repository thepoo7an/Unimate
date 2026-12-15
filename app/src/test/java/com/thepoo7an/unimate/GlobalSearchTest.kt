package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.search.GlobalSearch
import com.thepoo7an.unimate.domain.search.SearchKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchTest {

    // Same data as the web test 'searchEverything matches across kinds, skips deleted, normalizes Arabic yeh'.
    private val courses = listOf(
        Course(
            id = "c1", semesterId = "s1", code = "MATH101", name = "ریاضی عمومی", units = 3,
            type = CourseType.THEORY, instructor = "", status = CourseStatus.IN_PROGRESS,
            finalGrade = null, countInGpa = true, createdAt = 0L, updatedAt = 0L, deletedAt = null
        ),
        Course(
            id = "c2", semesterId = "s1", code = "PHY101", name = "فیزیک", units = 3,
            type = CourseType.THEORY, instructor = "", status = CourseStatus.IN_PROGRESS,
            finalGrade = null, countInGpa = true, createdAt = 0L, updatedAt = 0L, deletedAt = 1L
        )
    )
    private val tasks = listOf(
        StudyTask(id = "t1", courseId = "c1", title = "تمرین ریاضی", notes = "", createdAt = 0L, updatedAt = 0L)
    )
    private val assessments = listOf(
        Assessment(
            id = "e1", courseId = "c1", type = AssessmentType.MIDTERM, title = "میان‌ترم", date = 0L,
            startTime = 540, location = "", seatNumber = "", score = null, maxScore = 20.0, weight = 0.3,
            createdAt = 0L, updatedAt = 0L
        )
    )
    private val notes = listOf(
        StudyNote(id = "n1", courseId = "c1", title = "خلاصه", content = "مشتق و انتگرال", createdAt = 0L, updatedAt = 0L)
    )

    @Test
    fun `matches across kinds and normalizes Arabic yeh`() {
        // Arabic yeh (U+064A) in the query must match the Persian yeh in the data.
        val query = "ر\u064Aاضي"
        val r = GlobalSearch.search(courses, tasks, assessments, notes, query)
        assertEquals(1, r.courses.size)
        assertEquals(1, r.tasks.size)
        assertEquals("ریاضی عمومی", r.tasks[0].subtitle)
        assertEquals(SearchKind.TASK, r.tasks[0].kind)
    }

    @Test
    fun `skips deleted courses`() {
        assertEquals(0, GlobalSearch.search(courses, tasks, assessments, notes, "فیزیک").courses.size)
    }

    @Test
    fun `matches note content`() {
        assertEquals(1, GlobalSearch.search(courses, tasks, assessments, notes, "انتگرال").notes.size)
    }

    @Test
    fun `blank query returns no results`() {
        assertTrue(GlobalSearch.search(courses, tasks, assessments, notes, "   ").isEmpty)
    }

    @Test
    fun `normalize maps Arabic kaf and alef maksura and lowercases`() {
        assertEquals("\u06A9", GlobalSearch.normalize("\u0643"))
        assertEquals("\u06CC", GlobalSearch.normalize("\u0649"))
        assertEquals("math", GlobalSearch.normalize("  MATH "))
    }
}
