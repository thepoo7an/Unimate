package com.thepoo7an.unimate

import android.icu.util.TimeZone
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = UniMateApplication::class)
class JalaliDateFormatterTest {

    private val utcIcuZone: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun `nowruz 2026-03-21 converts to 1 Farvardin 1405 in Persian and English`() {
        val epochMillis = LocalDate.of(2026, 3, 21)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val jalaliFa = JalaliDateFormatter.formatDate(
            epochMillisUtc = epochMillis,
            language = AppLanguage.PERSIAN,
            calendarType = CalendarType.JALALI,
            timeZone = utcIcuZone
        )
        assertEquals("شنبه، ۱ فروردین ۱۴۰۵", jalaliFa)

        val jalaliEn = JalaliDateFormatter.formatDate(
            epochMillisUtc = epochMillis,
            language = AppLanguage.ENGLISH,
            calendarType = CalendarType.JALALI,
            timeZone = utcIcuZone
        )
        assertEquals("Saturday, 1 Farvardin 1405", jalaliEn)
    }

    @Test
    fun `esfand 30 leap day 2025-03-20 converts to 30 Esfand 1403`() {
        val epochMillis = LocalDate.of(2025, 3, 20)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val formatted = JalaliDateFormatter.formatDate(
            epochMillisUtc = epochMillis,
            language = AppLanguage.PERSIAN,
            calendarType = CalendarType.JALALI,
            timeZone = utcIcuZone
        )
        assertEquals("پنجشنبه، ۳۰ اسفند ۱۴۰۳", formatted)
    }

    @Test
    fun `gregorian toggle formats same timestamp in Gregorian calendar`() {
        val epochMillis = LocalDate.of(2026, 3, 21)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val gregorianEn = JalaliDateFormatter.formatDate(
            epochMillisUtc = epochMillis,
            language = AppLanguage.ENGLISH,
            calendarType = CalendarType.GREGORIAN,
            timeZone = utcIcuZone
        )
        assertEquals("Saturday, 21 March 2026", gregorianEn)

        val gregorianFa = JalaliDateFormatter.formatDate(
            epochMillisUtc = epochMillis,
            language = AppLanguage.PERSIAN,
            calendarType = CalendarType.GREGORIAN,
            timeZone = utcIcuZone
        )
        assertEquals("شنبه، ۲۱ مارس ۲۰۲۶", gregorianFa)
    }

    @Test
    fun `formatMonthYear and formatTimeOfDay respect active language digits`() {
        val epochMillis = LocalDate.of(2026, 9, 23)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        assertEquals(
            "مهر ۱۴۰۵",
            JalaliDateFormatter.formatMonthYear(
                epochMillisUtc = epochMillis,
                language = AppLanguage.PERSIAN,
                calendarType = CalendarType.JALALI,
                timeZone = utcIcuZone
            )
        )
        assertEquals(
            "Mehr 1405",
            JalaliDateFormatter.formatMonthYear(
                epochMillisUtc = epochMillis,
                language = AppLanguage.ENGLISH,
                calendarType = CalendarType.JALALI,
                timeZone = utcIcuZone
            )
        )

        assertEquals("۰۸:۳۰", JalaliDateFormatter.formatTimeOfDay(510, AppLanguage.PERSIAN))
        assertEquals("08:30", JalaliDateFormatter.formatTimeOfDay(510, AppLanguage.ENGLISH))
    }

    @Test
    fun `saturdayFirstDayIndex maps Saturday to 0 through Friday to 6`() {
        val utcZone = ZoneId.of("UTC")
        val saturdayMillis = LocalDate.of(2026, 3, 21).atStartOfDay(utcZone).toInstant().toEpochMilli()
        val sundayMillis = LocalDate.of(2026, 3, 22).atStartOfDay(utcZone).toInstant().toEpochMilli()
        val wednesdayMillis = LocalDate.of(2026, 3, 25).atStartOfDay(utcZone).toInstant().toEpochMilli()
        val fridayMillis = LocalDate.of(2026, 3, 27).atStartOfDay(utcZone).toInstant().toEpochMilli()

        assertEquals(0, JalaliDateFormatter.saturdayFirstDayIndex(saturdayMillis, utcZone))
        assertEquals(1, JalaliDateFormatter.saturdayFirstDayIndex(sundayMillis, utcZone))
        assertEquals(4, JalaliDateFormatter.saturdayFirstDayIndex(wednesdayMillis, utcZone))
        assertEquals(6, JalaliDateFormatter.saturdayFirstDayIndex(fridayMillis, utcZone))
    }
}
