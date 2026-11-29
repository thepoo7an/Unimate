package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.presentation.util.PersianDigits
import org.junit.Assert.assertEquals
import org.junit.Test

class PersianDigitsTest {

    @Test
    fun `persian language converts ascii digits to persian numerals`() {
        val formatted = PersianDigits.format("1405/08/30 - 18.75", AppLanguage.PERSIAN)
        assertEquals("۱۴۰۵/۰۸/۳۰ - ۱۸.۷۵", formatted)
    }

    @Test
    fun `english language preserves ascii digits`() {
        val formatted = PersianDigits.format("2026-11-21 18.75", AppLanguage.ENGLISH)
        assertEquals("2026-11-21 18.75", formatted)
    }

    @Test
    fun `default grading rules match iranian university standard`() {
        val rules = GradingRules()
        assertEquals(10.0, rules.passingGrade, 0.001)
        assertEquals(20.0, rules.maxGrade, 0.001)
        assertEquals(12.0, rules.probationThreshold, 0.001)
        assertEquals(16, rules.totalSessionsPerCourse)
        assertEquals(3, rules.maxAbsences)
        assertEquals(RepeatedCoursePolicy.LATEST, rules.repeatedCoursePolicy)
    }
}
