package com.thepoo7an.unimate.presentation.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thepoo7an.unimate.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private const val CROP_CACHE_DIR = "cropped_imports"
private const val PREVIEW_MAX_SIDE_PX = 1400
private const val SAVE_MAX_SIDE_PX = 3200
private const val MIN_CROP_FRACTION = 0.12f

private enum class CropDragMode {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE
}

/**
 * Full-screen offline crop & 90-degree rotate dialog for schedule screenshots.
 * Outputs a temporary cropped PNG inside `cacheDir/cropped_imports/` so original gallery files
 * are never touched.
 */
@Composable
fun ImageCropRotateDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onApply: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var basePreview by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(sourceUri) { mutableStateOf(true) }
    var isSaving by remember(sourceUri) { mutableStateOf(false) }
    var rotationSteps by remember(sourceUri) { mutableIntStateOf(0) } // multiples of 90°

    // Normalized crop coordinates [0f..1f] inside the currently rotated image bounds.
    var cropLeft by remember(sourceUri) { mutableStateOf(0f) }
    var cropTop by remember(sourceUri) { mutableStateOf(0f) }
    var cropRight by remember(sourceUri) { mutableStateOf(1f) }
    var cropBottom by remember(sourceUri) { mutableStateOf(1f) }

    LaunchedEffect(sourceUri) {
        isLoading = true
        basePreview = withContext(Dispatchers.IO) {
            decodeExifNormalized(context, sourceUri, PREVIEW_MAX_SIDE_PX)
        }
        isLoading = false
    }

    val rotatedPreview = remember(basePreview, rotationSteps) {
        val src = basePreview ?: return@remember null
        val degrees = ((rotationSteps % 4) + 4) % 4 * 90
        if (degrees == 0) {
            src
        } else {
            rotateBitmap(src, degrees)
        }
    }

    val touchSlopPx = with(density) { 44.dp.toPx() }
    val handleStrokePx = with(density) { 4.dp.toPx() }
    val borderStrokePx = with(density) { 2.dp.toPx() }
    val gridStrokePx = with(density) { 1.dp.toPx() }
    val handleLenPx = with(density) { 22.dp.toPx() }

    val primaryColor = MaterialTheme.colorScheme.tertiary
    val scrimColor = Color.Black.copy(alpha = 0.58f)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0E1117),
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .testTag("photo_crop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("photo_crop_cancel")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = Color.White
                        )
                    }
                    Text(
                        text = stringResource(R.string.photo_import_crop_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Button(
                        onClick = {
                            if (isSaving || rotatedPreview == null) return@Button
                            isSaving = true
                            val normRect = Rect(cropLeft, cropTop, cropRight, cropBottom)
                            val deg = ((rotationSteps % 4) + 4) % 4 * 90
                            scope.launch {
                                val savedUri = withContext(Dispatchers.IO) {
                                    saveCroppedImage(context, sourceUri, deg, normRect)
                                }
                                isSaving = false
                                if (savedUri != null) {
                                    onApply(savedUri)
                                } else {
                                    onDismiss()
                                }
                            }
                        },
                        enabled = !isLoading && !isSaving && rotatedPreview != null,
                        modifier = Modifier.testTag("photo_crop_apply")
                    ) {
                        Text(stringResource(R.string.photo_import_crop_apply))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading || isSaving -> CircularProgressIndicator(color = primaryColor)
                        rotatedPreview == null -> Text(
                            text = stringResource(R.string.photo_import_crop_load_error),
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        else -> {
                            val imgBitmap = remember(rotatedPreview) { rotatedPreview.asImageBitmap() }
                            var dragMode by remember { mutableStateOf(CropDragMode.NONE) }
                            var imageDrawRect by remember { mutableStateOf(Rect.Zero) }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(rotatedPreview) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val r = imageDrawRect
                                                if (r.width <= 1f || r.height <= 1f) {
                                                    dragMode = CropDragMode.NONE
                                                    return@detectDragGestures
                                                }
                                                val cl = r.left + cropLeft * r.width
                                                val ct = r.top + cropTop * r.height
                                                val cr = r.left + cropRight * r.width
                                                val cb = r.top + cropBottom * r.height
                                                dragMode = when {
                                                    hypot(start.x - cl, start.y - ct) <= touchSlopPx -> CropDragMode.TOP_LEFT
                                                    hypot(start.x - cr, start.y - ct) <= touchSlopPx -> CropDragMode.TOP_RIGHT
                                                    hypot(start.x - cl, start.y - cb) <= touchSlopPx -> CropDragMode.BOTTOM_LEFT
                                                    hypot(start.x - cr, start.y - cb) <= touchSlopPx -> CropDragMode.BOTTOM_RIGHT
                                                    start.x in cl..cr && start.y in ct..cb -> CropDragMode.MOVE
                                                    else -> CropDragMode.NONE
                                                }
                                            },
                                            onDragEnd = { dragMode = CropDragMode.NONE },
                                            onDragCancel = { dragMode = CropDragMode.NONE },
                                            onDrag = { change, dragAmount ->
                                                val r = imageDrawRect
                                                if (dragMode == CropDragMode.NONE || r.width <= 1f || r.height <= 1f) {
                                                    return@detectDragGestures
                                                }
                                                change.consume()
                                                val dx = dragAmount.x / r.width
                                                val dy = dragAmount.y / r.height
                                                when (dragMode) {
                                                    CropDragMode.TOP_LEFT -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - MIN_CROP_FRACTION)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - MIN_CROP_FRACTION)
                                                    }
                                                    CropDragMode.TOP_RIGHT -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + MIN_CROP_FRACTION, 1f)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - MIN_CROP_FRACTION)
                                                    }
                                                    CropDragMode.BOTTOM_LEFT -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - MIN_CROP_FRACTION)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + MIN_CROP_FRACTION, 1f)
                                                    }
                                                    CropDragMode.BOTTOM_RIGHT -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + MIN_CROP_FRACTION, 1f)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + MIN_CROP_FRACTION, 1f)
                                                    }
                                                    CropDragMode.MOVE -> {
                                                        val w = cropRight - cropLeft
                                                        val h = cropBottom - cropTop
                                                        val newLeft = (cropLeft + dx).coerceIn(0f, 1f - w)
                                                        val newTop = (cropTop + dy).coerceIn(0f, 1f - h)
                                                        cropLeft = newLeft
                                                        cropRight = newLeft + w
                                                        cropTop = newTop
                                                        cropBottom = newTop + h
                                                    }
                                                    CropDragMode.NONE -> Unit
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val fitScale = min(
                                    size.width / imgBitmap.width.toFloat(),
                                    size.height / imgBitmap.height.toFloat()
                                )
                                val drawW = imgBitmap.width * fitScale
                                val drawH = imgBitmap.height * fitScale
                                val offsetX = (size.width - drawW) / 2f
                                val offsetY = (size.height - drawH) / 2f
                                imageDrawRect = Rect(offsetX, offsetY, offsetX + drawW, offsetY + drawH)

                                drawImage(
                                    image = imgBitmap,
                                    dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                                )

                                val cl = offsetX + cropLeft * drawW
                                val ct = offsetY + cropTop * drawH
                                val cr = offsetX + cropRight * drawW
                                val cb = offsetY + cropBottom * drawH
                                val cw = (cr - cl).coerceAtLeast(1f)
                                val ch = (cb - ct).coerceAtLeast(1f)

                                // Dim outside the selected crop box.
                                if (ct > offsetY) {
                                    drawRect(scrimColor, Offset(offsetX, offsetY), Size(drawW, ct - offsetY))
                                }
                                if (cb < offsetY + drawH) {
                                    drawRect(scrimColor, Offset(offsetX, cb), Size(drawW, offsetY + drawH - cb))
                                }
                                if (cl > offsetX) {
                                    drawRect(scrimColor, Offset(offsetX, ct), Size(cl - offsetX, ch))
                                }
                                if (cr < offsetX + drawW) {
                                    drawRect(scrimColor, Offset(cr, ct), Size(offsetX + drawW - cr, ch))
                                }

                                // Rule-of-thirds guides.
                                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                for (i in 1..2) {
                                    val gx = cl + (cw * i / 3f)
                                    val gy = ct + (ch * i / 3f)
                                    drawLine(Color.White.copy(alpha = 0.45f), Offset(gx, ct), Offset(gx, cb), gridStrokePx, pathEffect = dash)
                                    drawLine(Color.White.copy(alpha = 0.45f), Offset(cl, gy), Offset(cr, gy), gridStrokePx, pathEffect = dash)
                                }

                                // Outer border.
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(cl, ct),
                                    size = Size(cw, ch),
                                    style = Stroke(width = borderStrokePx)
                                )

                                // Corner L-handles.
                                val hLen = min(handleLenPx, min(cw, ch) / 3f)
                                // Top-left
                                drawLine(primaryColor, Offset(cl, ct), Offset(cl + hLen, ct), handleStrokePx)
                                drawLine(primaryColor, Offset(cl, ct), Offset(cl, ct + hLen), handleStrokePx)
                                // Top-right
                                drawLine(primaryColor, Offset(cr - hLen, ct), Offset(cr, ct), handleStrokePx)
                                drawLine(primaryColor, Offset(cr, ct), Offset(cr, ct + hLen), handleStrokePx)
                                // Bottom-left
                                drawLine(primaryColor, Offset(cl, cb), Offset(cl + hLen, cb), handleStrokePx)
                                drawLine(primaryColor, Offset(cl, cb - hLen), Offset(cl, cb), handleStrokePx)
                                // Bottom-right
                                drawLine(primaryColor, Offset(cr - hLen, cb), Offset(cr, cb), handleStrokePx)
                                drawLine(primaryColor, Offset(cr, cb - hLen), Offset(cr, cb), handleStrokePx)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF151922))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.photo_import_crop_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                rotationSteps = (rotationSteps - 1 + 4) % 4
                                cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                            },
                            enabled = !isLoading && !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("photo_crop_rotate_left")
                        ) {
                            Text(stringResource(R.string.photo_import_crop_rotate_left))
                        }
                        FilledTonalButton(
                            onClick = {
                                rotationSteps = (rotationSteps + 1) % 4
                                cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                            },
                            enabled = !isLoading && !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("photo_crop_rotate_right")
                        ) {
                            Text(stringResource(R.string.photo_import_crop_rotate_right))
                        }
                        TextButton(
                            onClick = {
                                rotationSteps = 0
                                cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                            },
                            enabled = !isLoading && !isSaving,
                            modifier = Modifier.testTag("photo_crop_reset")
                        ) {
                            Text(
                                text = stringResource(R.string.photo_import_crop_reset),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun decodeExifNormalized(context: Context, uri: Uri, maxSidePx: Int): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val rotation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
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

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return null

    var sampleSize = 1
    while (longest / sampleSize > maxSidePx * 2) sampleSize *= 2

    val opts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return null
    if (rotation != 0) {
        val rotated = rotateBitmap(bitmap, rotation)
        if (rotated !== bitmap) bitmap.recycle()
        bitmap = rotated
    }
    val curLongest = maxOf(bitmap.width, bitmap.height)
    if (curLongest > maxSidePx) {
        val scale = maxSidePx.toFloat() / curLongest.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).roundToInt().coerceAtLeast(1),
            (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        bitmap = scaled
    }
    bitmap
}.onFailure {
    Log.e("ImageCropRotateDialog", "Failed decoding image for crop", it)
}.getOrNull()

private fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun saveCroppedImage(
    context: Context,
    sourceUri: Uri,
    extraRotationDegrees: Int,
    normalizedCrop: Rect
): Uri? = runCatching {
    val full = decodeExifNormalized(context, sourceUri, SAVE_MAX_SIDE_PX) ?: return null
    val rotated = if (extraRotationDegrees != 0) {
        rotateBitmap(full, extraRotationDegrees).also { if (it !== full) full.recycle() }
    } else {
        full
    }
    try {
        val x = (normalizedCrop.left * rotated.width).roundToInt().coerceIn(0, rotated.width - 1)
        val y = (normalizedCrop.top * rotated.height).roundToInt().coerceIn(0, rotated.height - 1)
        val right = (normalizedCrop.right * rotated.width).roundToInt().coerceIn(x + 1, rotated.width)
        val bottom = (normalizedCrop.bottom * rotated.height).roundToInt().coerceIn(y + 1, rotated.height)
        val cropped = Bitmap.createBitmap(rotated, x, y, right - x, bottom - y)
        try {
            val dir = File(context.cacheDir, CROP_CACHE_DIR).apply { mkdirs() }
            val file = File(dir, "crop_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                cropped.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Uri.fromFile(file)
        } finally {
            if (cropped !== rotated && !cropped.isRecycled) cropped.recycle()
        }
    } finally {
        if (!rotated.isRecycled) rotated.recycle()
    }
}.onFailure {
    Log.e("ImageCropRotateDialog", "Failed saving cropped image", it)
}.getOrNull()
