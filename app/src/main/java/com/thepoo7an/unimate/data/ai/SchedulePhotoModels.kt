package com.thepoo7an.unimate.data.ai

import kotlinx.serialization.Serializable

/**
 * Structured schedule extracted on-device from screenshots (Tesseract OCR + ScheduleTextParser).
 */
@Serializable
data class ExtractedSchedulePayload(
    val semesterTitle: String? = null,
    val courses: List<ExtractedCourseDto> = emptyList(),
    val sessions: List<ExtractedSessionDto> = emptyList(),
    val exams: List<ExtractedExamDto> = emptyList()
)

data class ScheduleScanResult(
    val payload: ExtractedSchedulePayload,
    val rawText: String
)

@Serializable
data class ExtractedCourseDto(
    val name: String,
    val code: String = "",
    val units: Int = 3,
    val instructor: String = "",
    val type: String = "THEORY"
)

@Serializable
data class ExtractedSessionDto(
    val courseName: String,
    val dayOfWeek: Int = 0, // 0 = Saturday .. 6 = Friday
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 9,
    val endMinute: Int = 30,
    val location: String = "",
    val weekType: String = "EVERY" // EVERY | ODD | EVEN
)

@Serializable
data class ExtractedExamDto(
    val courseName: String,
    val examType: String = "FINAL", // FINAL | MIDTERM | QUIZ | PROJECT | OTHER
    val dateJalali: String = "", // YYYY/MM/DD e.g. 1405/10/25
    val dateGregorian: String = "", // optional YYYY-MM-DD fallback
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val location: String = "",
    val seatNumber: String = ""
)
