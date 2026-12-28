package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import com.example.data.OutputFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CompressedImageResult(
    val bytes: ByteArray,
    val previewBitmap: Bitmap,
    val widthPx: Int,
    val heightPx: Int,
    val format: OutputFormat,
    val qualityUsed: Int,
    val originalBytes: Long,
    val originalWidth: Int,
    val originalHeight: Int,
    val withinRange: Boolean,
) {
    val sizeKb: Double get() = bytes.size / 1024.0
    val originalKb: Double get() = originalBytes / 1024.0
}

enum class InkTone(val inkColorInt: Int) {
    BLACK(Color.rgb(15, 23, 42)),      // Crisp jet black ink
    DARK_BLUE(Color.rgb(11, 56, 138)), // Official dark royal blue pen ink
}

object ImageProcessor {

    suspend fun queryFileSizeBytes(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length >= 0) return@withContext afd.length
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0L
                val buf = ByteArray(8192)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    total += read
                }
                total
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun decodeSampledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1800,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val sampleSize = calculateInSampleSize(
                boundsOpts.outWidth,
                boundsOpts.outHeight,
                maxDimension,
                maxDimension,
            )

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@withContext null

            val rotation = readExifRotation(context, uri)
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (rotated != raw) raw.recycle()
                rotated
            } else {
                raw
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val exif = ExifInterface(input)
            when (
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) {
        0f
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val normalized = ((degrees % 360f) + 360f) % 360f
        if (normalized == 0f) return source
        val matrix = Matrix().apply { postRotate(normalized) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Extracts the portion of [source] visible inside the locked aspect ratio crop frame,
     * given user [zoom] (>= 1f) and normalized pan offsets [panXFraction], [panYFraction]
     * in range [-1f, 1f] of the available slack.
     */
    fun cropAndScaleExact(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        zoom: Float = 1f,
        panXFraction: Float = 0f,
        panYFraction: Float = 0f,
        fillWhiteBackground: Boolean = true,
    ): Bitmap {
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val targetRatio = targetWidth.toFloat() / targetHeight.toFloat()
        val srcRatio = srcW / srcH

        // Base cover crop rectangle inside source matching targetRatio
        val baseCropW: Float
        val baseCropH: Float
        if (srcRatio > targetRatio) {
            baseCropH = srcH
            baseCropW = baseCropH * targetRatio
        } else {
            baseCropW = srcW
            baseCropH = baseCropW / targetRatio
        }

        val safeZoom = zoom.coerceIn(1f, 5f)
        val cropW = (baseCropW / safeZoom).coerceIn(1f, srcW)
        val cropH = (baseCropH / safeZoom).coerceIn(1f, srcH)

        val maxShiftX = (srcW - cropW) / 2f
        val maxShiftY = (srcH - cropH) / 2f

        val centerX = srcW / 2f - panXFraction.coerceIn(-1f, 1f) * maxShiftX
        val centerY = srcH / 2f - panYFraction.coerceIn(-1f, 1f) * maxShiftY

        val left = (centerX - cropW / 2f).coerceIn(0f, srcW - cropW)
        val top = (centerY - cropH / 2f).coerceIn(0f, srcH - cropH)

        val srcRect = Rect(
            left.roundToInt().coerceIn(0, source.width - 1),
            top.roundToInt().coerceIn(0, source.height - 1),
            (left + cropW).roundToInt().coerceIn(1, source.width),
            (top + cropH).roundToInt().coerceIn(1, source.height),
        )

        // Extract crop first
        val cropped = Bitmap.createBitmap(
            source,
            srcRect.left,
            srcRect.top,
            (srcRect.width()).coerceAtLeast(1),
            (srcRect.height()).coerceAtLeast(1),
        )

        // Progressive halving downscale for razor-sharp faces & signature strokes
        val scaled = progressiveScale(cropped, targetWidth, targetHeight)
        if (scaled != cropped && cropped != source) cropped.recycle()

        if (!fillWhiteBackground) return scaled

        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(scaled, null, RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat()), paint)
        if (scaled != source) scaled.recycle()
        return output
    }

    fun progressiveScale(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        var current = source
        var curW = current.width
        var curH = current.height

        while (curW / 2 >= targetWidth && curH / 2 >= targetHeight) {
            curW = (curW / 2).coerceAtLeast(targetWidth)
            curH = (curH / 2).coerceAtLeast(targetHeight)
            val next = Bitmap.createScaledBitmap(current, curW, curH, true)
            if (current != source) current.recycle()
            current = next
        }

        if (current.width != targetWidth || current.height != targetHeight) {
            val finalBmp = Bitmap.createScaledBitmap(current, targetWidth, targetHeight, true)
            if (current != source) current.recycle()
            current = finalBmp
        }
        return current
    }

    /**
     * Exact-KB Auto-Compression Engine:
     * Binary-searches JPEG quality between 10 and 100 so final file size lands
     * inside [minKb, maxKb] aiming near [targetKb].
     */
    suspend fun compressToExactKb(
        bitmap: Bitmap,
        minKb: Int,
        maxKb: Int,
        targetKb: Int,
        format: OutputFormat,
        originalBytes: Long,
        originalWidth: Int,
        originalHeight: Int,
    ): CompressedImageResult = withContext(Dispatchers.Default) {
        val safeMaxBytes = maxKb.coerceAtLeast(1) * 1024
        val safeMinBytes = minKb.coerceAtLeast(0) * 1024
        val safeTargetBytes = targetKb.coerceIn(minKb, maxKb) * 1024

        if (format == OutputFormat.PNG) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            val pngBytes = out.toByteArray()
            val preview = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size) ?: bitmap
            return@withContext CompressedImageResult(
                bytes = pngBytes,
                previewBitmap = preview,
                widthPx = bitmap.width,
                heightPx = bitmap.height,
                format = OutputFormat.PNG,
                qualityUsed = 100,
                originalBytes = originalBytes,
                originalWidth = originalWidth,
                originalHeight = originalHeight,
                withinRange = pngBytes.size <= safeMaxBytes,
            )
        }

        // Helper to encode bitmap at given quality
        fun encodeJpeg(q: Int): ByteArray {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q.coerceIn(10, 100), out)
            return out.toByteArray()
        }

        // Binary search 10..100 for highest quality <= safeTargetBytes
        var low = 10
        var high = 100
        var bestBytes: ByteArray? = null
        var bestQuality = 85

        while (low <= high) {
            val mid = (low + high) / 2
            val candidate = encodeJpeg(mid)
            if (candidate.size <= safeMaxBytes) {
                bestBytes = candidate
                bestQuality = mid
                // Push upward while trying to stay close to targetKb
                if (candidate.size < safeTargetBytes) {
                    low = mid + 1
                } else {
                    break
                }
            } else {
                high = mid - 1
            }
        }

        // If target stopped slightly below minKb, step up gently without crossing maxKb
        if (bestBytes != null && bestBytes.size < safeMinBytes && bestQuality < 100) {
            var q = bestQuality + 2
            while (q <= 100) {
                val up = encodeJpeg(q)
                if (up.size <= safeMaxBytes) {
                    bestBytes = up
                    bestQuality = q
                    if (up.size >= safeTargetBytes) break
                } else {
                    break
                }
                q += 2
            }
        }

        val finalBytes = bestBytes ?: encodeJpeg(10).also { bestQuality = 10 }
        val preview = BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size) ?: bitmap
        val inRange = finalBytes.size in safeMinBytes..safeMaxBytes ||
            (minKb <= 5 && finalBytes.size <= safeMaxBytes)

        CompressedImageResult(
            bytes = finalBytes,
            previewBitmap = preview,
            widthPx = bitmap.width,
            heightPx = bitmap.height,
            format = OutputFormat.JPG,
            qualityUsed = bestQuality,
            originalBytes = originalBytes,
            originalWidth = originalWidth,
            originalHeight = originalHeight,
            withinRange = inRange,
        )
    }

    /**
     * Smart Signature Cleaner:
     * Uses Android ColorMatrix grayscale pass followed by adaptive background-normalized
     * contrast thresholding so shadowed/gray paper becomes pure #FFFFFF while keeping
     * ink sharp black or dark blue.
     */
    suspend fun cleanSignature(
        source: Bitmap,
        threshold: Float, // 0f..1f (higher = darker/thicker ink retained)
        whitenessBoost: Float, // 0f..1f (higher = purer white background removal)
        inkTone: InkTone,
    ): Bitmap = withContext(Dispatchers.Default) {
        // First apply Android ColorMatrix grayscale + mild contrast pre-conditioning
        val w = source.width
        val h = source.height
        val grayBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(grayBmp)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val pixels = IntArray(w * h)
        grayBmp.getPixels(pixels, 0, w, 0, 0, w, h)

        // Compute fast local luminance histogram to estimate paper brightness (85th percentile)
        val hist = IntArray(256)
        val step = max(1, (w * h) / 40000)
        var sampled = 0
        var idx = 0
        while (idx < pixels.size) {
            val lum = Color.red(pixels[idx])
            hist[lum]++
            sampled++
            idx += step
        }

        val targetPct = (sampled * 0.85f).toInt()
        var acc = 0
        var paperWhite = 220
        for (level in 0..255) {
            acc += hist[level]
            if (acc >= targetPct) {
                paperWhite = level.coerceIn(110, 255)
                break
            }
        }

        // Normalize ink threshold relative to estimated paper white so even dim photos clean nicely
        val whiteCutoff = (paperWhite * (0.95f - whitenessBoost * 0.34f)).coerceIn(75f, 245f)
        val inkSolidPoint = (whiteCutoff - (25f + (1f - threshold) * 85f)).coerceIn(10f, whiteCutoff - 8f)
        val softBand = (whiteCutoff - inkSolidPoint).coerceAtLeast(8f)

        val inkR = Color.red(inkTone.inkColorInt)
        val inkG = Color.green(inkTone.inkColorInt)
        val inkB = Color.blue(inkTone.inkColorInt)

        // Darkness amplification multiplier from threshold slider
        val darknessGain = 0.7f + threshold * 0.65f

        for (i in pixels.indices) {
            val lum = Color.red(pixels[i]).toFloat()
            val norm = ((lum - inkSolidPoint) / softBand).coerceIn(0f, 1f)
            if (norm >= 0.92f) {
                // Pure white paper background (#FFFFFF)
                pixels[i] = Color.WHITE
            } else {
                // Blend smoothly from crisp ink color to pure white for anti-aliased strokes
                val inkStrength = (1f - norm).let { s -> (s * darknessGain).coerceIn(0f, 1f) }
                val outR = (255f - (255f - inkR) * inkStrength).roundToInt().coerceIn(0, 255)
                val outG = (255f - (255f - inkG) * inkStrength).roundToInt().coerceIn(0, 255)
                val outB = (255f - (255f - inkB) * inkStrength).roundToInt().coerceIn(0, 255)
                pixels[i] = Color.rgb(outR, outG, outB)
            }
        }

        val cleaned = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cleaned.setPixels(pixels, 0, w, 0, 0, w, h)
        grayBmp.recycle()
        cleaned
    }

    /**
     * Fit an arbitrary image (e.g., cleaned signature) onto a pure white canvas of exact target size
     * while preserving aspect ratio (no stretching) with generous breathing padding.
     */
    fun fitOnWhiteCanvas(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        paddingFraction: Float = 0.06f,
    ): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val padX = targetWidth * paddingFraction
        val padY = targetHeight * paddingFraction
        val availW = (targetWidth - padX * 2f).coerceAtLeast(1f)
        val availH = (targetHeight - padY * 2f).coerceAtLeast(1f)

        val scale = min(availW / source.width, availH / source.height)
        val drawW = source.width * scale
        val drawH = source.height * scale
        val left = (targetWidth - drawW) / 2f
        val top = (targetHeight - drawH) / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), paint)
        return output
    }
}
