package com.thepoo7an.unimate.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "SchedulePhotoParser"
private const val OCR_LANGUAGE = "fas"
private const val TESSDATA_ASSET_DIR = "tessdata"
private const val OCR_TIMEOUT_MS = 90_000L

/** Width-preserving scaling keeps text crisp even on tall scrolling screenshots. */
private const val MIN_TARGET_WIDTH_PX = 1600
private const val MAX_TARGET_WIDTH_PX = 2400
private const val MAX_SCALED_HEIGHT_PX = 12_000
private const val TILE_HEIGHT_PX = 2100
private const val TILE_OVERLAP_PX = 260
private const val MAX_TILES_PER_IMAGE = 6
private const val MAX_PDF_PAGES = 6

/**
 * Extracts courses, weekly sessions and exam dates from schedule screenshots entirely on-device:
 * EXIF-aware decoding, tiling for tall scrolling sheets, dark-mode auto-inversion & contrast
 * stretching, multi-pass Tesseract LSTM OCR with bounding-box row reconstruction, and
 * deterministic [ScheduleTextParser] rules.
 */
@Singleton
class SchedulePhotoParser @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    // TessBaseAPI is not thread-safe; one scan at a time.
    private val ocrMutex = Mutex()

    suspend fun parseImages(uris: List<Uri>): ExtractedSchedulePayload =
        parseImagesWithDetails(uris).payload

    suspend fun parseImagesWithDetails(uris: List<Uri>): ScheduleScanResult {
        require(uris.isNotEmpty()) { "No image selected." }
        return ocrMutex.withLock {
            withTimeout(OCR_TIMEOUT_MS) {
                withContext(Dispatchers.Default) {
                    recognizeAndParse(uris)
                }
            }
        }
    }

    private suspend fun recognizeAndParse(uris: List<Uri>): ScheduleScanResult {
        val dataPath = ensureTessData()
        val tess = TessBaseAPI()
        try {
            val initialized = tess.init(dataPath, OCR_LANGUAGE, TessBaseAPI.OEM_LSTM_ONLY) ||
                tess.init(dataPath, OCR_LANGUAGE)
            check(initialized) { "Could not load the offline OCR model." }
            tess.setVariable("preserve_interword_spaces", "1")
            tess.setVariable("user_defined_dpi", "300")

            val primaryText = StringBuilder()
            val fallbackText = StringBuilder()
            var decodedAny = false

            for (uri in uris) {
                currentCoroutineContext().ensureActive()
                val pageBitmaps = withContext(Dispatchers.IO) { decodeNormalizedPages(uri) }
                if (pageBitmaps.isEmpty()) continue
                decodedAny = true
                for (baseBitmap in pageBitmaps) {
                    try {
                        val tiles = sliceIntoTiles(baseBitmap)
                        for (tile in tiles) {
                            currentCoroutineContext().ensureActive()
                            try {
                                val enhanced = enhanceGrayscale(tile)
                                try {
                                    // Pass 1: SPARSE_TEXT + bounding-box row reconstruction handles bordered tables.
                                    val pass1 = recognizeWithMode(
                                        tess,
                                        enhanced,
                                        TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                                    )
                                    primaryText.append(pass1).append('\n')

                                    val tilePayload = ScheduleTextParser.parse(pass1)
                                    // If this tile yielded fewer than 2 courses, also run an adaptive binarized pass.
                                    if (tilePayload.courses.size < 2) {
                                        currentCoroutineContext().ensureActive()
                                        val binarized = binarizeOtsu(enhanced, removeGridLines = true)
                                        try {
                                            val pass2 = recognizeWithMode(
                                                tess,
                                                binarized,
                                                TessBaseAPI.PageSegMode.PSM_AUTO
                                            )
                                            val pass2Payload = ScheduleTextParser.parse(pass2)
                                            val bestTileText = if (scorePayload(pass2Payload) > scorePayload(tilePayload)) {
                                                pass2
                                            } else {
                                                pass1
                                            }
                                            fallbackText.append(bestTileText).append('\n')
                                        } finally {
                                            if (binarized !== enhanced && !binarized.isRecycled) binarized.recycle()
                                        }
                                    } else {
                                        fallbackText.append(pass1).append('\n')
                                    }
                                } finally {
                                    if (enhanced !== tile && !enhanced.isRecycled) enhanced.recycle()
                                }
                            } finally {
                                if (tile !== baseBitmap && !tile.isRecycled) tile.recycle()
                            }
                        }
                    } finally {
                        if (!baseBitmap.isRecycled) baseBitmap.recycle()
                    }
                }
            }

            require(decodedAny) { "Could not decode selected image(s)." }

            val primaryRaw = primaryText.toString().trim()
            val fallbackRaw = fallbackText.toString().trim()
            val primaryPayload = ScheduleTextParser.parse(primaryRaw)
            val fallbackPayload = ScheduleTextParser.parse(fallbackRaw)
            val useFallback = scorePayload(fallbackPayload) >= scorePayload(primaryPayload)
            val best = if (useFallback) fallbackPayload else primaryPayload
            val bestRaw = if (useFallback) fallbackRaw else primaryRaw

            // Final whole-image single-block retry if very little was extracted from a single-page screenshot.
            if (best.courses.size <= 1 && uris.size == 1 && !isPdfUri(context, uris.first())) {
                currentCoroutineContext().ensureActive()
                val retryBitmap = withContext(Dispatchers.IO) { decodeNormalizedBitmap(uris.first()) }
                if (retryBitmap != null) {
                    try {
                        val enhanced = enhanceGrayscale(retryBitmap)
                        try {
                            val retryText = recognizeWithMode(
                                tess,
                                enhanced,
                                TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                            ).trim()
                            val retryPayload = ScheduleTextParser.parse(retryText)
                            if (scorePayload(retryPayload) > scorePayload(best)) {
                                Log.d(TAG, "Retry SINGLE_BLOCK improved score: ${scorePayload(retryPayload)} > ${scorePayload(best)}")
                                return ScheduleScanResult(payload = retryPayload, rawText = retryText)
                            }
                        } finally {
                            if (enhanced !== retryBitmap && !enhanced.isRecycled) enhanced.recycle()
                        }
                    } finally {
                        if (!retryBitmap.isRecycled) retryBitmap.recycle()
                    }
                }
            }

            Log.d(
                TAG,
                "OCR extracted ${best.courses.size} courses, ${best.sessions.size} sessions, ${best.exams.size} exams"
            )
            return ScheduleScanResult(payload = best, rawText = bestRaw)
        } finally {
            tess.recycle()
        }
    }

    private fun recognizeWithMode(tess: TessBaseAPI, bitmap: Bitmap, psm: Int): String {
        tess.setPageSegMode(psm)
        tess.setImage(bitmap)
        return try {
            val rawUtf8 = tess.getUTF8Text().orEmpty()
            val reconstructed = extractBoundingBoxLines(tess)
            val boxText = reconstructed.joinToString("\n")
            // Prefer bounding-box reconstructed lines when they preserve meaningful text;
            // fall back to Tesseract's native text stream when sparse.
            when {
                reconstructed.isEmpty() -> rawUtf8
                boxText.length < rawUtf8.trim().length / 2 -> rawUtf8
                else -> {
                    val boxScore = scorePayload(ScheduleTextParser.parse(boxText))
                    val rawScore = scorePayload(ScheduleTextParser.parse(rawUtf8))
                    if (rawScore > boxScore) rawUtf8 else boxText
                }
            }
        } finally {
            tess.clear()
        }
    }

    private fun extractBoundingBoxLines(tess: TessBaseAPI): List<String> {
        val iterator = tess.resultIterator ?: return emptyList()
        val words = mutableListOf<OcrWord>()
        return try {
            iterator.begin()
            do {
                val text = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_WORD).orEmpty()
                if (text.isNotBlank()) {
                    val box = iterator.getBoundingBox(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                    if (box != null && box.size == 4 && box[2] > box[0] && box[3] > box[1]) {
                        val conf = iterator.confidence(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                        words += OcrWord(
                            text = text,
                            left = box[0],
                            top = box[1],
                            right = box[2],
                            bottom = box[3],
                            confidence = conf
                        )
                    }
                }
            } while (iterator.next(TessBaseAPI.PageIteratorLevel.RIL_WORD))
            OcrRowReconstructor.reconstructLines(words)
        } catch (e: Exception) {
            Log.w(TAG, "Bounding-box reconstruction failed, falling back to UTF8 text", e)
            emptyList()
        } finally {
            runCatching { iterator.delete() }
        }
    }

    private fun scorePayload(payload: ExtractedSchedulePayload): Int {
        val metaBonus = payload.courses.sumOf {
            (if (it.code.isNotBlank()) 1 else 0) +
                (if (it.instructor.isNotBlank()) 1 else 0)
        }
        return payload.courses.size * 5 +
            payload.sessions.size * 3 +
            payload.exams.size * 3 +
            metaBonus
    }

    /** Copies the bundled traineddata from assets once; Tesseract needs a real file path. */
    private fun ensureTessData(): String {
        val root = File(context.filesDir, "tesseract")
        val dir = File(root, TESSDATA_ASSET_DIR).apply { mkdirs() }
        val target = File(dir, "$OCR_LANGUAGE.traineddata")
        val assetPath = "$TESSDATA_ASSET_DIR/$OCR_LANGUAGE.traineddata"
        val assetSize = runCatching { context.assets.openFd(assetPath).use { it.length } }.getOrNull()
        if (!target.exists() || target.length() == 0L || (assetSize != null && assetSize != target.length())) {
            val tmp = File(dir, "$OCR_LANGUAGE.traineddata.tmp")
            context.assets.open(assetPath).use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        return root.absolutePath
    }

    private fun decodeNormalizedPages(uri: Uri): List<Bitmap> =
        if (isPdfUri(context, uri)) {
            renderPdfPages(uri)
        } else {
            listOfNotNull(decodeNormalizedBitmap(uri))
        }

    private fun renderPdfPages(uri: Uri): List<Bitmap> {
        val descriptor = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
            ?: return emptyList()
        val rendered = mutableListOf<Bitmap>()
        try {
            PdfRenderer(descriptor).use { renderer ->
                val count = min(renderer.pageCount, MAX_PDF_PAGES)
                for (index in 0 until count) {
                    renderer.openPage(index).use { page ->
                        if (page.width <= 0 || page.height <= 0) return@use
                        val rawScale = MAX_TARGET_WIDTH_PX.toFloat() / page.width.toFloat()
                        val minScale = MIN_TARGET_WIDTH_PX.toFloat() / page.width.toFloat()
                        val scale = rawScale.coerceAtLeast(minScale)
                            .coerceAtMost(MAX_SCALED_HEIGHT_PX.toFloat() / page.height.toFloat())
                        val outW = (page.width * scale).roundToInt().coerceAtLeast(1)
                        val outH = (page.height * scale).roundToInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        rendered += bitmap
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed rendering PDF uri=$uri", e)
            rendered.forEach { if (!it.isRecycled) it.recycle() }
            rendered.clear()
        } finally {
            runCatching { descriptor.close() }
        }
        return rendered
    }

    private fun decodeNormalizedBitmap(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val rotation = readExifRotationDegrees(uri)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        val effectiveW = if (rotation == 90 || rotation == 270) origH else origW
        var sampleSize = 1
        while (effectiveW / sampleSize > MAX_TARGET_WIDTH_PX * 2) sampleSize *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            bitmap = rotated
        }

        // Scale by reading width so tall scrolling screenshots don't shrink Persian glyphs into blur.
        val scale = when {
            bitmap.width < MIN_TARGET_WIDTH_PX -> MIN_TARGET_WIDTH_PX.toFloat() / bitmap.width
            bitmap.width > MAX_TARGET_WIDTH_PX -> MAX_TARGET_WIDTH_PX.toFloat() / bitmap.width
            else -> 1f
        }
        val cappedScale = if (bitmap.height * scale > MAX_SCALED_HEIGHT_PX) {
            MAX_SCALED_HEIGHT_PX.toFloat() / bitmap.height
        } else {
            scale
        }
        if (cappedScale != 1f) {
            val scaledW = (bitmap.width * cappedScale).roundToInt().coerceAtLeast(1)
            val scaledH = (bitmap.height * cappedScale).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, scaledW, scaledH, true)
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }
        return bitmap
    }

    private fun readExifRotationDegrees(uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)

    /** Slices tall scrolling screenshots into overlapping horizontal strips. */
    private fun sliceIntoTiles(source: Bitmap): List<Bitmap> {
        if (source.height <= TILE_HEIGHT_PX + TILE_OVERLAP_PX) return listOf(source)
        val tiles = mutableListOf<Bitmap>()
        var y = 0
        while (y < source.height && tiles.size < MAX_TILES_PER_IMAGE) {
            val end = min(source.height, y + TILE_HEIGHT_PX)
            val h = end - y
            if (h <= 0) break
            tiles += Bitmap.createBitmap(source, 0, y, source.width, h)
            if (end >= source.height) break
            y = max(y + 1, end - TILE_OVERLAP_PX)
        }
        return tiles
    }

    /**
     * Converts to high-contrast grayscale and automatically inverts dark-mode screenshots
     * so Tesseract always sees dark ink on a light background.
     */
    private fun enhanceGrayscale(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val count = w * h
        val pixels = IntArray(count)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = IntArray(count)
        val hist = IntArray(256)
        var sum = 0L
        for (i in 0 until count) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = (r * 77 + g * 150 + b * 29) shr 8
            luma[i] = y
            hist[y]++
            sum += y
        }

        val mean = sum.toFloat() / count.coerceAtLeast(1)
        val invert = mean < 120f

        // Percentile stretch (2%..98%) suppresses faint zebra stripes and boosts colored text.
        val lowCut = percentileFromHist(hist, count, 0.02f)
        val highCut = percentileFromHist(hist, count, 0.98f).coerceAtLeast(lowCut + 1)
        val span = (highCut - lowCut).toFloat()

        for (i in 0 until count) {
            var v = ((luma[i] - lowCut) * 255f / span).roundToInt().coerceIn(0, 255)
            if (invert) v = 255 - v
            pixels[i] = Color.rgb(v, v, v)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /** Global Otsu binarization (with optional table grid-line removal) used as a fallback pass. */
    private fun binarizeOtsu(grayscale: Bitmap, removeGridLines: Boolean = false): Bitmap {
        val w = grayscale.width
        val h = grayscale.height
        val count = w * h
        val pixels = IntArray(count)
        grayscale.getPixels(pixels, 0, w, 0, 0, w, h)

        val hist = IntArray(256)
        for (i in 0 until count) {
            hist[pixels[i] and 0xFF]++
        }

        var sumTotal = 0.0
        for (t in 0..255) sumTotal += t * hist[t]
        var sumB = 0.0
        var wB = 0.0
        var maxVar = -1.0
        var threshold = 165
        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0.0) continue
            val wF = count - wB
            if (wF == 0.0) break
            sumB += t * hist[t]
            val mB = sumB / wB
            val mF = (sumTotal - sumB) / wF
            val between = wB * wF * (mB - mF) * (mB - mF)
            if (between > maxVar) {
                maxVar = between
                threshold = t
            }
        }
        // Slightly favor cleaner foreground ink on Persian dots and diacritics.
        val adjusted = (threshold - 10).coerceIn(70, 210)
        for (i in 0 until count) {
            val v = if ((pixels[i] and 0xFF) < adjusted) 0 else 255
            pixels[i] = Color.rgb(v, v, v)
        }
        if (removeGridLines) {
            TableLineRemover.removeLines(pixels, w, h)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun percentileFromHist(hist: IntArray, total: Int, fraction: Float): Int {
        val target = (total * fraction).toInt().coerceIn(0, total)
        var acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }

    companion object {
        /** Detects PDF URIs via MIME type, path suffix, or `%PDF` magic header. */
        fun isPdfUri(context: Context, uri: Uri): Boolean {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime.equals("application/pdf", ignoreCase = true)) return true
            val path = uri.lastPathSegment.orEmpty()
            if (path.endsWith(".pdf", ignoreCase = true)) return true
            return runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val header = ByteArray(4)
                    val read = stream.read(header)
                    read == 4 &&
                        header[0] == '%'.code.toByte() &&
                        header[1] == 'P'.code.toByte() &&
                        header[2] == 'D'.code.toByte() &&
                        header[3] == 'F'.code.toByte()
                } ?: false
            }.getOrDefault(false)
        }

        /** Renders a thumbnail bitmap and total page count for PDF preview chips. */
        fun renderPdfPreviewThumbnail(
            context: Context,
            uri: Uri,
            maxWidthPx: Int = 480
        ): Pair<Bitmap, Int>? {
            val descriptor = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
                ?: return null
            return try {
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    val totalPages = renderer.pageCount
                    renderer.openPage(0).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceAtMost(3f)
                        val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                        val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp to totalPages
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed generating PDF preview thumbnail", e)
                null
            } finally {
                runCatching { descriptor.close() }
            }
        }
    }
}
