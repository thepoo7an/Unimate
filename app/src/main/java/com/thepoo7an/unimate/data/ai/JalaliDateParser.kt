package com.thepoo7an.unimate.data.ai

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.time.LocalDate
import java.time.ZoneId

/**
 * Converts Jalali (e.g. "1405/10/25" or "۱۴۰۵-۱۰-۲۵") or Gregorian ("2027-01-15") date strings
 * extracted from Iranian university screenshots into start-of-day UTC epoch milliseconds.
 */
object JalaliDateParser {

    private val persianLocale = ULocale("fa_IR@calendar=persian")

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append((ch - '۰' + '0'.code).toChar())
                in '٠'..'٩' -> sb.append((ch - '٠' + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Returns start-of-day epoch millis in the given [zoneId], or null if unparseable.
     */
    fun parseToEpochMillis(
        dateJalali: String?,
        dateGregorian: String? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        parseJalali(dateJalali, zoneId)?.let { return it }
        parseGregorian(dateGregorian, zoneId)?.let { return it }
        return null
    }

    fun parseJalali(
        raw: String?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = normalizeDigits(raw.trim()).replace('-', '/').replace('.', '/')
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size != 3) return null

        val p0 = parts[0].toIntOrNull() ?: return null
        val p1 = parts[1].toIntOrNull() ?: return null
        val p2 = parts[2].toIntOrNull() ?: return null

        val (year, month, day) = when {
            p0 in 1300..1500 -> Triple(p0, p1, p2)
            p2 in 1300..1500 -> Triple(p2, p1, p0) // DD/MM/YYYY fallback
            else -> return null
        }

        if (month !in 1..12) return null
        val maxDay = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            else -> 30
        }
        if (day !in 1..maxDay) return null

        val icuTz = TimeZone.getTimeZone(zoneId.id)
        val cal = Calendar.getInstance(icuTz, persianLocale).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun parseGregorian(
        raw: String?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = normalizeDigits(raw.trim()).replace('/', '-').replace('.', '-')
        val parts = cleaned.split('-').filter { it.isNotBlank() }
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year !in 1990..2100) return null
        return runCatching {
            LocalDate.of(year, month, day)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }
}
