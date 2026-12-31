package com.thepoo7an.unimate.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

private const val TAG = "SchedulePhotoParser"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION_PX = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_PROMPT = """
You are an expert Iranian university academic schedule extractor (Golestan, Amoozeshyar, Behestan, SAMA, and student spreadsheets/cards).
Analyze the provided screenshot(s) carefully and extract ALL visible:
1. semesterTitle (e.g. "پاییز ۱۴۰۵" or "نیم‌سال اول ۱۴۰۵-۱۴۰۶") if clearly shown.
2. courses: deduplicated list of courses with exact Persian or English course name, course code (if shown), integer units (default 3 if missing, 1..6), instructor name (if shown), and type ("THEORY" or "PRACTICAL").
3. sessions: weekly recurring class sessions linked by matching courseName.
   - dayOfWeek MUST use Saturday-first integer index: 0=شنبه (Saturday), 1=یکشنبه (Sunday), 2=دوشنبه (Monday), 3=سه‌شنبه (Tuesday), 4=چهارشنبه (Wednesday), 5=پنجشنبه (Thursday), 6=جمعه (Friday).
   - Convert 24-hour times strictly (e.g. 08:00 -> startHour=8, startMinute=0; 13:30 -> startHour=13, startMinute=30).
   - weekType MUST be "EVERY", "ODD" (هفته فرد / ف), or "EVEN" (هفته زوج / ز).
   - location is classroom/building/hall if shown (empty string if missing).
4. exams: midterm/final/quiz exam entries linked by matching courseName.
   - examType MUST be "FINAL", "MIDTERM", "QUIZ", "PROJECT", or "OTHER".
   - dateJalali MUST be formatted strictly as ASCII YYYY/MM/DD when a Persian/Jalali date is shown (e.g. "1405/10/25").
   - dateGregorian MUST be formatted as YYYY-MM-DD only if a Gregorian date is shown, otherwise empty string.
   - Convert exam start time to startHour (0..23) and startMinute (0..59).
   - Include location (سالن/ساختمان) and seatNumber (شماره صندلی) if shown.
Never invent courses, sessions, or exams that are not visible in the image(s).
Convert all Persian/Arabic digits inside date/time/number fields to standard ASCII digits.
"""

/**
 * Extracts structured courses, weekly timetable sessions, and exam dates from user-selected
 * screenshots using Firebase AI Logic (Gemini) with strict JSON schema and transient failover.
 */
@Singleton
class SchedulePhotoParser @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val scheduleSchema = Schema.obj(
        properties = mapOf(
            "semesterTitle" to Schema.string(
                description = "Active semester name if visible, e.g. پاییز ۱۴۰۵",
                nullable = true
            ),
            "courses" to Schema.array(
                description = "Deduplicated list of extracted university courses",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Course title in Persian or English"),
                        "code" to Schema.string(description = "Course code if shown, else empty"),
                        "units" to Schema.integer(description = "Credit units (1..6)"),
                        "instructor" to Schema.string(description = "Instructor name if shown, else empty"),
                        "type" to Schema.enumeration(
                            values = listOf("THEORY", "PRACTICAL"),
                            description = "THEORY for lecture courses, PRACTICAL for labs/workshops"
                        )
                    ),
                    optionalProperties = listOf("code", "instructor", "type")
                )
            ),
            "sessions" to Schema.array(
                description = "Weekly class sessions",
                items = Schema.obj(
                    properties = mapOf(
                        "courseName" to Schema.string(description = "Exact matching course name from courses list"),
                        "dayOfWeek" to Schema.integer(description = "0=Sat, 1=Sun, 2=Mon, 3=Tue, 4=Wed, 5=Thu, 6=Fri"),
                        "startHour" to Schema.integer(description = "24h start hour (0..23)"),
                        "startMinute" to Schema.integer(description = "Start minute (0..59)"),
                        "endHour" to Schema.integer(description = "24h end hour (0..23)"),
                        "endMinute" to Schema.integer(description = "End minute (0..59)"),
                        "location" to Schema.string(description = "Classroom or building if shown, else empty"),
                        "weekType" to Schema.enumeration(
                            values = listOf("EVERY", "ODD", "EVEN"),
                            description = "Class recurrence pattern"
                        )
                    ),
                    optionalProperties = listOf("location", "weekType")
                )
            ),
            "exams" to Schema.array(
                description = "Extracted exams (final, midterm, etc.)",
                items = Schema.obj(
                    properties = mapOf(
                        "courseName" to Schema.string(description = "Exact matching course name from courses list"),
                        "examType" to Schema.enumeration(
                            values = listOf("FINAL", "MIDTERM", "QUIZ", "PROJECT", "OTHER"),
                            description = "Type of exam"
                        ),
                        "dateJalali" to Schema.string(description = "ASCII YYYY/MM/DD Jalali date if shown, else empty"),
                        "dateGregorian" to Schema.string(description = "ASCII YYYY-MM-DD Gregorian date if shown, else empty"),
                        "startHour" to Schema.integer(description = "24h exam start hour (0..23)"),
                        "startMinute" to Schema.integer(description = "Exam start minute (0..59)"),
                        "location" to Schema.string(description = "Exam hall/room if shown, else empty"),
                        "seatNumber" to Schema.string(description = "Seat number if shown, else empty")
                    ),
                    optionalProperties = listOf("dateJalali", "dateGregorian", "location", "seatNumber")
                )
            )
        ),
        optionalProperties = listOf("semesterTitle")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scheduleSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = content { text(SYSTEM_PROMPT.trim()) }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    suspend fun parseImages(uris: List<Uri>): ExtractedSchedulePayload {
        require(uris.isNotEmpty()) { "No image selected." }
        val bitmaps = withContext(Dispatchers.IO) {
            uris.mapNotNull { decodeScaledBitmap(it) }
        }
        require(bitmaps.isNotEmpty()) { "Could not decode selected image(s)." }

        try {
            val prompt = content {
                text(
                    "Extract all visible courses, weekly class sessions (Saturday=0..Friday=6, odd/even week), " +
                        "and exam dates (Jalali YYYY/MM/DD when present) from these university schedule/exam screenshots."
                )
                bitmaps.forEach { bitmap -> image(bitmap) }
            }

            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                throw IllegalStateException("مدل هوش مصنوعی پاسخ خالی برگرداند.")
            }
            return json.decodeFromString<ExtractedSchedulePayload>(rawJson)
        } finally {
            bitmaps.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW, origH) / sampleSize > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= MAX_IMAGE_DIMENSION_PX) return decoded

        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
