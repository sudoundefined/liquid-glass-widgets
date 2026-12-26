package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

enum class WeatherGlyph {
    CLEAR_DAY, CLEAR_NIGHT, PARTLY_CLOUDY_DAY, PARTLY_CLOUDY_NIGHT,
    CLOUDY, DRIZZLE, RAIN, STORM, SNOW, FOG, UNKNOWN
}

/**
 * Draws SF-Symbols-inspired luminous glass weather glyphs directly on Canvas.
 */
object AppleStyleIconSet {

    fun wmoCodeToGlyph(code: Int?, isDay: Boolean?): WeatherGlyph = when (code) {
        0 -> when (isDay) { true -> WeatherGlyph.CLEAR_DAY; false -> WeatherGlyph.CLEAR_NIGHT; null -> WeatherGlyph.UNKNOWN }
        1, 2 -> when (isDay) { true -> WeatherGlyph.PARTLY_CLOUDY_DAY; false -> WeatherGlyph.PARTLY_CLOUDY_NIGHT; null -> WeatherGlyph.UNKNOWN }
        3 -> WeatherGlyph.CLOUDY
        45, 48 -> WeatherGlyph.FOG
        51, 53, 55, 56, 57 -> WeatherGlyph.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherGlyph.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherGlyph.SNOW
        95, 96, 99 -> WeatherGlyph.STORM
        else -> WeatherGlyph.UNKNOWN
    }

    fun wmoCodeToLabel(code: Int?): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61 -> "Light Rain"
        63 -> "Rain"
        65 -> "Heavy Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Unavailable"
    }

    fun renderWeatherGlyph(glyph: WeatherGlyph, sizePx: Int = 96): Bitmap {
        val s = sizePx.coerceIn(48, 220)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        when (glyph) {
            WeatherGlyph.UNKNOWN -> Unit
            WeatherGlyph.CLEAR_DAY -> drawSun(canvas, s * 0.5f, s * 0.5f, s * 0.24f, drawRays = true)
            WeatherGlyph.CLEAR_NIGHT -> drawCrescent(canvas, s * 0.52f, s * 0.48f, s * 0.28f)
            WeatherGlyph.PARTLY_CLOUDY_DAY -> {
                drawSun(canvas, s * 0.62f, s * 0.36f, s * 0.19f, drawRays = true)
                drawCloud(canvas, s * 0.44f, s * 0.60f, s * 0.62f, s * 0.34f)
            }
            WeatherGlyph.PARTLY_CLOUDY_NIGHT -> {
                drawCrescent(canvas, s * 0.64f, s * 0.34f, s * 0.20f)
                drawCloud(canvas, s * 0.44f, s * 0.60f, s * 0.62f, s * 0.34f)
            }
            WeatherGlyph.CLOUDY -> {
                drawCloud(canvas, s * 0.52f, s * 0.54f, s * 0.72f, s * 0.40f)
            }
            WeatherGlyph.FOG -> {
                drawCloud(canvas, s * 0.52f, s * 0.42f, s * 0.64f, s * 0.34f)
                val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(190, 226, 236, 250)
                    strokeWidth = s * 0.055f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(s * 0.22f, s * 0.70f, s * 0.78f, s * 0.70f, fogPaint)
                canvas.drawLine(s * 0.30f, s * 0.82f, s * 0.72f, s * 0.82f, fogPaint)
            }
            WeatherGlyph.DRIZZLE -> {
                drawCloud(canvas, s * 0.50f, s * 0.42f, s * 0.68f, s * 0.36f)
                drawDrops(canvas, s, count = 3, heavy = false)
            }
            WeatherGlyph.RAIN -> {
                drawCloud(canvas, s * 0.50f, s * 0.40f, s * 0.70f, s * 0.37f)
                drawDrops(canvas, s, count = 4, heavy = true)
            }
            WeatherGlyph.SNOW -> {
                drawCloud(canvas, s * 0.50f, s * 0.40f, s * 0.70f, s * 0.36f)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E3F2FD") }
                listOf(0.32f, 0.50f, 0.68f).forEachIndexed { idx, fx ->
                    canvas.drawCircle(s * fx, s * (if (idx == 1) 0.78f else 0.70f), s * 0.048f, p)
                }
            }
            WeatherGlyph.STORM -> {
                drawCloud(canvas, s * 0.50f, s * 0.38f, s * 0.70f, s * 0.36f)
                val bolt = Path().apply {
                    moveTo(s * 0.54f, s * 0.55f)
                    lineTo(s * 0.41f, s * 0.72f)
                    lineTo(s * 0.52f, s * 0.72f)
                    lineTo(s * 0.44f, s * 0.90f)
                    lineTo(s * 0.63f, s * 0.67f)
                    lineTo(s * 0.51f, s * 0.67f)
                    close()
                }
                canvas.drawPath(bolt, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD60A") })
            }
        }
        return bmp
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float, drawRays: Boolean) {
        canvas.drawCircle(cx, cy, r * 1.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 214, 10)
        })
        if (drawRays) {
            val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFD60A")
                strokeWidth = r * 0.22f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45).toDouble())
                val r1 = r * 1.28f
                val r2 = r * 1.62f
                canvas.drawLine(
                    cx + r1 * cos(a).toFloat(), cy + r1 * sin(a).toFloat(),
                    cx + r2 * cos(a).toFloat(), cy + r2 * sin(a).toFloat(), rayPaint
                )
            }
        }
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#FFE66D"), Color.parseColor("#FF9F0A"), Shader.TileMode.CLAMP
            )
        })
    }

    private fun drawCrescent(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val moonPath = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val cutPath = Path().apply { addCircle(cx + r * 0.42f, cy - r * 0.28f, r * 0.85f, Path.Direction.CW) }
        moonPath.op(cutPath, Path.Op.DIFFERENCE)
        canvas.drawPath(moonPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#F4F7FF"), Color.parseColor("#9DB4FF"), Shader.TileMode.CLAMP
            )
        })
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, width: Float, height: Float) {
        val base = RectF(cx - width / 2f, cy - height * 0.1f, cx + width / 2f, cy + height * 0.48f)
        val cloudPath = Path().apply {
            addRoundRect(base, height * 0.34f, height * 0.34f, Path.Direction.CW)
            addCircle(cx - width * 0.16f, cy - height * 0.10f, height * 0.38f, Path.Direction.CW)
            addCircle(cx + width * 0.12f, cy - height * 0.20f, height * 0.46f, Path.Direction.CW)
        }
        canvas.drawPath(cloudPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - height * 0.65f, cx, cy + height * 0.5f,
                Color.argb(248, 255, 255, 255), Color.argb(215, 214, 226, 245), Shader.TileMode.CLAMP
            )
        })
    }

    private fun drawDrops(canvas: Canvas, s: Int, count: Int, heavy: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5AC8FA")
            strokeWidth = s * (if (heavy) 0.055f else 0.042f)
            strokeCap = Paint.Cap.ROUND
        }
        val startX = s * 0.30f
        val step = (s * 0.40f) / (count - 1).coerceAtLeast(1)
        for (i in 0 until count) {
            val x = startX + step * i
            val yTop = s * (if (i % 2 == 0) 0.66f else 0.72f)
            val len = s * (if (heavy) 0.14f else 0.09f)
            canvas.drawLine(x, yTop, x - s * 0.03f, yTop + len, p)
        }
    }
}
