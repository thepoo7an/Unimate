package com.thepoo7an.unimate.data.ai

import java.util.Locale

/**
 * Turns raw OCR text of an Iranian university schedule (Golestan, Amoozeshyar, Sama, Sada,
 * exam cards) into an [ExtractedSchedulePayload] using deterministic rules. Pure Kotlin,
 * no Android APIs, so it is fully unit-testable.
 *
 * What it understands, per line:
 * - weekday names (شنبه .. جمعه, numeric 1شنبه..5شنبه, with or without spaces/ZWNJ) followed or
 *   preceded by a time range such as 08:00-10:00, 08.00-10.00, or 8 تا 10 → a weekly session
 *   (ف/فرد → ODD, ز/زوج → EVEN)
 * - Jalali dates (1405/10/25, 1405.10.25, or RTL-reversed 25/10/1405) → an exam
 * - course codes (4–12 digits, optional _01 / -01 group), "N واحد" (or decimal credits like 3.00
 *   on coded rows), instructor after دکتر/استاد/مهندس, location after کلاس/سالن/ساختمان/اتاق,
 *   seat after صندلی, semester title (پاییز ۱۴۰۵ ...)
 * Lines with only a course-like name start a new course that following lines attach to.
 */
object ScheduleTextParser {

    private data class CourseAcc(
        val name: String,
        var code: String = "",
        var units: Int? = null,
        var instructor: String = "",
        var practical: Boolean = false
    )

    private val DAY_REGEX = Regex("(?:(یک|دو|سه|چهار|پنج|[1-5])\\s*)?شن[بی]ه|جمعه")
    private val TIME_RANGE_FULL_REGEX = Regex(
        "(\\d{1,2})\\s*[:：.;؛]\\s*(\\d{2})\\s*(?:-|–|—|~|تا|الی|to)\\s*(\\d{1,2})\\s*[:：.;؛]\\s*(\\d{2})"
    )
    private val TIME_RANGE_HOUR_REGEX = Regex(
        "(?<![\\d/.,])(\\d{1,2})\\s*(?:-|–|—|~|تا|الی)\\s*(\\d{1,2})(?![\\d/.,:])"
    )
    private val SINGLE_TIME_REGEX = Regex("(?<!\\d)(\\d{1,2})\\s*[:：؛;]\\s*(\\d{2})(?!\\d)")
    private val DATE_YMD_REGEX = Regex("(1[34]\\d{2})\\s*[/.\\-]\\s*(\\d{1,2})\\s*[/.\\-]\\s*(\\d{1,2})")
    private val DATE_DMY_REGEX = Regex("(?<!\\d)(\\d{1,2})\\s*[/.\\-]\\s*(\\d{1,2})\\s*[/.\\-]\\s*(1[34]\\d{2})")
    private val CODE_REGEX = Regex("(?<![\\d/])(\\d{4,12}(?:\\s*[_\\-]\\s*\\d{1,2})?)(?![\\d/])")
    private val UNITS_REGEX = Regex("(\\d)(?:[./]0{1,2})?\\s*(?:واحد|واهد|واید|و\\s*احد)")
    private val DECIMAL_UNITS_REGEX = Regex("(?<!\\d)([1-6])\\.0{1,2}(?!\\d)")
    private val SEAT_REGEX = Regex("صندلی\\s*[:：]?\\s*(\\d{1,4})")
    private val LOCATION_REGEX = Regex(
        "(کلاس|سالن|ساختمان(?!\\s*داده)|اتاق|مکان|تالار)\\s*(?:(?:شماره|امتحان|امتحانات|آزمون|طبقه)\\s*)*[:：]?\\s*([\\p{L}\\-]*\\d+[\\p{L}\\d\\-]*)"
    )
    private val INSTRUCTOR_PREFIX_REGEX = Regex(
        "(دکتر|استاد|مهندس|خانم|آقای)\\s*[:：]?\\s*((?:[\\p{IsArabic}]+\\s*){1,2})"
    )
    private val SEMESTER_REGEX = Regex(
        "(پاییز|پائیز|بهار|تابستان|نیم\\s*سال\\s*(?:اول|دوم|تابستان)|نیمسال\\s*(?:اول|دوم))\\s*[:：]?\\s*(1[34]\\d{2}(?:\\s*-\\s*1[34]\\d{2})?)"
    )
    private val HEADER_PHRASE_REGEX = Regex("برنامه\\s+(?:هفتگی|کلاسی|درسی|امتحانات)|کارت\\s+ورود\\s+به\\s+جلسه")
    private val EXAM_LABEL_REGEX = Regex("(امتحان|آزمون|پایان\\s*ترم|میان\\s*ترم)")
    private val ODD_REGEX = Regex("(?<![\\p{L}])(فرد|ف)(?![\\p{L}])")
    private val EVEN_REGEX = Regex("(?<![\\p{L}])(زوج|ز)(?![\\p{L}])")
    private val LEVEL_NUMBER_REGEX = Regex("(?<![\\d/\\-_.])([1-4])(?![\\d/\\-_.])")

    private val WEEKDAY_TOKENS = setOf(
        "شنبه", "شنیه", "یکشنبه", "دوشنبه", "سهشنبه", "چهارشنبه", "پنجشنبه", "جمعه",
        "یک", "دو", "سه", "چهار", "پنج"
    )

    /**
     * Words that are table/label noise on university printouts, never part of a course title.
     * Deliberately excludes words that legitimately appear in Iranian course names such as
     * عمومی، پایه، اصلی، تخصصی، مدیریت، پروژه.
     */
    private val NOISE_WORDS = setOf(
        "درس", "دروس", "ت", "ع", "ن", "زمان", "کلاس", "امتحان", "امتحانات", "آزمون", "ساعت",
        "مکان", "تاریخ", "فرد", "زوج", "ف", "ز", "واحد", "واهد", "واید", "واحدها", "نام", "کد",
        "شماره", "گروه", "استاد", "دکتر", "مهندس", "صندلی", "سالن", "تالار", "اتاق", "روز",
        "روزها", "ساعتها", "هفته", "پایان", "ترم", "میان", "میانترم", "پایانترم", "نظری", "عملی",
        "تئوری", "جلسه", "هفتگی", "نوع", "وضعیت", "ثبت", "شده", "توضیحات", "ملاحظات",
        "خانم", "آقای", "ارائه", "دهنده", "مدرس", "از", "تا", "الی", "به", "در", "با", "ساعات",
        "پاییز", "پائیز", "بهار", "تابستان", "نیمسال", "سال", "اول", "دوم", "کارت", "ورود",
        "جلسات", "کوییز", "کوئیز", "تعداد", "جمع", "کل", "دانشجو", "دانشکده", "رشته", "مقطع",
        "عادی", "تایید", "تائید", "انتظار", "مختلط", "دختران", "پسران", "حضوری", "مجازی",
        "الکترونیکی", "نامشخص", "مهمان", "انتقالی", "اختیاری", "الزامی", "جبرانی", "تحویل",
        "سقف", "ظرفیت", "باقی", "مانده", "ثابت", "متغیر", "قابل", "انتخاب", "قطعی", "نهایی",
        "موقت", "تکرار", "معدل", "مشخصات", "لیست", "جدول", "ردیف", "عملیات", "جزییات", "جزئیات",
        "مشاهده", "آدرس", "تلفن"
    )

    /** Lines containing these are page headers (university, portal title), never a course. */
    private val HEADER_WORDS = setOf(
        "دانشگاه", "دانشکده", "گزارش", "سامانه", "آموزشیار", "گلستان", "مؤسسه", "موسسه"
    )

    fun normalize(raw: String): String {
        val digits = JalaliDateParser.normalizeDigits(raw)
        val sb = StringBuilder(digits.length)
        for (ch in digits) {
            val mapped: Char? = when (ch) {
                'ي', 'ى' -> 'ی'
                'ك' -> 'ک'
                'ة' -> 'ه'
                '\u200c', '\u200f', '\u200e', '\u00a0', '\t',
                '|', '¦', '│', '┃', '║', '┌', '┐', '└', '┘',
                '─', '━', '═', '┼', '┤', '├', '┬', '┴', '•', '▪', '■' -> ' '
                'ـ' -> null
                '٫' -> '.'
                '٬', '؛' -> ':'
                else -> ch
            }
            if (mapped != null) sb.append(mapped)
        }
        return sb.toString().replace(Regex(" {2,}"), " ").trim()
    }

    fun parse(rawText: String): ExtractedSchedulePayload {
        val lines = rawText.lines().map(::normalize).filter { it.isNotBlank() }

        val courses = LinkedHashMap<String, CourseAcc>()
        val keyByCode = mutableMapOf<String, String>()
        val sessions = mutableListOf<ExtractedSessionDto>()
        val exams = mutableListOf<ExtractedExamDto>()
        var semesterTitle: String? = null
        var current: CourseAcc? = null

        fun courseFor(name: String, code: String?): CourseAcc {
            // If this row carries a known course code (e.g. overlapping tile or 1-letter OCR diff),
            // reuse the existing course instead of splitting it into a duplicate.
            if (!code.isNullOrBlank()) {
                keyByCode[code]?.let { existingKey ->
                    courses[existingKey]?.let { return it }
                }
            }
            val key = nameKey(name)
            val existing = courses[key]
            if (existing != null) {
                if (!code.isNullOrBlank() && existing.code.isBlank()) {
                    existing.code = code
                    keyByCode[code] = key
                }
                return existing
            }
            val created = CourseAcc(name = name, code = code.orEmpty())
            courses[key] = created
            if (!code.isNullOrBlank()) keyByCode[code] = key
            return created
        }

        for (line in lines) {
            if (semesterTitle == null) {
                SEMESTER_REGEX.find(line)?.let { m ->
                    semesterTitle = "${m.groupValues[1].replace("پائیز", "پاییز")} ${m.groupValues[2]}".trim()
                }
            }

            val code = extractCourseCode(line)
            val units = extractUnits(line, hasCode = code != null)
            val instructor = extractInstructor(line)
            val lineLocation = LOCATION_REGEX.find(line)?.value?.trim().orEmpty()

            val examMatch = EXAM_LABEL_REGEX.find(line)
            val examIdx = examMatch?.range?.first ?: -1
            val sessionPart = if (examIdx > 0) line.substring(0, examIdx) else line
            val examPart = if (examIdx >= 0) line.substring(examIdx) else line

            val examDate = extractDate(examPart)
            // Keep class sessions even if an exam date appears on the same line without an "امتحان" label.
            val sanitizedSessionPart = if (examDate != null && examIdx < 0) {
                sessionPart.replace(DATE_YMD_REGEX, " ").replace(DATE_DMY_REGEX, " ")
            } else {
                sessionPart
            }
            val lineSessions = extractSessions(sanitizedSessionPart, lineLocation)
            val residualName = residualName(line, instructor)

            val target: CourseAcc? = when {
                residualName != null -> courseFor(residualName, code)
                !code.isNullOrBlank() -> keyByCode[code]?.let { courses[it] } ?: current
                else -> current
            }
            if (target != null) {
                current = target
                if (!code.isNullOrBlank() && target.code.isBlank()) {
                    target.code = code
                    keyByCode[code] = nameKey(target.name)
                }
                if (units != null && target.units == null) target.units = units
                if (instructor.isNotBlank() && target.instructor.isBlank()) target.instructor = instructor
                if (line.contains("عملی") || line.contains("آزمایشگاه") || line.contains("کارگاه")) {
                    target.practical = true
                }
                lineSessions.forEach { s ->
                    sessions += s.copy(courseName = target.name)
                }
                if (examDate != null) {
                    val time = firstTime(examPart)
                    val examLoc = LOCATION_REGEX.find(examPart)?.value?.trim().orEmpty()
                        .ifBlank { lineLocation }
                    exams += ExtractedExamDto(
                        courseName = target.name,
                        examType = examType(examPart, line),
                        dateJalali = examDate,
                        startHour = time?.first ?: 9,
                        startMinute = time?.second ?: 0,
                        location = examLoc,
                        seatNumber = SEAT_REGEX.find(line)?.groupValues?.get(1).orEmpty()
                    )
                }
            }
        }

        val dedupedSessions = sessions.distinctBy {
            listOf(nameKey(it.courseName), it.dayOfWeek, it.startHour, it.startMinute, it.weekType)
        }
        val dedupedExams = exams.distinctBy {
            listOf(nameKey(it.courseName), it.dateJalali, it.examType)
        }

        // Keep courses backed by a session/exam, code, units, or instructor; drop bare random text.
        val usedKeys = (
            dedupedSessions.map { nameKey(it.courseName) } +
                dedupedExams.map { nameKey(it.courseName) }
            ).toSet()
        val courseDtos = courses.values
            .filter {
                nameKey(it.name) in usedKeys ||
                    it.code.isNotBlank() ||
                    it.units != null ||
                    it.instructor.isNotBlank()
            }
            .map {
                ExtractedCourseDto(
                    name = it.name,
                    code = it.code,
                    units = it.units ?: 3,
                    instructor = it.instructor,
                    type = if (it.practical) "PRACTICAL" else "THEORY"
                )
            }

        return ExtractedSchedulePayload(
            semesterTitle = semesterTitle,
            courses = courseDtos,
            sessions = dedupedSessions,
            exams = dedupedExams
        )
    }

    private fun nameKey(name: String): String = name.replace(" ", "")

    private fun extractCourseCode(line: String): String? {
        val stripped = line
            .replace(DATE_YMD_REGEX, " ")
            .replace(DATE_DMY_REGEX, " ")
            .replace(TIME_RANGE_FULL_REGEX, " ")
            .replace(SINGLE_TIME_REGEX, " ")
        return CODE_REGEX.find(stripped)?.groupValues?.get(1)?.replace(" ", "")
    }

    private fun extractUnits(line: String, hasCode: Boolean): Int? {
        UNITS_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
            ?.takeIf { it in 1..6 }?.let { return it }
        if (hasCode) {
            val withoutDatesTimes = line
                .replace(DATE_YMD_REGEX, " ")
                .replace(DATE_DMY_REGEX, " ")
                .replace(TIME_RANGE_FULL_REGEX, " ")
                .replace(SINGLE_TIME_REGEX, " ")
                .replace(CODE_REGEX, " ")
            DECIMAL_UNITS_REGEX.find(withoutDatesTimes)?.groupValues?.get(1)?.toIntOrNull()
                ?.takeIf { it in 1..6 }?.let { return it }
        }
        return null
    }

    private fun extractInstructor(line: String): String {
        val match = INSTRUCTOR_PREFIX_REGEX.find(line) ?: return ""
        val rawWords = match.groupValues[2].trim().split(' ').filter { it.isNotBlank() }
        val kept = mutableListOf<String>()
        for (w in rawWords) {
            if (w in NOISE_WORDS || w in HEADER_WORDS || w in WEEKDAY_TOKENS) break
            kept += w
        }
        return kept.joinToString(" ")
    }

    internal fun extractSessions(line: String, fallbackLocation: String = ""): List<ExtractedSessionDto> {
        val days = DAY_REGEX.findAll(line).toList()
        if (days.isEmpty()) return emptyList()
        val result = mutableListOf<ExtractedSessionDto>()
        days.forEachIndexed { i, day ->
            val segEnd = days.getOrNull(i + 1)?.range?.first ?: line.length
            val after = line.substring(day.range.last + 1, segEnd)
            val prevEnd = days.getOrNull(i - 1)?.range?.last?.plus(1) ?: 0
            val before = line.substring(prevEnd, day.range.first)

            val parsed = findTimeRange(after)?.let { it to after }
                ?: findTimeRange(before, pickLast = true)?.let { it to before }
                ?: return@forEachIndexed

            val (timePair, segment) = parsed
            val (start, end, matchedText) = timePair
            if (start / 60 !in 6..22 || end / 60 !in 6..23 || end == start) return@forEachIndexed

            val cleanedSeg = segment.replace(matchedText, " ")
            val weekType = when {
                ODD_REGEX.containsMatchIn(cleanedSeg) -> "ODD"
                EVEN_REGEX.containsMatchIn(cleanedSeg) -> "EVEN"
                else -> "EVERY"
            }
            val segLocation = LOCATION_REGEX.find(after)?.value?.trim().orEmpty()
                .ifBlank { fallbackLocation }
            result += ExtractedSessionDto(
                courseName = "",
                dayOfWeek = dayIndex(day),
                startHour = start / 60,
                startMinute = start % 60,
                endHour = end / 60,
                endMinute = end % 60,
                location = segLocation,
                weekType = weekType
            )
        }
        return result
    }

    private data class TimeRangeMatch(val startMin: Int, val endMin: Int, val raw: String)

    private fun findTimeRange(segment: String, pickLast: Boolean = false): TimeRangeMatch? {
        val fullMatches = TIME_RANGE_FULL_REGEX.findAll(segment).toList()
        val full = if (pickLast) fullMatches.lastOrNull() else fullMatches.firstOrNull()
        if (full != null) {
            val h1 = full.groupValues[1].toInt()
            val m1 = full.groupValues[2].toInt()
            val h2 = full.groupValues[3].toInt()
            val m2 = full.groupValues[4].toInt()
            if (h1 in 0..23 && m1 in 0..59 && h2 in 0..23 && m2 in 0..59) {
                val a = h1 * 60 + m1
                val b = h2 * 60 + m2
                return TimeRangeMatch(minOf(a, b), maxOf(a, b), full.value)
            }
        }
        val hourMatches = TIME_RANGE_HOUR_REGEX.findAll(segment).toList()
        val hourOnly = if (pickLast) hourMatches.lastOrNull() else hourMatches.firstOrNull()
        if (hourOnly != null) {
            val h1 = hourOnly.groupValues[1].toInt()
            val h2 = hourOnly.groupValues[2].toInt()
            if (h1 in 7..22 && h2 in 7..23 && h1 != h2) {
                val a = h1 * 60
                val b = h2 * 60
                return TimeRangeMatch(minOf(a, b), maxOf(a, b), hourOnly.value)
            }
        }
        return null
    }

    private fun dayIndex(match: MatchResult): Int {
        if (match.value == "جمعه") return 6
        return when (match.groupValues[1]) {
            "یک", "1" -> 1
            "دو", "2" -> 2
            "سه", "3" -> 3
            "چهار", "4" -> 4
            "پنج", "5" -> 5
            else -> 0
        }
    }

    internal fun extractDate(line: String): String? {
        DATE_YMD_REGEX.find(line)?.let { m ->
            return formatDate(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }
        DATE_DMY_REGEX.find(line)?.let { m ->
            return formatDate(m.groupValues[3], m.groupValues[2], m.groupValues[1])
        }
        return null
    }

    private fun formatDate(y: String, m: String, d: String): String? {
        val month = m.toIntOrNull() ?: return null
        val day = d.toIntOrNull() ?: return null
        val maxDay = when (month) {
            in 1..6 -> 31
            in 7..12 -> 30
            else -> return null
        }
        if (day !in 1..maxDay) return null
        return String.format(Locale.ROOT, "%s/%02d/%02d", y, month, day)
    }

    private fun firstTime(line: String): Pair<Int, Int>? {
        val withoutDates = line.replace(DATE_YMD_REGEX, " ").replace(DATE_DMY_REGEX, " ")
        TIME_RANGE_FULL_REGEX.find(withoutDates)?.let { m ->
            val h1 = m.groupValues[1].toInt()
            val m1 = m.groupValues[2].toInt()
            val h2 = m.groupValues[3].toInt()
            val m2 = m.groupValues[4].toInt()
            if (h1 in 0..23 && m1 in 0..59 && h2 in 0..23 && m2 in 0..59) {
                val start = minOf(h1 * 60 + m1, h2 * 60 + m2)
                return start / 60 to start % 60
            }
        }
        SINGLE_TIME_REGEX.find(withoutDates)?.let { m ->
            val h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toInt()
            if (h in 0..23 && min in 0..59) return h to min
        }
        return null
    }

    private fun examType(examPart: String, fullLine: String): String = when {
        examPart.contains("میان") || fullLine.contains("میان") -> "MIDTERM"
        examPart.contains("کوییز") || examPart.contains("کوئیز") ||
            fullLine.contains("کوییز") || fullLine.contains("کوئیز") -> "QUIZ"
        examPart.contains("پایان") -> "FINAL"
        examPart.contains("پروژه") -> "PROJECT"
        else -> "FINAL"
    }

    /**
     * What is left of a line after removing recognised tokens. Preserves standalone course level
     * numbers (1..4) so courses like "ریاضی عمومی 1" and "ریاضی عمومی 2" stay distinct.
     */
    internal fun residualName(line: String, instructor: String): String? {
        var s = line
        if (instructor.isNotBlank()) {
            val escaped = instructor.split(' ')
                .filter { it.isNotBlank() }
                .joinToString("\\s+") { Regex.escape(it) }
            s = s.replace(Regex("(?<![\\p{L}])$escaped(?![\\p{L}])"), " ")
        }
        s = s.replace(SEMESTER_REGEX, " ")
            .replace(HEADER_PHRASE_REGEX, " ")
            .replace(TIME_RANGE_FULL_REGEX, " ")
            .replace(DATE_YMD_REGEX, " ")
            .replace(DATE_DMY_REGEX, " ")
            .replace(SINGLE_TIME_REGEX, " ")
            .replace(LOCATION_REGEX, " ")
            .replace(SEAT_REGEX, " ")
            .replace(UNITS_REGEX, " ")
            .replace(CODE_REGEX, " ")
            .replace(DECIMAL_UNITS_REGEX, " ")
            .replace(DAY_REGEX, " ")
            .replace(TIME_RANGE_HOUR_REGEX, " ")
            .replace(Regex("[^\\p{L}\\d\\s]"), " ")

        val rawTokens = s.split(' ').map { it.trim() }.filter { it.isNotEmpty() }
        val kept = mutableListOf<String>()
        var hasWord = false
        for (token in rawTokens) {
            if (token in HEADER_WORDS) return null
            if (token in NOISE_WORDS) continue
            if (LEVEL_NUMBER_REGEX.matches(token)) {
                // Only keep a level digit if a course word already appeared before it.
                if (hasWord) kept += token
                continue
            }
            if (token.any { it.isDigit() }) continue
            if (token.length >= 2 || token == "و") {
                kept += token
                if (token.length >= 2) hasWord = true
            }
        }
        // Drop dangling trailing conjunction "و".
        while (kept.isNotEmpty() && kept.last() == "و") kept.removeAt(kept.lastIndex)
        while (kept.isNotEmpty() && kept.first() == "و") kept.removeAt(0)

        if (!hasWord || kept.isEmpty() || kept.size > 12) return null
        val name = kept.joinToString(" ").trim()
        val letters = name.count { it.isLetter() }
        return name.takeIf { letters >= 3 }
    }
}
