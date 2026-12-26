package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom Canvas renderer for Apple-inspired rings, solar arc, weather temperature
 * range bars, horizontal progress capsules, and glass analog dial bezel.
 */
object CanvasGaugeRenderer {

    fun renderRing(
        sizePx: Int,
        progress: Float,
        centerLabel: String,
        subLabel: String = "",
        accentStart: Int,
        accentEnd: Int,
        palette: GlassPalette,
        strokeFraction: Float = 0.105f,
        filledCore: Boolean = false
    ): Bitmap {
        val safe = sizePx.coerceIn(72, 320)
        val bmp = Bitmap.createBitmap(safe, safe, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = safe * strokeFraction
        val pad = stroke * 0.72f
        val oval = RectF(pad, pad, safe - pad, safe - pad)

        // Optional optical inner core (HTML .metric-ring .ring-core)
        if (filledCore) {
            val coreR = (safe - stroke * 2.2f) / 2f
            if (coreR > 8f) {
                val coreTop = if (palette.isDark) Color.parseColor("#264B68") else Color.parseColor("#EBF5FC")
                val coreBot = if (palette.isDark) Color.parseColor("#182E4C") else Color.parseColor("#D4E7F4")
                canvas.drawCircle(
                    safe / 2f, safe / 2f, coreR,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, safe.toFloat(), safe.toFloat(),
                            coreTop, coreBot, Shader.TileMode.CLAMP
                        )
                    }
                )
                canvas.drawCircle(
                    safe / 2f, safe / 2f, coreR,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.5f
                        color = GlassPaletteResolver.withAlpha(Color.WHITE, if (palette.isDark) 0.22f else 0.55f)
                    }
                )
            }
        }

        // Track trough
        canvas.drawArc(
            oval, 0f, 360f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = palette.trackColor
            }
        )

        // Progress arc
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.005f) {
            val sweep = clamped * 360f
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    0f, 0f, safe.toFloat(), safe.toFloat(),
                    accentStart, accentEnd, Shader.TileMode.CLAMP
                )
            }
            canvas.drawArc(oval, -90f, sweep, false, arcPaint)

            // Specular glowing dot at endpoint
            val angleRad = Math.toRadians((-90f + sweep).toDouble())
            val rx = oval.width() / 2f
            val cx = oval.centerX() + rx * cos(angleRad).toFloat()
            val cy = oval.centerY() + rx * sin(angleRad).toFloat()
            canvas.drawCircle(
                cx, cy, stroke * 0.24f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(218, 255, 255, 255)
                }
            )
        }

        // Center text
        val hasSub = subLabel.isNotBlank()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textAlign = Paint.Align.CENTER
            textSize = safe * (if (centerLabel.length <= 3) 0.26f else if (centerLabel.length <= 5) 0.20f else 0.16f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        val baseline = safe / 2f - (textPaint.descent() + textPaint.ascent()) / 2f - (if (hasSub) safe * 0.06f else 0f)
        canvas.drawText(centerLabel, safe / 2f, baseline, textPaint)

        if (hasSub) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (filledCore && palette.isDark) Color.parseColor("#B9DCDC") else palette.secondaryText
                textAlign = Paint.Align.CENTER
                textSize = safe * 0.105f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            }
            canvas.drawText(subLabel, safe / 2f, safe * 0.69f, subPaint)
        }

        return bmp
    }

    fun renderSunArc(
        widthPx: Int,
        heightPx: Int,
        solarProgress: Float,
        isDaytime: Boolean,
        palette: GlassPalette
    ): Bitmap {
        val w = widthPx.coerceIn(140, 520)
        val h = heightPx.coerceIn(68, 240)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padX = w * 0.08f
        val horizonY = h * 0.66f
        val peakY = h * 0.14f
        val arcSpan = w - padX * 2f

        // Dashed horizon line
        canvas.drawLine(
            padX * 0.6f, horizonY, w - padX * 0.6f, horizonY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.trackColor
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }
        )

        // Full sinusoidal/parabolic track
        val fullPath = Path()
        val steps = 48
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = padX + arcSpan * t
            val y = horizonY - (horizonY - peakY) * sin(Math.PI * t).toFloat()
            if (i == 0) fullPath.moveTo(x, y) else fullPath.lineTo(x, y)
        }
        canvas.drawPath(
            fullPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = h * 0.045f
                color = palette.trackColor
                strokeCap = Paint.Cap.ROUND
            }
        )

        // Elapsed warm solar glow path
        val p = solarProgress.coerceIn(0f, 1f)
        if (p > 0.01f) {
            val elapsedPath = Path()
            val eSteps = (steps * p).toInt().coerceAtLeast(2)
            for (i in 0..eSteps) {
                val t = (i.toFloat() / steps).coerceAtMost(p)
                val x = padX + arcSpan * t
                val y = horizonY - (horizonY - peakY) * sin(Math.PI * t).toFloat()
                if (i == 0) elapsedPath.moveTo(x, y) else elapsedPath.lineTo(x, y)
            }
            val startCol = if (isDaytime) Color.parseColor("#FFD60A") else Color.parseColor("#5E5CE6")
            val endCol = if (isDaytime) Color.parseColor("#FF9F0A") else Color.parseColor("#5AC8FA")
            canvas.drawPath(
                elapsedPath,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = h * 0.055f
                    strokeCap = Paint.Cap.ROUND
                    shader = LinearGradient(padX, horizonY, w - padX, peakY, startCol, endCol, Shader.TileMode.CLAMP)
                }
            )
        }

        // Glowing sun/moon orb
        val orbX = padX + arcSpan * p
        val orbY = horizonY - (horizonY - peakY) * sin(Math.PI * p).toFloat()
        val orbR = h * 0.085f
        val glowColor = if (isDaytime) Color.parseColor("#FFD60A") else Color.parseColor("#8E9EFF")
        canvas.drawCircle(
            orbX, orbY, orbR * 2.2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GlassPaletteResolver.withAlpha(glowColor, 0.28f)
            }
        )
        canvas.drawCircle(
            orbX, orbY, orbR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )

        return bmp
    }

    fun renderTempRangeBar(
        widthPx: Int,
        heightPx: Int,
        globalMin: Float,
        globalMax: Float,
        dayMin: Float,
        dayMax: Float,
        currentTemp: Float?,
        palette: GlassPalette
    ): Bitmap {
        val w = widthPx.coerceIn(80, 360)
        val h = heightPx.coerceIn(14, 36)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val barH = h * 0.56f
        val top = (h - barH) / 2f
        val r = barH / 2f

        // Track
        canvas.drawRoundRect(
            RectF(0f, top, w.toFloat(), top + barH), r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.trackColor }
        )

        val span = (globalMax - globalMin).coerceAtLeast(1f)
        val startFrac = ((dayMin - globalMin) / span).coerceIn(0f, 1f)
        val endFrac = ((dayMax - globalMin) / span).coerceIn(startFrac + 0.06f, 1f)

        val fillRect = RectF(w * startFrac, top, w * endFrac, top + barH)
        canvas.drawRoundRect(
            fillRect, r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    intArrayOf(
                        Color.parseColor("#5AC8FA"),
                        Color.parseColor("#30D158"),
                        Color.parseColor("#FFD60A"),
                        Color.parseColor("#FF9F0A"),
                        Color.parseColor("#FF453A")
                    ),
                    floatArrayOf(0f, 0.28f, 0.56f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Optional current temperature indicator dot
        if (currentTemp != null) {
            val dotFrac = ((currentTemp - globalMin) / span).coerceIn(0.04f, 0.96f)
            val cx = w * dotFrac
            val cy = h / 2f
            canvas.drawCircle(cx, cy, h * 0.44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 0, 0, 0)
            })
            canvas.drawCircle(cx, cy, h * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            })
        }

        return bmp
    }

    fun renderHorizontalBar(
        widthPx: Int,
        heightPx: Int,
        progress: Float,
        accentStart: Int,
        accentEnd: Int,
        palette: GlassPalette
    ): Bitmap {
        val w = widthPx.coerceIn(80, 460)
        val h = heightPx.coerceIn(10, 32)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val r = h / 2f
        canvas.drawRoundRect(
            RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.trackColor }
        )
        val fillW = (w * progress.coerceIn(0f, 1f)).coerceAtLeast(h.toFloat())
        canvas.drawRoundRect(
            RectF(0f, 0f, fillW, h.toFloat()), r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, fillW, 0f, accentStart, accentEnd, Shader.TileMode.CLAMP)
            }
        )
        return bmp
    }

    fun renderAnalogClockDial(sizePx: Int, palette: GlassPalette): Bitmap {
        val s = sizePx.coerceIn(140, 420)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val outerR = s * 0.44f

        // Inner circular glass dial ring (HTML .analog-dial)
        canvas.drawCircle(
            cx, cy, outerR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (palette.isDark) Color.argb(82, 22, 81, 105) else Color.argb(26, 255, 255, 255)
            }
        )
        canvas.drawCircle(
            cx, cy, outerR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = s * 0.014f
                color = palette.rimBright
            }
        )

        // 60 precision tick marks
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val isCardinal = i % 15 == 0
            val angle = Math.toRadians((i * 6 - 90).toDouble())
            val len = if (isCardinal) s * 0.075f else if (isHour) s * 0.052f else s * 0.022f
            val r1 = outerR - s * 0.026f
            val r2 = r1 - len
            canvas.drawLine(
                cx + r1 * cos(angle).toFloat(),
                cy + r1 * sin(angle).toFloat(),
                cx + r2 * cos(angle).toFloat(),
                cy + r2 * sin(angle).toFloat(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = if (isCardinal) s * 0.022f else if (isHour) s * 0.014f else s * 0.007f
                    color = when {
                        isCardinal -> palette.primaryText
                        isHour -> palette.secondaryText
                        else -> palette.tertiaryText
                    }
                }
            )
        }

        // Cardinal numerals
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textAlign = Paint.Align.CENTER
            textSize = s * 0.088f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
        }
        val numR = outerR * 0.64f
        val labels = listOf("12" to -90.0, "3" to 0.0, "6" to 90.0, "9" to 180.0)
        val halfH = (numPaint.descent() + numPaint.ascent()) / 2f
        labels.forEach { (txt, deg) ->
            val rad = Math.toRadians(deg)
            canvas.drawText(
                txt,
                cx + numR * cos(rad).toFloat(),
                cy + numR * sin(rad).toFloat() - halfH,
                numPaint
            )
        }
        return bmp
    }

    /**
     * 6-band India/US AQI gradient scale bar with white marker indicator (HTML .aqi-scale).
     */
    fun renderAqiScaleBar(
        widthPx: Int,
        heightPx: Int,
        aqi: Int,
        palette: GlassPalette
    ): Bitmap {
        val w = widthPx.coerceIn(100, 460)
        val h = heightPx.coerceIn(16, 40)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val barH = h * 0.42f
        val top = (h - barH) / 2f
        val r = barH / 2f

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(
                    Color.parseColor("#6EE4B1"), // Good
                    Color.parseColor("#B8E890"), // Satisfactory
                    Color.parseColor("#FFD371"), // Moderate
                    Color.parseColor("#F4AC72"), // Poor
                    Color.parseColor("#EF8A9E"), // Very Poor
                    Color.parseColor("#C99AFB")  // Severe
                ),
                floatArrayOf(0f, 0.17f, 0.34f, 0.56f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, top, w.toFloat(), top + barH), r, r, barPaint)

        // Marker position (0..300+ AQI mapped across bar)
        val frac = (aqi.coerceIn(0, 300) / 300f).coerceIn(0.03f, 0.97f)
        val mx = w * frac
        val markerW = (w * 0.022f).coerceIn(4f, 8f)
        canvas.drawRoundRect(
            RectF(mx - markerW * 0.8f, top - 4f, mx + markerW * 0.8f, top + barH + 4f),
            markerW, markerW,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(140, 21, 39, 61) }
        )
        canvas.drawRoundRect(
            RectF(mx - markerW * 0.5f, top - 3f, mx + markerW * 0.5f, top + barH + 3f),
            markerW, markerW,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )
        return bmp
    }

    /**
     * Compact rounded vertical bar chart for Steps 7-day trend & Data Usage sparkline (HTML .step-bars / .data-bars).
     */
    fun renderMiniBarChart(
        widthPx: Int,
        heightPx: Int,
        values: List<Float>,
        accentColor: Int,
        palette: GlassPalette
    ): Bitmap {
        val w = widthPx.coerceIn(100, 480)
        val h = heightPx.coerceIn(28, 96)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (values.isEmpty()) return bmp

        val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val gap = (w * 0.022f).coerceIn(4f, 10f)
        val barW = ((w - gap * (values.size - 1)) / values.size).coerceAtLeast(4f)
        val radius = (barW * 0.36f).coerceIn(2f, 8f)

        values.forEachIndexed { idx, v ->
            val frac = (v / maxVal).coerceIn(0.14f, 1f)
            val left = idx * (barW + gap)
            val top = h * (1f - frac)
            val alpha = if (idx % 2 == 0) 0.78f else 0.48f
            canvas.drawRoundRect(
                RectF(left, top, left + barW, h.toFloat()),
                radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = GlassPaletteResolver.withAlpha(accentColor, alpha)
                }
            )
        }
        return bmp
    }

    fun renderClockHand(sizePx: Int, lengthFraction: Float, widthFraction: Float, color: Int): Bitmap {
        val s = sizePx.coerceIn(100, 360)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        canvas.drawLine(
            cx, cy + s * 0.05f, cx, cy - s * lengthFraction,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                strokeWidth = s * widthFraction
                strokeCap = Paint.Cap.ROUND
            }
        )
        canvas.drawCircle(cx, cy, s * 0.028f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        return bmp
    }

    fun renderMoonPhase(sizePx: Int, phaseFraction: Float, palette: GlassPalette): Bitmap {
        val s = sizePx.coerceIn(40, 180)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val r = s * 0.38f
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GlassPaletteResolver.withAlpha(Color.WHITE, if (palette.isDark) 0.16f else 0.35f)
        })
        val lit = (1f - kotlin.math.abs(phaseFraction * 2f - 1f)).coerceIn(0f, 1f)
        val moonPath = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(moonPath)
        val shift = (phaseFraction - 0.5f) * 2f * r * 1.45f
        canvas.drawCircle(cx + shift, cy, r * (0.95f + lit * 0.05f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EBF1FF")
        })
        canvas.restore()
        return bmp
    }

    fun renderQuoteGlyph(sizePx: Int, palette: GlassPalette): Bitmap {
        val s = sizePx.coerceIn(48, 220)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val r = s * 0.42f

        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GlassPaletteResolver.withAlpha(palette.accentColor, if (palette.isDark) 0.16f else 0.12f)
        })
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (s * 0.028f).coerceAtLeast(2f)
            color = GlassPaletteResolver.withAlpha(palette.accentColor, 0.55f)
        })
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textAlign = Paint.Align.CENTER
            textSize = s * 0.54f
            isFakeBoldText = true
        }
        val y = cy - (quotePaint.descent() + quotePaint.ascent()) / 2f + s * 0.06f
        canvas.drawText("“", cx, y, quotePaint)
        return bmp
    }
}
