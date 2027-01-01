package com.thepoo7an.unimate.data.ai

import com.thepoo7an.unimate.domain.planning.MajorCatalogCourse
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CatalogAlignmentResult(
    val payload: ExtractedSchedulePayload,
    val matchedCourseCount: Int,
    val matchedCourseIndices: Set<Int> = emptySet()
)

/**
 * Aligns OCR-extracted course names with the user's selected major curriculum chart offline.
 * Corrects minor Persian Tesseract typos (e.g. "ساختمان دادد" -> "ساختمان داده‌ها"), restores
 * canonical unit counts and course types, and cascades renames to linked sessions/exams.
 *
 * Strictly preserves trailing course level numbers (1..4) so "ریاضی عمومی 1" never matches
 * "ریاضی عمومی 2".
 */
object CourseCatalogMatcher {

    private const val MIN_SIMILARITY = 0.78
    private const val MIN_CLEAR_MARGIN = 0.06
    private val LEVEL_REGEX = Regex("(?<!\\d)([1-4])(?!\\d)")

    fun alignPayload(
        payload: ExtractedSchedulePayload,
        catalogCourses: List<MajorCatalogCourse>
    ): CatalogAlignmentResult {
        if (catalogCourses.isEmpty() || payload.courses.isEmpty()) {
            return CatalogAlignmentResult(payload = payload, matchedCourseCount = 0)
        }

        val renameMap = mutableMapOf<String, String>()
        val matchedIndices = mutableSetOf<Int>()

        val alignedCourses = payload.courses.mapIndexed { index, dto ->
            val matched = findBestMatch(dto.name, dto.code, catalogCourses)
            if (matched != null) {
                matchedIndices += index
                val isMostlyLatin = dto.name.count { it in 'A'..'Z' || it in 'a'..'z' } >
                    dto.name.count { it in '\u0600'..'\u06FF' }
                val canonicalName = if (isMostlyLatin) matched.nameEn else matched.nameFa
                renameMap[compactKey(dto.name)] = canonicalName
                dto.copy(
                    name = canonicalName,
                    code = dto.code.ifBlank { matched.code },
                    units = matched.units,
                    type = matched.type.name
                )
            } else {
                dto
            }
        }

        // Also map session/exam course names that may appear even without a course card.
        val alignedSessions = payload.sessions.map { s ->
            val renamed = renameMap[compactKey(s.courseName)] ?: s.courseName
            if (renamed != s.courseName) s.copy(courseName = renamed) else s
        }
        val alignedExams = payload.exams.map { e ->
            val renamed = renameMap[compactKey(e.courseName)] ?: e.courseName
            if (renamed != e.courseName) e.copy(courseName = renamed) else e
        }

        return CatalogAlignmentResult(
            payload = payload.copy(
                courses = alignedCourses,
                sessions = alignedSessions,
                exams = alignedExams
            ),
            matchedCourseCount = matchedIndices.size,
            matchedCourseIndices = matchedIndices
        )
    }

    fun findBestMatch(
        rawName: String,
        rawCode: String,
        catalogCourses: List<MajorCatalogCourse>
    ): MajorCatalogCourse? {
        if (catalogCourses.isEmpty()) return null

        val cleanCode = rawCode.trim()
        if (cleanCode.isNotBlank()) {
            catalogCourses.firstOrNull { it.code.equals(cleanCode, ignoreCase = true) }?.let { return it }
        }

        val normQuery = normalizeForMatch(rawName)
        if (normQuery.length < 4) return null

        // 1. Exact normalized match.
        catalogCourses.firstOrNull {
            normalizeForMatch(it.nameFa) == normQuery ||
                normalizeForMatch(it.nameEn) == normQuery
        }?.let { return it }

        // 2. Guarded fuzzy match (must agree on course level digit 1..4 if present).
        val queryLevel = extractLevel(normQuery)
        var bestCourse: MajorCatalogCourse? = null
        var bestScore = 0.0
        var secondScore = 0.0

        for (candidate in catalogCourses) {
            val faNorm = normalizeForMatch(candidate.nameFa)
            val enNorm = normalizeForMatch(candidate.nameEn)

            val faScore = scoreCandidate(normQuery, queryLevel, faNorm)
            val enScore = scoreCandidate(normQuery, queryLevel, enNorm)
            val score = max(faScore, enScore)

            if (score > bestScore) {
                secondScore = bestScore
                bestScore = score
                bestCourse = candidate
            } else if (score > secondScore) {
                secondScore = score
            }
        }

        if (bestCourse == null || bestScore < MIN_SIMILARITY) return null
        if (secondScore >= MIN_SIMILARITY && (bestScore - secondScore) < MIN_CLEAR_MARGIN) return null
        return bestCourse
    }

    private fun scoreCandidate(query: String, queryLevel: String?, candidate: String): Double {
        if (candidate.length < 4) return 0.0
        val candidateLevel = extractLevel(candidate)
        if (queryLevel != candidateLevel) return 0.0
        val direct = compactSimilarity(query, candidate)
        val strippedQuery = stripTrailingPlural(query)
        val strippedCandidate = stripTrailingPlural(candidate)
        val pluralAgnostic = if (strippedQuery != query || strippedCandidate != candidate) {
            compactSimilarity(strippedQuery, strippedCandidate)
        } else {
            0.0
        }
        return max(direct, pluralAgnostic)
    }

    private fun compactSimilarity(a: String, b: String): Double {
        val maxLen = max(a.length, b.length)
        if (abs(a.length - b.length) > max(3, maxLen / 3)) return 0.0
        val compactA = a.replace(" ", "")
        val compactB = b.replace(" ", "")
        val compactMax = max(compactA.length, compactB.length)
        if (compactMax == 0) return 0.0
        val dist = levenshtein(compactA, compactB)
        return 1.0 - (dist.toDouble() / compactMax.toDouble())
    }

    private fun stripTrailingPlural(normalized: String): String =
        when {
            normalized.endsWith(" ها") && normalized.length > 5 -> normalized.removeSuffix(" ها").trim()
            normalized.endsWith("ها") && normalized.length > 5 -> normalized.removeSuffix("ها").trim()
            else -> normalized
        }

    private fun extractLevel(normalized: String): String? =
        LEVEL_REGEX.find(normalized)?.groupValues?.get(1)

    internal fun normalizeForMatch(raw: String): String =
        ScheduleTextParser.normalize(raw)
            .replace(Regex("[^\\p{L}\\d\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()

    private fun compactKey(raw: String): String = raw.replace(" ", "")

    internal fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = min(
                    min(curr[j] + 1, prev[j + 1] + 1),
                    prev[j] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
