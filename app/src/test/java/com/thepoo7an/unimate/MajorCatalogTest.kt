package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.MajorCatalogPayload
import com.thepoo7an.unimate.domain.planning.MajorGroup
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MajorCatalogTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadPayload(): MajorCatalogPayload {
        val candidates = listOf(
            File("src/main/assets/major_charts.json"),
            File("app/src/main/assets/major_charts.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("major_charts.json not found in ${candidates.map { it.absolutePath }}")
        return json.decodeFromString(file.readText())
    }

    @Test
    fun bundledMajorCatalog_parsesAndHasAllGroupsAndValidLinks() {
        val payload = loadPayload()
        assertEquals(11, payload.generalCourses.size)
        assertTrue("Expected at least 15 majors", payload.majors.size >= 15)

        val resolved = MajorCatalogHelper.resolveMajors(payload)
        val groups = resolved.map { it.group }.toSet()
        assertTrue(MajorGroup.ENGINEERING in groups)
        assertTrue(MajorGroup.HUMANITIES in groups)
        assertTrue(MajorGroup.BASIC_SCIENCES in groups)

        for (major in resolved) {
            val codes = major.courses.map { it.code }
            assertEquals("Duplicate course code in ${major.id}", codes.size, codes.toSet().size)
            val codeSet = codes.toSet()
            assertTrue("${major.id} targets must be positive", major.targets.totalUnits > 0)

            for (course in major.courses) {
                assertTrue("Empty Persian name for ${major.id}/${course.code}", course.nameFa.isNotBlank())
                assertTrue("Empty English name for ${major.id}/${course.code}", course.nameEn.isNotBlank())
                assertTrue("Invalid units for ${major.id}/${course.code}", course.units in 1..6)
                assertTrue("Invalid term for ${major.id}/${course.code}", course.recommendedTerm in 1..8)
                for (req in course.prerequisiteCodes) {
                    assertTrue(
                        "Broken prerequisite $req in ${major.id}/${course.code}",
                        req in codeSet
                    )
                }
            }

            // Prerequisite rule generation works in both Persian and English.
            assertEquals(
                major.buildPrerequisiteRules(AppLanguage.PERSIAN).size,
                major.buildPrerequisiteRules(AppLanguage.ENGLISH).size
            )
        }
    }

    @Test
    fun isAlreadyAdded_normalizesArabicAndEnglishMatches() {
        val payload = loadPayload()
        val ce = MajorCatalogHelper.resolveMajors(payload).first { it.id == "ce" }
        val calculus1 = ce.courseByCode("CE101")!!

        val existing = listOf(
            Course(
                id = "c1",
                semesterId = "s1",
                code = "101",
                name = "رياضي عمومي ١", // Arabic yeh + Persian digit 1
                units = 3,
                type = CourseType.THEORY,
                instructor = "",
                status = CourseStatus.PASSED,
                createdAt = 0L,
                updatedAt = 0L
            ),
            Course(
                id = "c2",
                semesterId = "s1",
                code = "102",
                name = "Data Structures",
                units = 3,
                type = CourseType.THEORY,
                instructor = "",
                status = CourseStatus.IN_PROGRESS,
                createdAt = 0L,
                updatedAt = 0L
            ),
            Course(
                id = "c3",
                semesterId = "s1",
                code = "103",
                name = "فیزیک ۱",
                units = 3,
                type = CourseType.THEORY,
                instructor = "",
                status = CourseStatus.DROPPED,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val names = MajorCatalogHelper.existingCourseNames(existing)
        assertTrue(MajorCatalogHelper.isAlreadyAdded(calculus1, names))
        assertTrue(MajorCatalogHelper.isAlreadyAdded(ce.courseByCode("CE302")!!, names))
        // Dropped courses should still be re-addable.
        assertFalse(MajorCatalogHelper.isAlreadyAdded(ce.courseByCode("CE102")!!, names))
    }

    @Test
    fun mergePrerequisites_deduplicatesByNormalizedPair() {
        val existing = listOf(
            PrerequisiteRule(id = "1", courseName = "ریاضی عمومی ۲", requiredCourseName = "ریاضی عمومی ۱")
        )
        val incoming = listOf(
            PrerequisiteRule(id = "2", courseName = "رياضي عمومي ۲", requiredCourseName = "رياضي عمومي ۱"),
            PrerequisiteRule(id = "3", courseName = "فیزیک ۲", requiredCourseName = "فیزیک ۱")
        )

        val merged = MajorCatalogHelper.mergePrerequisites(existing, incoming)
        assertEquals(2, merged.size)
        assertEquals("1", merged[0].id)
        assertEquals("3", merged[1].id)
    }

    @Test
    fun parseFlexibleGrade_acceptsPersianDigitsAndSeparators() {
        assertEquals(17.5, MajorCatalogHelper.parseFlexibleGrade("۱۷٫۵", 20.0)!!, 0.001)
        assertEquals(14.25, MajorCatalogHelper.parseFlexibleGrade("14/25", 20.0)!!, 0.001)
        assertEquals(18.0, MajorCatalogHelper.parseFlexibleGrade("۱۸", 20.0)!!, 0.001)
        assertEquals(null, MajorCatalogHelper.parseFlexibleGrade("21.5", 20.0))
        assertEquals(null, MajorCatalogHelper.parseFlexibleGrade("   ", 20.0))
    }

    @Test
    fun computeOverdueCourses_flagsUnpassedPriorTermCourses() {
        val payload = loadPayload()
        val ce = MajorCatalogHelper.resolveMajors(payload).first { it.id == "ce" }
        val term1Courses = ce.courses.filter { it.recommendedTerm == 1 }
        val clearedAllButFirst = term1Courses.drop(1).mapIndexed { idx, c ->
            Course(
                id = "t1_$idx",
                semesterId = "s1",
                code = c.code,
                name = c.nameFa,
                units = c.units,
                type = c.type,
                instructor = "",
                status = CourseStatus.PASSED,
                createdAt = 0L,
                updatedAt = 0L
            )
        }
        val overdue = MajorCatalogHelper.computeOverdueCourses(ce, currentTerm = 2, allCourses = clearedAllButFirst)
        assertEquals(1, overdue.size)
        assertEquals(term1Courses.first().code, overdue.first().code)
    }
}
