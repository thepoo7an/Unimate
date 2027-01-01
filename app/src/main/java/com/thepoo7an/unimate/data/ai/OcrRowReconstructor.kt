package com.thepoo7an.unimate.data.ai

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Word token with pixel bounding box produced by Tesseract's ResultIterator.
 * Kept pure Kotlin so row reconstruction logic is directly unit-testable.
 */
data class OcrWord(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val confidence: Float = 100f
) {
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerY: Float get() = (top + bottom) / 2f
    val centerX: Float get() = (left + right) / 2f
}

/**
 * Reconstructs visual horizontal table rows from word bounding boxes.
 * Fixes Tesseract's tendency on bordered university portals (Golestan/Amoozeshyar/Sama)
 * to read columns vertically instead of row-by-row.
 */
object OcrRowReconstructor {

    private val BORDER_NOISE_REGEX = Regex("^[|¦│┃║┌┐└┘─━═┼┤├┬┴+_=~•▪■`'\"\\\\]+$")

    private class RowBucket(initial: OcrWord) {
        val words = mutableListOf(initial)
        var centerY: Float = initial.centerY
        var top: Int = initial.top
        var bottom: Int = initial.bottom

        fun add(word: OcrWord) {
            words += word
            val n = words.size.toFloat()
            centerY = (centerY * (n - 1f) + word.centerY) / n
            top = min(top, word.top)
            bottom = max(bottom, word.bottom)
        }
    }

    fun reconstructLines(rawWords: List<OcrWord>): List<String> {
        val words = rawWords.mapNotNull { w ->
            val trimmed = w.text.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            if (BORDER_NOISE_REGEX.matches(trimmed)) return@mapNotNull null
            // Drop ultra-low-confidence stray punctuation/glyphs while keeping digits (codes/units).
            if (w.confidence in 0f..14f && trimmed.length <= 2 && trimmed.none { it.isDigit() }) {
                return@mapNotNull null
            }
            w.copy(text = trimmed)
        }
        if (words.isEmpty()) return emptyList()

        val heights = words.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2].coerceAtLeast(8)
        val yTolerance = max(8f, medianHeight * 0.58f)

        val buckets = mutableListOf<RowBucket>()
        for (word in words.sortedBy { it.centerY }) {
            val match = buckets.minByOrNull { abs(it.centerY - word.centerY) }
            val fits = match != null &&
                abs(match.centerY - word.centerY) <= yTolerance &&
                hasVerticalOverlap(match.top, match.bottom, word.top, word.bottom)
            if (match != null && fits) {
                match.add(word)
            } else {
                buckets += RowBucket(word)
            }
        }

        val isRtl = detectRtl(words)
        val wideGapPx = medianHeight * 1.6f

        return buckets
            .sortedBy { it.centerY }
            .mapNotNull { bucket ->
                val ordered = if (isRtl) {
                    bucket.words.sortedByDescending { it.centerX }
                } else {
                    bucket.words.sortedBy { it.centerX }
                }
                val sb = StringBuilder()
                ordered.forEachIndexed { idx, w ->
                    if (idx > 0) {
                        val prev = ordered[idx - 1]
                        val gap = if (isRtl) prev.left - w.right else w.left - prev.right
                        sb.append(if (gap >= wideGapPx) "  " else " ")
                    }
                    sb.append(w.text)
                }
                sb.toString().trim().takeIf { it.isNotEmpty() }
            }
    }

    private fun hasVerticalOverlap(aTop: Int, aBottom: Int, bTop: Int, bBottom: Int): Boolean {
        val overlap = min(aBottom, bBottom) - max(aTop, bTop)
        val minHeight = min((aBottom - aTop).coerceAtLeast(1), (bBottom - bTop).coerceAtLeast(1))
        return overlap >= minHeight * 0.15f
    }

    private fun detectRtl(words: List<OcrWord>): Boolean {
        var arabicCount = 0
        var latinCount = 0
        for (w in words) {
            for (ch in w.text) {
                when {
                    ch in '\u0600'..'\u06FF' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF' -> arabicCount++
                    ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
                }
            }
        }
        return arabicCount >= latinCount
    }
}
