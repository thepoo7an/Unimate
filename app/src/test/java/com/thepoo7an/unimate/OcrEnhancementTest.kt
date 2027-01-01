package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.ai.CourseCatalogMatcher
import com.thepoo7an.unimate.data.ai.ExtractedCourseDto
import com.thepoo7an.unimate.data.ai.ExtractedExamDto
import com.thepoo7an.unimate.data.ai.ExtractedSchedulePayload
import com.thepoo7an.unimate.data.ai.ExtractedSessionDto
import com.thepoo7an.unimate.data.ai.TableLineRemover
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.MajorCatalogCourse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrEnhancementTest {

    private val catalog = listOf(
        MajorCatalogCourse(
            code = "CS101",
            nameFa = "ریاضی عمومی 1",
            nameEn = "Calculus 1",
            units = 3,
            type = CourseType.THEORY
        ),
        MajorCatalogCourse(
            code = "CS102",
            nameFa = "ریاضی عمومی 2",
            nameEn = "Calculus 2",
            units = 3,
            type = CourseType.THEORY
        ),
        MajorCatalogCourse(
            code = "CS201",
            nameFa = "ساختمان داده‌ها",
            nameEn = "Data Structures",
            units = 3,
            type = CourseType.THEORY
        ),
        MajorCatalogCourse(
            code = "CS205",
            nameFa = "آزمایشگاه فیزیک",
            nameEn = "Physics Lab",
            units = 1,
            type = CourseType.PRACTICAL
        )
    )

    @Test
    fun fuzzyMatcherFixesPersianOcrTyposAndCascadesRenames() {
        val payload = ExtractedSchedulePayload(
            courses = listOf(
                ExtractedCourseDto(name = "ساختمان دادد", units = 2),
                ExtractedCourseDto(name = "آزمایشگاه فبزیک", units = 3)
            ),
            sessions = listOf(
                ExtractedSessionDto(courseName = "ساختمان دادد", dayOfWeek = 0, startHour = 10, endHour = 12)
            ),
            exams = listOf(
                ExtractedExamDto(courseName = "ساختمان دادد", dateJalali = "1405/10/20")
            )
        )

        val result = CourseCatalogMatcher.alignPayload(payload, catalog)
        assertEquals(2, result.matchedCourseCount)

        val ds = result.payload.courses[0]
        assertEquals("ساختمان داده‌ها", ds.name)
        assertEquals("CS201", ds.code)
        assertEquals(3, ds.units)

        val lab = result.payload.courses[1]
        assertEquals("آزمایشگاه فیزیک", lab.name)
        assertEquals(1, lab.units)
        assertEquals("PRACTICAL", lab.type)

        assertEquals("ساختمان داده‌ها", result.payload.sessions.single().courseName)
        assertEquals("ساختمان داده‌ها", result.payload.exams.single().courseName)
    }

    @Test
    fun fuzzyMatcherStrictlyPreservesCourseLevelNumbers() {
        // Only "ریاضی عمومی 2" is in catalog; "ریاضی عمومی 1" must NOT match it.
        val onlyLevel2 = catalog.filter { it.code == "CS102" }
        assertNull(CourseCatalogMatcher.findBestMatch("ریاضی عمومی 1", "", onlyLevel2))
        assertEquals("CS102", CourseCatalogMatcher.findBestMatch("ریاضی عمومی 2", "", onlyLevel2)?.code)
    }

    @Test
    fun tableLineRemoverClearsGridLinesWhilePreservingCrossingStrokes() {
        val w = 300
        val h = 200
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()
        val pixels = IntArray(w * h) { white }

        // Draw a long horizontal border across y = 100.
        for (x in 10 until 290) pixels[100 * w + x] = black
        // Draw a long vertical border at x = 150.
        for (y in 10 until 190) pixels[y * w + 150] = black
        // Draw a short vertical text stroke crossing y = 100 at x = 80.
        for (y in 90..110) pixels[y * w + 80] = black

        TableLineRemover.removeLines(pixels, w, h)

        // Horizontal border far from text is cleared to white.
        assertEquals(white, pixels[100 * w + 40])
        // Vertical border far from crossing is cleared to white.
        assertEquals(white, pixels[40 * w + 150])
        // Crossing vertical text stroke pixel at (80, 100) is preserved black.
        assertTrue((pixels[100 * w + 80] and 0xFF) < 128)
        assertTrue((pixels[95 * w + 80] and 0xFF) < 128)
    }
}
