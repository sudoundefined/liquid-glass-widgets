package com.liquidglass.widgets.studio.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.glass.GlassMaterial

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
