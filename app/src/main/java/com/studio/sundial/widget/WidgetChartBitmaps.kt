package com.studio.sundial.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * High-DPI anti-aliased Android Canvas Bitmap renderers for Glance home-screen telemetry widgets.
 */
object WidgetChartBitmaps {

    fun renderFocusBadgeBitmap(sizePx: Int = 144): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBE4D8")
        }
        canvas.drawCircle(cx, cy, sizePx * 0.46f, bgPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.08f
            strokeCap = Paint.Cap.ROUND
        }
        val inset = sizePx * 0.17f
        canvas.drawArc(
            RectF(inset, inset, sizePx - inset, sizePx - inset),
            -90f,
            265f,
            false,
            ringPaint
        )

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9822B")
        }
        canvas.drawCircle(cx, cy, sizePx * 0.16f, sunPaint)

        // Subtle sundial rays
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
            strokeWidth = sizePx * 0.035f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val r1 = sizePx * 0.21f
            val r2 = sizePx * 0.27f
            canvas.drawLine(
                cx + (r1 * cos(angle)).toFloat(),
                cy + (r1 * sin(angle)).toFloat(),
                cx + (r2 * cos(angle)).toFloat(),
                cy + (r2 * sin(angle)).toFloat(),
                rayPaint
            )
        }
        return bitmap
    }

    fun renderMonthlyBarChartBitmap(
        dailyMinutes: List<Int>,
        widthPx: Int = 780,
        heightPx: Int = 220
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val count = dailyMinutes.size.coerceIn(28, 31)
        val maxVal = max(30, dailyMinutes.maxOrNull() ?: 30)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6DDD4")
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A685F")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val padH = 16f
        val chartBottom = heightPx - 36f
        val chartTop = 14f
        val maxBarH = chartBottom - chartTop
        val slotW = (widthPx - padH * 2) / count.toFloat()
        val barW = max(8f, slotW * 0.58f)

        for (i in 0 until count) {
            val mins = dailyMinutes.getOrElse(i) { 0 }
            val left = padH + i * slotW + (slotW - barW) / 2f
            canvas.drawRoundRect(
                RectF(left, chartTop, left + barW, chartBottom),
                5f,
                5f,
                trackPaint
            )
            if (mins > 0) {
                val h = max(10f, (mins.toFloat() / maxVal.toFloat()) * maxBarH)
                canvas.drawRoundRect(
                    RectF(left, chartBottom - h, left + barW, chartBottom),
                    5f,
                    5f,
                    barPaint
                )
            }
            val dayNum = i + 1
            if (dayNum == 1 || dayNum == 10 || dayNum == 20 || dayNum == count) {
                canvas.drawText(dayNum.toString(), left - 2f, heightPx - 8f, labelPaint)
            }
        }
        return bitmap
    }

    fun renderWeeklyStackedChartBitmap(
        days: List<WeeklyStackedDay>,
        widthPx: Int = 560,
        heightPx: Int = 220
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val count = days.size.coerceAtLeast(1)
        val maxTotal = max(30, days.maxOfOrNull { it.totalMinutes } ?: 30)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6DDD4")
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D5B52")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val padH = 18f
        val chartBottom = heightPx - 40f
        val chartTop = 14f
        val maxBarH = chartBottom - chartTop
        val slotW = (widthPx - padH * 2) / count.toFloat()
        val barW = slotW * 0.46f

        days.forEachIndexed { idx, day ->
            val left = padH + idx * slotW + (slotW - barW) / 2f
            canvas.drawRoundRect(
                RectF(left, chartTop, left + barW, chartBottom),
                10f,
                10f,
                trackPaint
            )
            var currentBottom = chartBottom
            day.segments.forEach { seg ->
                val segH = max(8f, (seg.minutes.toFloat() / maxTotal.toFloat()) * maxBarH)
                val segTop = (currentBottom - segH).coerceAtLeast(chartTop)
                val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = runCatching { Color.parseColor(seg.colorHex) }
                        .getOrDefault(Color.parseColor("#B54924"))
                }
                canvas.drawRoundRect(
                    RectF(left, segTop, left + barW, currentBottom),
                    8f,
                    8f,
                    segPaint
                )
                currentBottom = segTop - 3f
            }
            canvas.drawText(day.shortLabel, left + barW / 2f, heightPx - 10f, labelPaint)
        }
        return bitmap
    }

    fun renderCircadianStripBitmap(
        hourlyMinutes: List<Int>,
        widthPx: Int = 780,
        heightPx: Int = 128
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val maxVal = max(15, hourlyMinutes.maxOrNull() ?: 15)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6DDD4")
        }
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B54924")
        }
        val dawnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C89D3C")
        }
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#476359")
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A685F")
            textSize = 21f
        }

        val padH = 12f
        val chartBottom = heightPx - 32f
        val chartTop = 10f
        val maxH = chartBottom - chartTop
        val slotW = (widthPx - padH * 2) / 24f
        val barW = slotW * 0.62f

        for (h in 0 until 24) {
            val mins = hourlyMinutes.getOrElse(h) { 0 }
            val left = padH + h * slotW + (slotW - barW) / 2f
            canvas.drawRoundRect(
                RectF(left, chartTop, left + barW, chartBottom),
                5f,
                5f,
                trackPaint
            )
            if (mins > 0) {
                val barH = max(8f, (mins.toFloat() / maxVal.toFloat()) * maxH)
                val paint = when (h) {
                    in 8..17 -> sunPaint
                    in 5..7, 18, 19 -> dawnPaint
                    else -> moonPaint
                }
                canvas.drawRoundRect(
                    RectF(left, chartBottom - barH, left + barW, chartBottom),
                    5f,
                    5f,
                    paint
                )
            }
        }
        canvas.drawText("00:00", padH, heightPx - 6f, axisPaint)
        canvas.drawText("08:00 ☀", padH + slotW * 7.5f, heightPx - 6f, axisPaint)
        canvas.drawText("16:00", padH + slotW * 15.5f, heightPx - 6f, axisPaint)
        canvas.drawText("24:00 ☽", widthPx - 104f, heightPx - 6f, axisPaint)

        return bitmap
    }
}
