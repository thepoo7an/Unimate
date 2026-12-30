package com.thepoo7an.unimate.presentation.util

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType

fun interface DateFormatter {
    fun formatDate(
        epochMillisUtc: Long,
        language: AppLanguage,
        calendarType: CalendarType
    ): String
}

/**
 * Formats UTC timestamps into Jalali (via Android ICU Persian calendar) or Gregorian strings
 * without any third-party date libraries.
 */
object JalaliDateFormatter : DateFormatter {

    private val persianCalendarLocale = ULocale("fa_IR@calendar=persian")
    private val gregorianCalendarLocale = ULocale("en_US@calendar=gregorian")

    private val persianMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val englishJalaliMonths = listOf(
        "Farvardin", "Ordibehesht", "Khordad",
        "Tir", "Mordad", "Shahrivar",
        "Mehr", "Aban", "Azar",
        "Dey", "Bahman", "Esfand"
    )

    private val persianWeekDays = mapOf(
        Calendar.SATURDAY to "شنبه",
        Calendar.SUNDAY to "یکشنبه",
        Calendar.MONDAY to "دوشنبه",
        Calendar.TUESDAY to "سه‌شنبه",
        Calendar.WEDNESDAY to "چهارشنبه",
        Calendar.THURSDAY to "پنجشنبه",
        Calendar.FRIDAY to "جمعه"
    )

    private val englishWeekDays = mapOf(
        Calendar.SATURDAY to "Saturday",
        Calendar.SUNDAY to "Sunday",
        Calendar.MONDAY to "Monday",
        Calendar.TUESDAY to "Tuesday",
        Calendar.WEDNESDAY to "Wednesday",
        Calendar.THURSDAY to "Thursday",
        Calendar.FRIDAY to "Friday"
    )

    private val gregorianMonthsFa = listOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    private val gregorianMonthsEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    override fun formatDate(
        epochMillisUtc: Long,
        language: AppLanguage,
        calendarType: CalendarType
    ): String = formatDate(
        epochMillisUtc = epochMillisUtc,
        language = language,
        calendarType = calendarType,
        timeZone = TimeZone.getDefault()
    )

    fun formatDate(
        epochMillisUtc: Long,
        language: AppLanguage,
        calendarType: CalendarType = CalendarType.JALALI,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val raw = when (calendarType) {
            CalendarType.JALALI -> {
                val cal = Calendar.getInstance(timeZone, persianCalendarLocale).apply {
                    timeInMillis = epochMillisUtc
                }
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val monthIndex = cal.get(Calendar.MONTH)
                val year = cal.get(Calendar.YEAR)

                if (language == AppLanguage.PERSIAN) {
                    val weekName = persianWeekDays[dayOfWeek].orEmpty()
                    val monthName = persianMonths.getOrElse(monthIndex) { "" }
                    "$weekName، $day $monthName $year"
                } else {
                    val weekName = englishWeekDays[dayOfWeek].orEmpty()
                    val monthName = englishJalaliMonths.getOrElse(monthIndex) { "" }
                    "$weekName, $day $monthName $year"
                }
            }

            CalendarType.GREGORIAN -> {
                val cal = Calendar.getInstance(timeZone, gregorianCalendarLocale).apply {
                    timeInMillis = epochMillisUtc
                }
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val monthIndex = cal.get(Calendar.MONTH)
                val year = cal.get(Calendar.YEAR)

                if (language == AppLanguage.PERSIAN) {
                    val weekName = persianWeekDays[dayOfWeek].orEmpty()
                    val monthName = gregorianMonthsFa.getOrElse(monthIndex) { "" }
                    "$weekName، $day $monthName $year"
                } else {
                    val weekName = englishWeekDays[dayOfWeek].orEmpty()
                    val monthName = gregorianMonthsEn.getOrElse(monthIndex) { "" }
                    "$weekName, $day $monthName $year"
                }
            }
        }
        return PersianDigits.format(raw, language)
    }

    fun formatMonthYear(
        epochMillisUtc: Long,
        language: AppLanguage,
        calendarType: CalendarType = CalendarType.JALALI,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val raw = when (calendarType) {
            CalendarType.JALALI -> {
                val cal = Calendar.getInstance(timeZone, persianCalendarLocale).apply {
                    timeInMillis = epochMillisUtc
                }
                val monthIndex = cal.get(Calendar.MONTH)
                val year = cal.get(Calendar.YEAR)
                val monthName = if (language == AppLanguage.PERSIAN) {
                    persianMonths.getOrElse(monthIndex) { "" }
                } else {
                    englishJalaliMonths.getOrElse(monthIndex) { "" }
                }
                "$monthName $year"
            }

            CalendarType.GREGORIAN -> {
                val cal = Calendar.getInstance(timeZone, gregorianCalendarLocale).apply {
                    timeInMillis = epochMillisUtc
                }
                val monthIndex = cal.get(Calendar.MONTH)
                val year = cal.get(Calendar.YEAR)
                val monthName = if (language == AppLanguage.PERSIAN) {
                    gregorianMonthsFa.getOrElse(monthIndex) { "" }
                } else {
                    gregorianMonthsEn.getOrElse(monthIndex) { "" }
                }
                "$monthName $year"
            }
        }
        return PersianDigits.format(raw, language)
    }

    fun formatTimeOfDay(
        minutesFromMidnight: Int,
        language: AppLanguage
    ): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val hour = clamped / 60
        val minute = clamped % 60
        val raw = "%02d:%02d".format(hour, minute)
        return PersianDigits.format(raw, language)
    }

    /**
     * Maps a UTC timestamp into Saturday-first academic weekday index (0 = Saturday .. 6 = Friday).
     */
    fun saturdayFirstDayIndex(
        epochMillisUtc: Long,
        zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ): Int {
        return when (java.time.Instant.ofEpochMilli(epochMillisUtc).atZone(zoneId).dayOfWeek) {
            java.time.DayOfWeek.SATURDAY -> 0
            java.time.DayOfWeek.SUNDAY -> 1
            java.time.DayOfWeek.MONDAY -> 2
            java.time.DayOfWeek.TUESDAY -> 3
            java.time.DayOfWeek.WEDNESDAY -> 4
            java.time.DayOfWeek.THURSDAY -> 5
            java.time.DayOfWeek.FRIDAY -> 6
        }
    }

    fun startOfDayMillis(
        epochMillisUtc: Long,
        zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ): Long {
        return java.time.Instant.ofEpochMilli(epochMillisUtc)
            .atZone(zoneId)
            .toLocalDate()
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun dayOfWeekName(index: Int, language: AppLanguage): String {
        val fa = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
        val en = listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
        return (if (language == AppLanguage.PERSIAN) fa else en).getOrElse(index) { "" }
    }

    fun dayOfWeekShort(index: Int, language: AppLanguage): String {
        val fa = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
        val en = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
        return (if (language == AppLanguage.PERSIAN) fa else en).getOrElse(index) { "" }
    }
}
