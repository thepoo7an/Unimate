package com.thepoo7an.unimate.data.ai

import kotlin.math.max

/**
 * Removes long horizontal and vertical table border lines from a grayscale/binarized image
 * pixel array (0xFFRRGGBB where dark ink has low luminance < 128).
 *
 * Bordered tables in Iranian university portals (Golestan, Amoozeshyar, Sama) frequently
 * confuse Tesseract's segmentation and merge digits with grid lines. Clearing long straight
 * runs while preserving crossing glyph strokes noticeably improves Persian/digit recall.
 */
object TableLineRemover {

    /**
     * Mutates [pixels] in place, whitening horizontal and vertical grid lines while keeping
     * perpendicular text strokes intact.
     */
    fun removeLines(pixels: IntArray, width: Int, height: Int, darkThreshold: Int = 128) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return

        val minHorizontalRun = max(140, (width * 0.28f).toInt())
        val minVerticalRun = max(100, (height * 0.14f).toInt())

        val total = width * height
        val isDark = BooleanArray(total) { i -> (pixels[i] and 0xFF) < darkThreshold }
        val clearMask = BooleanArray(total)

        // 1. Detect long horizontal lines.
        for (y in 0 until height) {
            val rowOffset = y * width
            var x = 0
            while (x < width) {
                if (!isDark[rowOffset + x]) {
                    x++
                    continue
                }
                val start = x
                while (x < width && isDark[rowOffset + x]) x++
                val len = x - start
                if (len >= minHorizontalRun) {
                    for (px in start until x) {
                        val hasStrokeAbove = y >= 2 && isDark[(y - 2) * width + px]
                        val hasStrokeBelow = y + 2 < height && isDark[(y + 2) * width + px]
                        if (!(hasStrokeAbove && hasStrokeBelow)) {
                            clearMask[rowOffset + px] = true
                        }
                    }
                }
            }
        }

        // 2. Detect long vertical lines.
        for (x in 0 until width) {
            var y = 0
            while (y < height) {
                if (!isDark[y * width + x]) {
                    y++
                    continue
                }
                val start = y
                while (y < height && isDark[y * width + x]) y++
                val len = y - start
                if (len >= minVerticalRun) {
                    for (py in start until y) {
                        val hasStrokeLeft = x >= 2 && isDark[py * width + (x - 2)]
                        val hasStrokeRight = x + 2 < width && isDark[py * width + (x + 2)]
                        if (!(hasStrokeLeft && hasStrokeRight)) {
                            clearMask[py * width + x] = true
                        }
                    }
                }
            }
        }

        val white = 0xFFFFFFFF.toInt()
        for (i in 0 until total) {
            if (clearMask[i]) pixels[i] = white
        }
    }
}
