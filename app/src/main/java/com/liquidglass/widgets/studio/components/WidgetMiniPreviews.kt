package com.liquidglass.widgets.studio.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.glass.GlassMaterial
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SunCloudGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Glowing sun circle
        val sunRadius = minOf(w, h) * 0.36f
        val sunCenter = Offset(w * 0.64f, h * 0.36f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFDA94).copy(alpha = 0.45f), Color.Transparent),
                center = sunCenter,
                radius = sunRadius * 1.45f
            ),
            radius = sunRadius * 1.45f,
            center = sunCenter
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFFFF6BA), Color(0xFFFFCA65))),
            radius = sunRadius,
            center = sunCenter
        )
        // Cloud puffs
        val puffBrush = Brush.verticalGradient(listOf(Color(0xFFF8FCFF), Color(0xFFC3D8EE)))
        drawCircle(color = Color(0xFFECF6FF), radius = h * 0.22f, center = Offset(w * 0.34f, h * 0.60f))
        drawCircle(color = Color(0xFFEAF4FF), radius = h * 0.27f, center = Offset(w * 0.54f, h * 0.54f))
        drawRoundRect(
            brush = puffBrush,
            topLeft = Offset(w * 0.08f, h * 0.58f),
            size = Size(w * 0.78f, h * 0.36f),
            cornerRadius = CornerRadius(h * 0.22f, h * 0.22f)
        )
    }
}

@Composable
fun GlassWeatherWidgetPreview(
    modifier: Modifier = Modifier,
    city: String = "BENGALURU",
    tempText: String = "26°",
    conditionText: String = "Partly cloudy · H 28° L 19°",
    compact: Boolean = false,
    cornerRadius: Dp = 23.dp,
    opacityPercent: Int = 28,
    blurDp: Int = 26,
    material: GlassMaterial = GlassMaterial.ADAPTIVE,
    lightBackdrop: Boolean = false
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = if (compact) 14.dp else cornerRadius,
        opacityPercent = opacityPercent,
        blurDp = blurDp,
        material = material,
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(if (compact) 9.dp else 15.dp)
    ) { primaryInk, secondaryInk ->
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = city.uppercase(),
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tempText,
                    fontSize = if (compact) 30.sp else 50.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp,
                    color = primaryInk
                )
                SunCloudGlyph(
                    modifier = Modifier.size(width = if (compact) 36.dp else 56.dp, height = if (compact) 30.dp else 46.dp)
                )
            }
            if (!compact) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = conditionText,
                    fontSize = 12.sp,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Partly cloudy",
                    fontSize = 9.sp,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassClockWidgetPreview(
    modifier: Modifier = Modifier,
    timeText: String = "09:41",
    dateText: String = "WED, 23 DEC",
    compact: Boolean = false,
    cornerRadius: Dp = 23.dp,
    opacityPercent: Int = 28,
    blurDp: Int = 26,
    material: GlassMaterial = GlassMaterial.ADAPTIVE,
    lightBackdrop: Boolean = false
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = if (compact) 14.dp else cornerRadius,
        opacityPercent = opacityPercent,
        blurDp = blurDp,
        material = material,
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(if (compact) 8.dp else 15.dp)
    ) { primaryInk, secondaryInk ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeText,
                fontSize = if (compact) 25.sp else 33.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-1.2).sp,
                color = primaryInk,
                maxLines = 1
            )
            Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
            Text(
                text = dateText,
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = secondaryInk,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlassBatteryRingPreview(
    modifier: Modifier = Modifier,
    percent: Int = 78,
    label: String = "BATTERY",
    compact: Boolean = false,
    cornerRadius: Dp = 23.dp,
    opacityPercent: Int = 28,
    blurDp: Int = 26,
    material: GlassMaterial = GlassMaterial.ADAPTIVE,
    lightBackdrop: Boolean = false
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = if (compact) 14.dp else cornerRadius,
        opacityPercent = opacityPercent,
        blurDp = blurDp,
        material = material,
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(if (compact) 8.dp else 15.dp)
    ) { primaryInk, secondaryInk ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val ringSize = if (compact) 44.dp else 52.dp
            Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = if (compact) 4.dp.toPx() else 5.dp.toPx()
                    drawCircle(
                        color = primaryInk.copy(alpha = 0.16f),
                        style = Stroke(width = strokeW)
                    )
                    drawArc(
                        color = if (lightBackdrop) Color(0xFF236A5A) else Color(0xFFC6F8E5),
                        startAngle = -90f,
                        sweepAngle = (percent.coerceIn(0, 100) / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$percent%",
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryInk
                )
            }
            Text(
                text = label,
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = secondaryInk,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlassMediaWidgetPreview(
    modifier: Modifier = Modifier,
    title: String = "Late night",
    lightBackdrop: Boolean = false
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(13.dp)
    ) { primaryInk, secondaryInk ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFB58CE9), Color(0xFFEF8A87), Color(0xFF31477C))
                        )
                    )
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("NOW PLAYING", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp, color = secondaryInk)
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = primaryInk, maxLines = 1)
                Text("◀   Ⅱ   ▶", fontSize = 11.sp, color = secondaryInk)
            }
        }
    }
}

@Composable
fun AnalogClockMiniPreview(modifier: Modifier = Modifier, lightBackdrop: Boolean = false) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxSize(),
        cornerRadius = 14.dp,
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(6.dp)
    ) { primaryInk, _ ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(66.dp)) {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    color = if (lightBackdrop) Color(0x33172D4A) else Color(0x66456082),
                    radius = r
                )
                drawCircle(
                    color = primaryInk.copy(alpha = 0.55f),
                    radius = r,
                    style = Stroke(width = 1.dp.toPx())
                )
                for (i in 0 until 12) {
                    val ang = (i * 30.0 - 90.0) * PI / 180.0
                    val inner = r * 0.78f
                    val outer = r * 0.90f
                    drawLine(
                        color = primaryInk.copy(alpha = 0.75f),
                        start = Offset(cx + (cos(ang) * inner).toFloat(), cy + (sin(ang) * inner).toFloat()),
                        end = Offset(cx + (cos(ang) * outer).toFloat(), cy + (sin(ang) * outer).toFloat()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // Hour hand (~10 o'clock)
                drawLine(
                    color = primaryInk,
                    start = Offset(cx, cy),
                    end = Offset(cx - r * 0.40f, cy - r * 0.24f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Minute hand (~2 o'clock)
                drawLine(
                    color = if (lightBackdrop) Color(0xFF236A5A) else Color(0xFFB8F3DF),
                    start = Offset(cx, cy),
                    end = Offset(cx + r * 0.52f, cy - r * 0.30f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = primaryInk, radius = 3.dp.toPx(), center = Offset(cx, cy))
            }
        }
    }
}

@Composable
fun WidgetLibraryMiniPreview(
    widgetId: String,
    modifier: Modifier = Modifier,
    lightBackdrop: Boolean = false
) {
    when (widgetId) {
        "analog_clock" -> AnalogClockMiniPreview(lightBackdrop = lightBackdrop, modifier = modifier)
        "digital_pill" -> GlassClockWidgetPreview(compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
        "world_clock" -> LiquidGlassSurface(
            modifier = modifier.fillMaxSize(),
            cornerRadius = 14.dp,
            lightBackdrop = lightBackdrop,
            contentPadding = PaddingValues(8.dp)
        ) { primaryInk, secondaryInk ->
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WorldCell("BLR", "18:10", primaryInk, secondaryInk)
                    WorldCell("LDN", "12:40", primaryInk, secondaryInk)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WorldCell("NYC", "07:40", primaryInk, secondaryInk)
                    WorldCell("TYO", "21:40", primaryInk, secondaryInk)
                }
            }
        }
        "flip_date" -> LiquidGlassSurface(
            modifier = modifier.fillMaxSize(),
            cornerRadius = 14.dp,
            lightBackdrop = lightBackdrop,
            contentPadding = PaddingValues(8.dp)
        ) { primaryInk, secondaryInk ->
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlipTile("09", primaryInk)
                    Text(":", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryInk)
                    FlipTile("41", primaryInk)
                }
                Spacer(Modifier.height(5.dp))
                Text("WED, 23 DEC", fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp, color = secondaryInk)
            }
        }
        "current_weather", "hourly_forecast", "five_day", "sun_moon_arc" ->
            GlassWeatherWidgetPreview(compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
        "uv_aqi" -> MetricGlassPreview("AIR QUALITY", "42", "GOOD", lightBackdrop, modifier)
        "battery_rings" -> GlassBatteryRingPreview(percent = 78, label = "BATTERY", compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
        "storage_gauge" -> GlassBatteryRingPreview(percent = 62, label = "STORAGE", compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
        "ram_monitor" -> GlassBatteryRingPreview(percent = 54, label = "MEMORY", compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
        "quick_toggles" -> LiquidGlassSurface(
            modifier = modifier.fillMaxSize(),
            cornerRadius = 14.dp,
            lightBackdrop = lightBackdrop,
            contentPadding = PaddingValues(10.dp)
        ) { primaryInk, _ ->
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("✦", "☾", "◎", "↻").forEach { sym ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(primaryInk.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sym, fontSize = 11.sp, color = primaryInk)
                    }
                }
            }
        }
        "step_counter" -> MetricGlassPreview("STEPS", "6,420", "64% GOAL", lightBackdrop, modifier)
        "water_habit" -> MetricGlassPreview("HYDRATION", "1.5L", "+250 ML", lightBackdrop, modifier)
        "photo_frame" -> LiquidGlassSurface(
            modifier = modifier.fillMaxSize(),
            cornerRadius = 14.dp,
            lightBackdrop = lightBackdrop,
            contentPadding = PaddingValues(8.dp)
        ) { primaryInk, _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF42BD91), Color(0xFF7863E4), Color(0xFFD68E78))))
                    .padding(6.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Text(
                    "Memories",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x88101A31))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        "daily_quotes" -> LiquidGlassSurface(
            modifier = modifier.fillMaxSize(),
            cornerRadius = 14.dp,
            lightBackdrop = lightBackdrop,
            contentPadding = PaddingValues(9.dp)
        ) { primaryInk, secondaryInk ->
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Text("“Clarity affords focus.”", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = primaryInk, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Text("DAILY QUOTE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = secondaryInk)
            }
        }
        "countdown" -> MetricGlassPreview("COUNTDOWN", "9", "DAYS LEFT", lightBackdrop, modifier)
        "calculator" -> MetricGlassPreview("CALCULATOR", "128", "+  −  ×  ÷", lightBackdrop, modifier)
        "screen_time" -> MetricGlassPreview("SCREEN TIME", "2h 18m", "TODAY", lightBackdrop, modifier)
        "data_usage" -> MetricGlassPreview("DATA USAGE", "1.4 GB", "WI-FI TODAY", lightBackdrop, modifier)
        "currency_unit" -> MetricGlassPreview("INR → USD", "84.1", "LIVE RATE", lightBackdrop, modifier)
        "smart_stack" -> MetricGlassPreview("GLASCEND STACK", "● ○ ○", "WEATHER · CLOCK", lightBackdrop, modifier)
        "tasks" -> MetricGlassPreview("TASKS", "1 / 3", "LOCAL CHECKLIST", lightBackdrop, modifier)
        "notes" -> MetricGlassPreview("GLASS NOTE", "1 / 3", "TAP TO CYCLE", lightBackdrop, modifier)
        "pomodoro" -> MetricGlassPreview("POMODORO", "25:00", "FOCUS TIMER", lightBackdrop, modifier)
        "shortcuts_dock" -> MetricGlassPreview("SHORTCUTS", "4×1", "PHONE · CAM · WEB", lightBackdrop, modifier)
        "media_player" -> MetricGlassPreview("MEDIA", "⏮ ⏯ ⏭", "UNIVERSAL KEYS", lightBackdrop, modifier)
        "agenda" -> MetricGlassPreview("AGENDA", "TODAY", "OPEN CALENDAR", lightBackdrop, modifier)
        else -> GlassClockWidgetPreview(compact = true, lightBackdrop = lightBackdrop, modifier = modifier.fillMaxSize())
    }
}

@Composable
private fun MetricGlassPreview(
    topLabel: String,
    bigValue: String,
    bottomLabel: String,
    lightBackdrop: Boolean,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxSize(),
        cornerRadius = 14.dp,
        lightBackdrop = lightBackdrop,
        contentPadding = PaddingValues(8.dp)
    ) { primaryInk, secondaryInk ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(topLabel, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = secondaryInk, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                bigValue,
                fontSize = if (bigValue.length > 5) 20.sp else 26.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-1).sp,
                color = primaryInk,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(bottomLabel, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = secondaryInk, maxLines = 1)
        }
    }
}

@Composable
private fun WorldCell(code: String, time: String, primaryInk: Color, secondaryInk: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(code, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = secondaryInk)
        Text(time, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = primaryInk)
    }
}

@Composable
private fun FlipTile(digits: String, primaryInk: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.14f),
                    0.49f to Color.White.copy(alpha = 0.10f),
                    0.50f to Color(0x9906132F),
                    0.52f to Color.White.copy(alpha = 0.05f),
                    1f to Color.White.copy(alpha = 0.08f)
                )
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(digits, fontSize = 21.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.8).sp, color = primaryInk)
    }
}
