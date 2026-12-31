package com.thepoo7an.unimate

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.thepoo7an.unimate.data.ai.JalaliDateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class JalaliDateParserTest {

    private val tehranZone = ZoneId.of("Asia/Tehran")

    @Test
    fun parsesAsciiAndPersianJalaliDatesIdentically() {
        val ascii = JalaliDateParser.parseToEpochMillis("1405/10/25", zoneId = tehranZone)
        val persian = JalaliDateParser.parseToEpochMillis("۱۴۰۵/۱۰/۲۵", zoneId = tehranZone)
        val dashed = JalaliDateParser.parseToEpochMillis("۱۴۰۵-۱۰-۲۵", zoneId = tehranZone)

        assertNotNull(ascii)
        assertEquals(ascii, persian)
        assertEquals(ascii, dashed)

        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"), ULocale("fa_IR@calendar=persian")).apply {
            timeInMillis = ascii!!
        }
        assertEquals(1405, cal.get(Calendar.YEAR))
        assertEquals(9, cal.get(Calendar.MONTH)) // 0-indexed Dey
        assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun parsesReversedDayMonthYearAndGregorianFallback() {
        val reversed = JalaliDateParser.parseJalali("25/10/1405", zoneId = tehranZone)
        val standard = JalaliDateParser.parseJalali("1405/10/25", zoneId = tehranZone)
        assertEquals(standard, reversed)

        val gregorian = JalaliDateParser.parseToEpochMillis("", "2027-01-15", zoneId = tehranZone)
        assertNotNull(gregorian)
    }

    @Test
    fun rejectsInvalidDates() {
        assertNull(JalaliDateParser.parseToEpochMillis("", "", zoneId = tehranZone))
        assertNull(JalaliDateParser.parseToEpochMillis("1405/13/01", zoneId = tehranZone))
        assertNull(JalaliDateParser.parseToEpochMillis("invalid", zoneId = tehranZone))
        assertNull(JalaliDateParser.parseToEpochMillis("1405/07/31", zoneId = tehranZone))
    }
}
