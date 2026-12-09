package com.studio.sundial.ui.insights

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.studio.sundial.ui.components.formatDurationCompact
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.max

/**
 * Generates high-resolution (1080x1620) editorial Sundial PNG report posters and saves them via
 * scoped MediaStore or a FileProvider URI for zero-permission Play Policy compliant sharing.
 */
object ReportPosterRenderer {

    private const val POSTER_WIDTH = 1080
    private const val POSTER_HEIGHT = 1620

    fun renderReportPoster(report: ReportSnapshot, privacyMasked: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(POSTER_WIDTH, POSTER_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm linen paper background
        canvas.drawColor(Color.parseColor("#FAF6F1"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3ECE4")
            style = Paint.Style.FILL
        }
        val terracottaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
            style = Paint.Style.FILL
        }
        val sagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#476359")
            style = Paint.Style.FILL
        }
        val ochrePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C89D3C")
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DECFC2")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#231914")
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D5B52")
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D5B52")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#231914")
            textSize = 58f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Top editorial accent pill & header
        canvas.drawRoundRect(RectF(72f, 76f, 290f, 128f), 26f, 26f, terracottaPaint)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SUNDIAL STUDIO", 94f, 111f, badgeTextPaint)
        canvas.drawText("${report.period.label} Focus Report", 72f, 206f, titlePaint)
        canvas.drawText(report.periodHeadline, 72f, 254f, subtitlePaint)

        // Two KPI cards side-by-side
        val kpiTop = 304f
        val kpiBottom = 510f
        val leftKpi = RectF(72f, kpiTop, 522f, kpiBottom)
        val rightKpi = RectF(558f, kpiTop, 1008f, kpiBottom)
        canvas.drawRoundRect(leftKpi, 36f, 36f, cardPaint)
        canvas.drawRoundRect(rightKpi, 36f, 36f, cardPaint)

        canvas.drawText("FOCUS TIME", 108f, kpiTop + 58f, labelPaint)
        val focusDisplay = if (privacyMasked) "••h ••m" else formatDurationCompact(report.focusMinutes)
        canvas.drawText(focusDisplay, 108f, kpiTop + 132f, metricPaint)
        canvas.drawText(report.focusDeltaLabel, 108f, kpiTop + 178f, subtitlePaint)

        canvas.drawText("COMPLETED TASKS", 594f, kpiTop + 58f, labelPaint)
        val tasksDisplay = if (privacyMasked) "••" else report.completedTasks.toString()
        canvas.drawText(tasksDisplay, 594f, kpiTop + 132f, metricPaint)
        canvas.drawText(report.tasksDeltaLabel, 594f, kpiTop + 178f, subtitlePaint)

        // Circadian 24-hour strip card
        val circTop = 548f
        val circBottom = 810f
        canvas.drawRoundRect(RectF(72f, circTop, 1008f, circBottom), 36f, 36f, cardPaint)
        canvas.drawText("24-HOUR CIRCADIAN RHYTHM", 108f, circTop + 56f, labelPaint)
        val maxHour = max(1, report.hourlyFocusMinutes.maxOrNull() ?: 1)
        val barAreaLeft = 108f
        val barAreaWidth = 864f
        val barStep = barAreaWidth / 24f
        val barBaseY = circBottom - 62f
        val maxBarH = 110f

        report.hourlyFocusMinutes.forEachIndexed { hour, mins ->
            val x = barAreaLeft + hour * barStep
            val h = if (mins == 0) 6f else (mins.toFloat() / maxHour.toFloat()) * maxBarH
            val barPaint = when (hour) {
                in 6..11 -> ochrePaint
                in 12..18 -> terracottaPaint
                else -> sagePaint
            }
            canvas.drawRoundRect(
                RectF(x + 4f, barBaseY - h, x + barStep - 6f, barBaseY),
                8f,
                8f,
                barPaint
            )
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#85746B")
            textSize = 22f
        }
        canvas.drawText("00:00", 108f, circBottom - 24f, axisPaint)
        canvas.drawText("08:00  Sun", 360f, circBottom - 24f, axisPaint)
        canvas.drawText("16:00", 648f, circBottom - 24f, axisPaint)
        canvas.drawText("24:00  Moon", 844f, circBottom - 24f, axisPaint)

        // Focus distribution card
        val distTop = 848f
        val distBottom = 1190f
        canvas.drawRoundRect(RectF(72f, distTop, 1008f, distBottom), 36f, 36f, cardPaint)
        canvas.drawText("FOCUS TIME DISTRIBUTION", 108f, distTop + 56f, labelPaint)
        val items = report.distributionItems.take(4)
        if (items.isEmpty()) {
            canvas.drawText("Complete a focus sprint to populate project telemetry.", 108f, distTop + 148f, subtitlePaint)
        } else {
            items.forEachIndexed { idx, item ->
                val rowY = distTop + 114f + idx * 66f
                val name = if (privacyMasked) "Private Studio #${idx + 1}" else item.label.take(28)
                val valText = if (privacyMasked) "••%" else "${formatDurationCompact(item.minutes)} (${(item.shareFraction * 100).toInt()}%)"
                canvas.drawText(name, 108f, rowY, subtitlePaint)
                val rightX = 970f - subtitlePaint.measureText(valText)
                canvas.drawText(valText, rightX, rowY, subtitlePaint)

                // Progress bar
                val trackRect = RectF(108f, rowY + 14f, 970f, rowY + 30f)
                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E3D8CE")
                }
                canvas.drawRoundRect(trackRect, 8f, 8f, trackPaint)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = runCatching { Color.parseColor(item.colorHex) }.getOrDefault(Color.parseColor("#B54924"))
                }
                val fillW = (trackRect.width() * item.shareFraction.coerceIn(0.04f, 1f))
                canvas.drawRoundRect(
                    RectF(trackRect.left, trackRect.top, trackRect.left + fillW, trackRect.bottom),
                    8f,
                    8f,
                    fillPaint
                )
            }
        }

        // Lifetime achievement banner
        val lifeTop = 1228f
        val lifeBottom = 1480f
        canvas.drawRoundRect(RectF(72f, lifeTop, 1008f, lifeBottom), 36f, 36f, cardPaint)
        canvas.drawRoundRect(RectF(72f, lifeTop, 1008f, lifeBottom), 36f, 36f, strokePaint)
        canvas.drawText("LIFETIME ACHIEVEMENTS", 108f, lifeTop + 56f, labelPaint)

        val cols = listOf(
            "Focus" to if (privacyMasked) "••h" else formatDurationCompact(report.lifetimeFocusMinutes),
            "Tasks" to if (privacyMasked) "••" else report.lifetimeCompletedTasks.toString(),
            "Pomodoros" to if (privacyMasked) "••" else report.lifetimePomodoros.toString(),
            "Days" to if (privacyMasked) "••" else report.lifetimeFocusDays.toString()
        )
        val colW = 864f / 4f
        val smallMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        cols.forEachIndexed { idx, (caption, value) ->
            val x = 108f + idx * colW
            canvas.drawText(value, x, lifeTop + 148f, smallMetricPaint)
            canvas.drawText(caption, x, lifeTop + 194f, subtitlePaint)
        }

        // Footer timestamp
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm"))
        canvas.drawText("Generated offline by Sundial · $stamp", 72f, 1554f, axisPaint)

        return bitmap
    }

    fun saveReportPosterToMediaStore(
        context: Context,
        report: ReportSnapshot,
        privacyMasked: Boolean
    ): Result<Uri> = runCatching {
        val bitmap = renderReportPoster(report, privacyMasked)
        val filename = "Sundial_Report_${report.period.name}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Sundial")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Unable to open MediaStore stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            bitmap.recycle()
            uri
        } else {
            val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Sundial")
            if (!outDir.exists()) outDir.mkdirs()
            val file = File(outDir, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun createShareableReportUri(
        context: Context,
        report: ReportSnapshot,
        privacyMasked: Boolean
    ): Result<Uri> = runCatching {
        val bitmap = renderReportPoster(report, privacyMasked)
        val shareDir = File(context.cacheDir, "shared_reports")
        if (!shareDir.exists()) shareDir.mkdirs()
        val file = File(shareDir, "sundial_report_${report.period.name.lowercase()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
