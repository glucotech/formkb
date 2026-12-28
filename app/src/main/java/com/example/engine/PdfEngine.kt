package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

data class PdfBuildResult(
    val bytes: ByteArray,
    val pageCount: Int,
    val targetKb: Int,
    val qualityUsed: Int,
    val maxPagePx: Int,
    val withinLimit: Boolean,
) {
    val sizeKb: Double get() = bytes.size / 1024.0
}

object PdfEngine {

    /**
     * Combines multiple document images into a single PDF using Android's native PdfDocument API,
     * automatically scaling down and compressing page bitmaps to meet [targetMaxKb] (e.g., 100/200/500 KB).
     */
    suspend fun buildCompressedPdf(
        context: Context,
        imageUris: List<Uri>,
        targetMaxKb: Int,
    ): PdfBuildResult? = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext null

        val sourceBitmaps = imageUris.mapNotNull { uri ->
            ImageProcessor.decodeSampledBitmap(context, uri, maxDimension = 1600)
        }
        if (sourceBitmaps.isEmpty()) return@withContext null

        val maxBytes = targetMaxKb * 1024

        // Candidate (maxImageDimensionPx, jpegQuality) profiles from crispest to most compact
        val profiles = listOf(
            1400 to 82,
            1240 to 72,
            1100 to 62,
            960 to 54,
            840 to 46,
            740 to 38,
            640 to 32,
            560 to 26,
            480 to 22,
            420 to 18,
            360 to 15,
            300 to 12,
        )

        var chosenBytes: ByteArray? = null
        var chosenQuality = 50
        var chosenMaxPx = 960

        for ((maxPx, quality) in profiles) {
            val pdfBytes = renderPdfBytes(sourceBitmaps, maxPx, quality)
            chosenBytes = pdfBytes
            chosenQuality = quality
            chosenMaxPx = maxPx
            if (pdfBytes.size <= maxBytes) {
                break
            }
        }

        sourceBitmaps.forEach { if (!it.isRecycled) it.recycle() }

        val finalBytes = chosenBytes ?: return@withContext null
        PdfBuildResult(
            bytes = finalBytes,
            pageCount = imageUris.size,
            targetKb = targetMaxKb,
            qualityUsed = chosenQuality,
            maxPagePx = chosenMaxPx,
            withinLimit = finalBytes.size <= maxBytes,
        )
    }

    private fun renderPdfBytes(
        bitmaps: List<Bitmap>,
        maxPageDimPx: Int,
        jpegQuality: Int,
    ): ByteArray {
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Standard A4 point dimensions (72 dpi points: 595 x 842)
        val a4Width = 595
        val a4Height = 842
        val margin = 20f

        bitmaps.forEachIndexed { index, source ->
            val isLandscape = source.width > source.height * 1.15f
            val pageW = if (isLandscape) a4Height else a4Width
            val pageH = if (isLandscape) a4Width else a4Height

            // Downscale & JPEG-compress embedded bitmap to control final PDF byte size
            val ratio = min(
                1f,
                min(
                    maxPageDimPx.toFloat() / source.width,
                    maxPageDimPx.toFloat() / source.height,
                ),
            )
            val scaledW = (source.width * ratio).roundToInt().coerceAtLeast(120)
            val scaledH = (source.height * ratio).roundToInt().coerceAtLeast(120)
            val scaled = if (ratio < 0.99f) {
                ImageProcessor.progressiveScale(source, scaledW, scaledH)
            } else {
                source
            }

            val jpgStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(10, 95), jpgStream)
            val jpgBytes = jpgStream.toByteArray()
            val decoded = BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size) ?: scaled

            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pageW - margin * 2f
            val availH = pageH - margin * 2f
            val fitScale = min(availW / decoded.width, availH / decoded.height)
            val drawW = decoded.width * fitScale
            val drawH = decoded.height * fitScale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f

            canvas.drawBitmap(decoded, null, RectF(left, top, left + drawW, top + drawH), paint)
            document.finishPage(page)

            if (decoded != scaled && decoded != source) decoded.recycle()
            if (scaled != source) scaled.recycle()
        }

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }
}
