package com.thepoo7an.unimate.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

private const val TAG = "SchedulePhotoParser"
private const val OCR_LANGUAGE = "fas"
private const val TESSDATA_ASSET_DIR = "tessdata"
private const val OCR_TIMEOUT_MS = 60_000L

/** Tesseract reads best around 300 DPI: upscale small screenshots, cap very large photos. */
private const val MIN_IMAGE_DIMENSION_PX = 1800
private const val MAX_IMAGE_DIMENSION_PX = 3000

/**
 * Extracts courses, weekly sessions and exam dates from schedule screenshots entirely on-device:
 * Tesseract OCR (bundled Persian model, no internet) followed by [ScheduleTextParser] rules.
 */
@Singleton
class SchedulePhotoParser @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    // TessBaseAPI is not thread-safe; one scan at a time.
    private val ocrMutex = Mutex()

    suspend fun parseImages(uris: List<Uri>): ExtractedSchedulePayload {
        require(uris.isNotEmpty()) { "No image selected." }
        return ocrMutex.withLock {
            withTimeout(OCR_TIMEOUT_MS) {
                withContext(Dispatchers.Default) {
                    val text = recognize(uris)
                    Log.d(TAG, "OCR produced ${text.length} chars")
                    ScheduleTextParser.parse(text)
                }
            }
        }
    }

    private suspend fun recognize(uris: List<Uri>): String {
        val dataPath = ensureTessData()
        val tess = TessBaseAPI()
        try {
            check(tess.init(dataPath, OCR_LANGUAGE)) { "Could not load the offline OCR model." }
            tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            val out = StringBuilder()
            for (uri in uris) {
                currentCoroutineContext().ensureActive()
                val bitmap = withContext(Dispatchers.IO) { decodeForOcr(uri) } ?: continue
                try {
                    tess.setImage(bitmap)
                    out.append(tess.getUTF8Text().orEmpty()).append('\n')
                    tess.clear()
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
            require(out.isNotBlank()) { "Could not decode selected image(s)." }
            return out.toString()
        } finally {
            tess.recycle()
        }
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

    private fun decodeForOcr(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW, origH) / sampleSize > MAX_IMAGE_DIMENSION_PX * 2) sampleSize *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val maxSide = max(decoded.width, decoded.height)
        val scale = when {
            maxSide > MAX_IMAGE_DIMENSION_PX -> MAX_IMAGE_DIMENSION_PX.toFloat() / maxSide
            maxSide < MIN_IMAGE_DIMENSION_PX -> MIN_IMAGE_DIMENSION_PX.toFloat() / maxSide
            else -> return decoded
        }
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
