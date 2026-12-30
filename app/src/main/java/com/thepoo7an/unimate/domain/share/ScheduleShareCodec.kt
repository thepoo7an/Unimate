package com.thepoo7an.unimate.domain.share

import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.WeekType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

@Serializable
data class SharedSessionDto(
    val d: Int,
    val s: Int,
    val e: Int,
    val l: String = "",
    val w: String = WeekType.EVERY.name
)

@Serializable
data class SharedExamDto(
    val t: String,
    val tp: String = AssessmentType.FINAL.name,
    val dt: Long,
    val st: Int,
    val l: String = "",
    val wt: Double = 0.0
)

@Serializable
data class SharedCourseDto(
    val n: String,
    val u: Int = 3,
    val i: String = "",
    val c: String = "",
    val ss: List<SharedSessionDto> = emptyList(),
    val ex: List<SharedExamDto> = emptyList()
)

@Serializable
data class SharedSchedulePayload(
    val v: Int = 1,
    val sem: String = "",
    val cs: List<SharedCourseDto> = emptyList()
) {
    val totalSessions: Int get() = cs.sumOf { it.ss.size }
    val totalExams: Int get() = cs.sumOf { it.ex.size }
}

sealed interface ShareDecodeResult {
    data class Valid(val payload: SharedSchedulePayload) : ShareDecodeResult
    data object Invalid : ShareDecodeResult
}

/**
 * Compact, versioned offline codec for sharing a semester timetable and exams via QR code
 * or copied text (`UM1:<base64-deflated-json>`). Uses short field names to stay small enough
 * for single-frame QR codes.
 */
object ScheduleShareCodec {
    const val PREFIX = "UM1:"
    private const val MAX_DECOMPRESSED_BYTES = 128 * 1024

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(payload: SharedSchedulePayload): String {
        val rawBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val compressed = deflate(rawBytes)
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
    }

    fun decode(raw: String): ShareDecodeResult {
        val trimmed = raw.trim()
        val payload = try {
            val jsonString = if (trimmed.startsWith(PREFIX)) {
                val b64 = trimmed.removePrefix(PREFIX)
                val compressed = Base64.getUrlDecoder().decode(b64)
                inflate(compressed).toString(Charsets.UTF_8)
            } else if (trimmed.startsWith("{")) {
                trimmed
            } else {
                return ShareDecodeResult.Invalid
            }
            json.decodeFromString<SharedSchedulePayload>(jsonString)
        } catch (_: Exception) {
            return ShareDecodeResult.Invalid
        }

        if (payload.v != 1 || payload.cs.isEmpty()) return ShareDecodeResult.Invalid
        for (course in payload.cs) {
            if (course.n.isBlank() || course.u !in 1..12) return ShareDecodeResult.Invalid
            for (session in course.ss) {
                if (session.d !in 0..6 || session.s !in 0..1439 || session.e !in 1..1440 || session.s >= session.e) {
                    return ShareDecodeResult.Invalid
                }
                if (enumValues<WeekType>().none { it.name == session.w }) return ShareDecodeResult.Invalid
            }
            for (exam in course.ex) {
                if (exam.t.isBlank() || exam.st !in 0..1439 || exam.wt < 0.0 || !exam.wt.isFinite()) {
                    return ShareDecodeResult.Invalid
                }
                if (enumValues<AssessmentType>().none { it.name == exam.tp }) return ShareDecodeResult.Invalid
            }
        }
        return ShareDecodeResult.Valid(payload)
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buffer = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflate(input: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input)
        val out = ByteArrayOutputStream(input.size * 2)
        val buffer = ByteArray(1024)
        var total = 0
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0) break
            total += count
            if (total > MAX_DECOMPRESSED_BYTES) {
                inflater.end()
                throw IllegalArgumentException("Payload too large")
            }
            out.write(buffer, 0, count)
        }
        inflater.end()
        return out.toByteArray()
    }
}
