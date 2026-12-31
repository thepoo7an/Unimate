package com.thepoo7an.unimate.presentation.timetable

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

/**
 * Generates an Obsidian-themed 1080x1920 lock-screen wallpaper PNG of the weekly schedule
 * and saves it to Pictures/UniMate via MediaStore (zero storage permissions on API 29+).
 */
object TimetableWallpaperExporter {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    private val ACCENT_PALETTE = intArrayOf(
        0xFF818CF8.toInt(), // Indigo
        0xFF34D399.toInt(), // Emerald
        0xFFFBBF24.toInt(), // Amber
        0xFF38BDF8.toInt(), // Sky
        0xFFC084FC.toInt(), // Violet
        0xFFFB7185.toInt()  // Rose
    )

    fun renderWallpaper(
        context: Context,
        semesterTitle: String,
        weekParity: WeekType,
        sessions: List<TimetableSessionItem>,
        language: AppLanguage
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.vazirmatn)
        }.getOrNull() ?: Typeface.DEFAULT

        // Deep Obsidian gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(0xFF090C12.toInt(), 0xFF101829.toInt(), 0xFF0A0F1A.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle luminous top glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, 460f,
                intArrayOf(0x3360A5FA, 0x0060A5FA),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), 460f, glowPaint)

        // Header text (safe below Android lock-screen clock area)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 48f
            textAlign = Paint.Align.CENTER
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA8BE.toInt()
            textSize = 30f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }
        val parityLabel = when (weekParity) {
            WeekType.EVERY -> context.getString(R.string.parity_all)
            WeekType.ODD -> context.getString(R.string.parity_odd)
            WeekType.EVEN -> context.getString(R.string.parity_even)
        }
        val headerTitle = if (semesterTitle.isNotBlank()) {
            "UniMate • ${PersianDigits.format(semesterTitle, language)}"
        } else {
            context.getString(R.string.timetable_title)
        }
        canvas.drawText(headerTitle, WIDTH / 2f, 270f, titlePaint)
        canvas.drawText(parityLabel, WIDTH / 2f, 320f, subtitlePaint)

        val gridLeft = 108f
        val gridRight = WIDTH - 36f
        val gridTop = 410f
        val gridBottom = HEIGHT - 150f

        val hasFriday = sessions.any { it.session.dayOfWeek == AcademicDay.FRIDAY.dayIndex }
        val days = if (hasFriday) AcademicDay.entries else AcademicDay.entries.filter { it != AcademicDay.FRIDAY }
        val isRtl = language == AppLanguage.PERSIAN
        val orderedDays = if (isRtl) days.reversed() else days

        val minStart = sessions.minOfOrNull { it.session.startTime } ?: (8 * 60)
        val maxEnd = sessions.maxOfOrNull { it.session.endTime } ?: (18 * 60)
        val startHour = (minStart / 60).coerceIn(0, 8)
        val endHour = ((maxEnd + 59) / 60).coerceIn(18, 24).coerceAtLeast(startHour + 4)

        val dayColWidth = (gridRight - gridLeft) / orderedDays.size
        val hourHeight = (gridBottom - gridTop) / (endHour - startHour)

        // Grid backdrop card
        val gridCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC111622.toInt()
        }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2B354B.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val cardRect = RectF(36f, gridTop - 64f, gridRight, gridBottom)
        canvas.drawRoundRect(cardRect, 32f, 32f, gridCardPaint)
        canvas.drawRoundRect(cardRect, 32f, 32f, gridBorderPaint)

        // Day headers
        val dayHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2EEFF.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        orderedDays.forEachIndexed { col, day ->
            val cx = gridLeft + dayColWidth * col + dayColWidth / 2f
            canvas.drawText(context.getString(day.shortLabelRes), cx, gridTop - 20f, dayHeaderPaint)
        }

        // Time axis and horizontal lines
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA8BE.toInt()
            textSize = 20f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x332B354B
            strokeWidth = 1.5f
        }
        for (hour in startHour..endHour) {
            val y = gridTop + (hour - startHour) * hourHeight
            canvas.drawLine(gridLeft, y, gridRight, y, linePaint)
            if (hour < endHour) {
                val label = PersianDigits.format("%02d:00".format(hour), language)
                canvas.drawText(label, (36f + gridLeft) / 2f, y + 22f, axisPaint)
            }
        }

        // Vertical dividers
        for (col in 0 until orderedDays.size) {
            val x = gridLeft + col * dayColWidth
            canvas.drawLine(x, gridTop - 64f, x, gridBottom, linePaint)
        }

        // Session cards
        val blockFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val blockStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val blockTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF1F5F9.toInt()
            textSize = 20f
            textAlign = Paint.Align.CENTER
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val blockMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = 16f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }

        val dayToCol = orderedDays.mapIndexed { idx, day -> day.dayIndex to idx }.toMap()
        sessions.forEach { item ->
            val col = dayToCol[item.session.dayOfWeek] ?: return@forEach
            val left = gridLeft + col * dayColWidth + 6f
            val right = left + dayColWidth - 12f
            val top = gridTop + ((item.session.startTime - startHour * 60) / 60f) * hourHeight + 3f
            val bottom = (gridTop + ((item.session.endTime - startHour * 60) / 60f) * hourHeight - 3f)
                .coerceAtLeast(top + 48f)

            val accent = ACCENT_PALETTE[Math.floorMod(item.course.id.hashCode(), ACCENT_PALETTE.size)]
            val fill = (accent and 0x00FFFFFF) or 0x3D000000
            val rect = RectF(left, top, right, bottom)
            blockFillPaint.color = fill
            blockStrokePaint.color = accent
            canvas.drawRoundRect(rect, 16f, 16f, blockFillPaint)
            canvas.drawRoundRect(rect, 16f, 16f, blockStrokePaint)

            val cx = (left + right) / 2f
            val courseLabel = PersianDigits.format(item.course.name, language).take(14)
            val timeLabel = JalaliDateFormatter.formatTimeOfDay(item.session.startTime, language)
            canvas.drawText(courseLabel, cx, top + 28f, blockTitlePaint)
            if (bottom - top >= 72f) {
                canvas.drawText(timeLabel, cx, top + 52f, blockMetaPaint)
            }
            if (item.session.location.isNotBlank() && bottom - top >= 98f) {
                val loc = PersianDigits.format(item.session.location, language).take(12)
                canvas.drawText(loc, cx, top + 74f, blockMetaPaint)
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF64748B.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }
        canvas.drawText("UniMate • Offline Student Companion", WIDTH / 2f, HEIGHT - 84f, footerPaint)
        return bitmap
    }

    fun saveAndShare(context: Context, bitmap: Bitmap): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val filename = "UniMate_Schedule_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/UniMate")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val saved = runCatching {
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)

        if (!saved) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.timetable_export_wallpaper))
        )
        return uri
    }
}
