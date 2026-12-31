package com.thepoo7an.unimate.data.ai

/**
 * Turns raw OCR text of an Iranian university schedule (Golestan, Amoozeshyar, Sama, exam cards)
 * into an [ExtractedSchedulePayload] using deterministic rules. Pure Kotlin, no Android APIs,
 * so it is fully unit-testable.
 *
 * What it understands, per line:
 * - weekday names (شنبه .. جمعه, with or without spaces/ZWNJ) followed or preceded by a time range
 *   such as 08:00-10:00 → a weekly session; ف/فرد → ODD, ز/زوج → EVEN
 * - Jalali dates (1405/10/25, 1405.10.25, or RTL-reversed 25/10/1405) → an exam
 * - course codes (6–10 digits, optional _01 group), "N واحد", instructor after دکتر/استاد/مهندس,
 *   location after کلاس/سالن/ساختمان/اتاق, seat after صندلی, semester title (پاییز ۱۴۰۵ ...)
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

    private val DAY_REGEX = Regex("(?:(یک|دو|سه|چهار|پنج)\\s*)?شنبه|جمعه")
    private val TIME_RANGE_REGEX = Regex(
        "(\\d{1,2})\\s*[:：]\\s*(\\d{2})\\s*(?:-|–|—|~|تا|الی)\\s*(\\d{1,2})\\s*[:：]\\s*(\\d{2})"
    )
    private val SINGLE_TIME_REGEX = Regex("(\\d{1,2})\\s*[:：]\\s*(\\d{2})")
    private val DATE_YMD_REGEX = Regex("(1[34]\\d{2})\\s*[/.\\-]\\s*(\\d{1,2})\\s*[/.\\-]\\s*(\\d{1,2})")
    private val DATE_DMY_REGEX = Regex("(?<!\\d)(\\d{1,2})\\s*[/.\\-]\\s*(\\d{1,2})\\s*[/.\\-]\\s*(1[34]\\d{2})")
    private val CODE_REGEX = Regex("(?<!\\d)(\\d{6,10}(?:\\s*[_\\-]\\s*\\d{1,2})?)(?!\\d)")
    private val UNITS_REGEX = Regex("(\\d)\\s*واحد")
    private val SEAT_REGEX = Regex("صندلی\\s*[:：]?\\s*(\\d{1,4})")
    private val LOCATION_REGEX = Regex("(کلاس|سالن|ساختمان(?!\\s*داده)|اتاق|مکان)\\s*[:：]?\\s*([\\p{L}\\-]*\\d+[\\p{L}\\d\\-]*)")
    private val INSTRUCTOR_REGEX = Regex("(دکتر|استاد|مهندس|خانم|آقای)\\s*[:：]?\\s*((?:[\\p{IsArabic}]+\\s*){1,2})")
    private val SEMESTER_REGEX = Regex(
        "(پاییز|پائیز|بهار|تابستان|نیم\\s*سال\\s*(?:اول|دوم|تابستان)|نیمسال\\s*(?:اول|دوم))\\s*[:：]?\\s*(1[34]\\d{2}(?:\\s*-\\s*1[34]\\d{2})?)"
    )
    private val ODD_REGEX = Regex("(?<![\\p{L}])(فرد|ف)(?![\\p{L}])")
    private val EVEN_REGEX = Regex("(?<![\\p{L}])(زوج|ز)(?![\\p{L}])")

    /** Words that are labels on schedule printouts, never part of a course name. */
    private val NOISE_WORDS = setOf(
        "درس", "دروس", "ت", "ع", "ن", "زمان", "کلاس", "امتحان", "امتحانات", "ساعت", "مکان", "تاریخ",
        "فرد", "زوج", "ف", "ز", "واحد", "واحدها", "نام", "کد", "شماره", "گروه", "استاد", "دکتر", "مهندس",
        "صندلی", "سالن", "اتاق", "روز", "هفته", "پایان", "ترم", "میان", "میانترم", "پایانترم",
        "نظری", "عملی", "تئوری", "جلسه", "برنامه", "هفتگی", "نوع", "وضعیت", "ثبت", "شده", "توضیحات",
        "خانم", "آقای", "ارائه", "دهنده", "مدرس", "از", "تا", "الی", "و", "به", "در", "با", "ساعات",
        "پاییز", "پائیز", "بهار", "تابستان", "نیمسال", "سال", "اول", "دوم", "کارت", "ورود", "جلسات",
        "کوییز", "کوئیز", "پروژه", "تعداد", "جمع", "کل", "دانشجو", "دانشکده", "رشته", "مقطع"
    )

    /** Lines containing these are page headers (university, report title), never a course. */
    private val HEADER_WORDS = setOf("دانشگاه", "دانشکده", "گزارش", "سامانه", "آموزشیار", "گلستان", "مؤسسه", "موسسه")

    fun normalize(raw: String): String {
        val digits = JalaliDateParser.normalizeDigits(raw)
        val sb = StringBuilder(digits.length)
        for (ch in digits) {
            sb.append(
                when (ch) {
                    'ي', 'ى' -> 'ی'
                    'ك' -> 'ک'
                    '\u200c', '\u200f', '\u200e', '\u00a0', '\t' -> ' '
                    'ـ' -> null
                    '٫', '٬' -> ':'
                    else -> ch
                } ?: continue
            )
        }
        return sb.toString().replace(Regex(" {2,}"), " ").trim()
    }

    fun parse(rawText: String): ExtractedSchedulePayload {
        val lines = rawText.lines().map(::normalize).filter { it.isNotBlank() }

        val courses = LinkedHashMap<String, CourseAcc>()
        val sessions = mutableListOf<ExtractedSessionDto>()
        val exams = mutableListOf<ExtractedExamDto>()
        var semesterTitle: String? = null
        var current: CourseAcc? = null

        fun courseFor(name: String): CourseAcc {
            val key = nameKey(name)
            return courses.getOrPut(key) { CourseAcc(name = name) }
        }

        for (line in lines) {
            if (semesterTitle == null) {
                SEMESTER_REGEX.find(line)?.let { m ->
                    semesterTitle = "${m.groupValues[1].replace("پائیز", "پاییز")} ${m.groupValues[2]}".trim()
                }
            }

            val code = CODE_REGEX.find(line)?.groupValues?.get(1)?.replace(" ", "")
            val units = UNITS_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..6 }
            val instructor = INSTRUCTOR_REGEX.find(line)?.groupValues?.get(2)?.trim().orEmpty()
            val location = LOCATION_REGEX.find(line)?.value?.trim().orEmpty()
            // Golestan rows often hold class times and the exam in one line: "درس(ت): شنبه 10:00-12:00 ...
            // امتحان(1405.10.20) ساعت : 13:30-15:30". Split at the exam label so each half is read once.
            val examIdx = line.indexOf("امتحان")
            val sessionPart = if (examIdx > 0) line.substring(0, examIdx) else line
            val examPart = if (examIdx >= 0) line.substring(examIdx) else line
            val examDate = extractDate(examPart)
            val lineSessions = if (examDate != null && examIdx < 0) emptyList() else extractSessions(sessionPart)
            val residualName = residualName(line, instructor)

            val target: CourseAcc? = when {
                residualName != null -> courseFor(residualName)
                else -> current
            }
            if (target != null) {
                current = target
                if (code != null && target.code.isBlank()) target.code = code
                if (units != null && target.units == null) target.units = units
                if (instructor.isNotBlank() && target.instructor.isBlank()) target.instructor = instructor
                if (line.contains("عملی") || line.contains("آزمایشگاه") || line.contains("کارگاه")) {
                    target.practical = true
                }
            }

            if (target != null) {
                lineSessions.forEach { s ->
                    sessions += s.copy(courseName = target.name, location = location)
                }
            }
            if (examDate != null && target != null) {
                val time = firstTime(examPart)
                exams += ExtractedExamDto(
                    courseName = target.name,
                    examType = examType(line),
                    dateJalali = examDate,
                    startHour = time?.first ?: 9,
                    startMinute = time?.second ?: 0,
                    location = location.takeUnless { it.startsWith("کلاس") }.orEmpty(),
                    seatNumber = SEAT_REGEX.find(line)?.groupValues?.get(1).orEmpty()
                )
            }
        }

        val dedupedSessions = sessions.distinctBy {
            listOf(nameKey(it.courseName), it.dayOfWeek, it.startHour, it.startMinute, it.weekType)
        }
        val dedupedExams = exams.distinctBy { listOf(nameKey(it.courseName), it.dateJalali, it.examType) }

        // Keep only courses that are backed by a session/exam, or that came with a code or units:
        // a bare line of Persian words (headers, university names) is not a course.
        val usedKeys = (dedupedSessions.map { nameKey(it.courseName) } + dedupedExams.map { nameKey(it.courseName) }).toSet()
        val courseDtos = courses.values
            .filter { nameKey(it.name) in usedKeys || it.code.isNotBlank() || it.units != null }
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

    private fun nameKey(name: String) = name.replace(" ", "")

    internal fun extractSessions(line: String): List<ExtractedSessionDto> {
        val days = DAY_REGEX.findAll(line).toList()
        if (days.isEmpty()) return emptyList()
        val result = mutableListOf<ExtractedSessionDto>()
        days.forEachIndexed { i, day ->
            val segEnd = days.getOrNull(i + 1)?.range?.first ?: line.length
            val after = line.substring(day.range.last + 1, segEnd)
            val prevEnd = days.getOrNull(i - 1)?.range?.last?.plus(1) ?: 0
            val before = line.substring(prevEnd, day.range.first)
            val (range, segment) = TIME_RANGE_REGEX.find(after)?.let { it to after }
                ?: (TIME_RANGE_REGEX.findAll(before).lastOrNull()?.let { it to before } ?: return@forEachIndexed)
            val a = range.groupValues[1].toInt() * 60 + range.groupValues[2].toInt()
            val b = range.groupValues[3].toInt() * 60 + range.groupValues[4].toInt()
            val start = minOf(a, b)
            val end = maxOf(a, b)
            if (start / 60 !in 6..22 || end / 60 !in 6..23 || end == start) return@forEachIndexed
            val weekType = when {
                ODD_REGEX.containsMatchIn(segment.replace(range.value, " ")) -> "ODD"
                EVEN_REGEX.containsMatchIn(segment.replace(range.value, " ")) -> "EVEN"
                else -> "EVERY"
            }
            result += ExtractedSessionDto(
                courseName = "",
                dayOfWeek = dayIndex(day),
                startHour = start / 60,
                startMinute = start % 60,
                endHour = end / 60,
                endMinute = end % 60,
                weekType = weekType
            )
        }
        return result
    }

    private fun dayIndex(match: MatchResult): Int {
        if (match.value == "جمعه") return 6
        return when (match.groupValues[1]) {
            "یک" -> 1
            "دو" -> 2
            "سه" -> 3
            "چهار" -> 4
            "پنج" -> 5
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
        if (month !in 1..12 || day !in 1..31) return null
        return "%s/%02d/%02d".format(y, month, day)
    }

    private fun firstTime(line: String): Pair<Int, Int>? {
        val withoutDates = line.replace(DATE_YMD_REGEX, " ").replace(DATE_DMY_REGEX, " ")
        TIME_RANGE_REGEX.find(withoutDates)?.let { m ->
            val a = m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
            val b = m.groupValues[3].toInt() * 60 + m.groupValues[4].toInt()
            val start = minOf(a, b)
            return start / 60 to start % 60
        }
        SINGLE_TIME_REGEX.find(withoutDates)?.let { m ->
            val h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toInt()
            if (h in 0..23 && min in 0..59) return h to min
        }
        return null
    }

    private fun examType(line: String): String = when {
        line.contains("میان") -> "MIDTERM"
        line.contains("کوییز") || line.contains("کوئیز") -> "QUIZ"
        line.contains("پروژه") -> "PROJECT"
        else -> "FINAL"
    }

    /**
     * What is left of a line after removing every recognised token. Returns a course-like name
     * (at least two Persian letters, at most eight words) or null.
     */
    internal fun residualName(line: String, instructor: String): String? {
        var s = line
        if (instructor.isNotBlank()) s = s.replace(instructor, " ")
        s = s.replace(SEMESTER_REGEX, " ")
            .replace(TIME_RANGE_REGEX, " ")
            .replace(DATE_YMD_REGEX, " ")
            .replace(DATE_DMY_REGEX, " ")
            .replace(SINGLE_TIME_REGEX, " ")
            .replace(LOCATION_REGEX, " ")
            .replace(DAY_REGEX, " ")
            .replace(CODE_REGEX, " ")
            .replace(Regex("\\d+"), " ")
            .replace(Regex("[^\\p{L}\\s]"), " ")
        val words = s.split(' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it !in NOISE_WORDS && it.any { c -> c in '\u0600'..'\u06FF' || c.isLetter() } }
            .filter { it.length >= 2 || it == "و" }
        if (words.isEmpty() || words.size > 8) return null
        if (words.any { it in HEADER_WORDS }) return null
        val name = words.joinToString(" ").trim()
        val letters = name.count { it.isLetter() }
        return name.takeIf { letters >= 3 }
    }
}
