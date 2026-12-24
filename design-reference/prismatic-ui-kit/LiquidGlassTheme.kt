// Starter mapping only. Change package to the existing application namespace.
// Do not replace the current theme blindly; preserve dynamic colors and configuration.
package com.example.liquidglass.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LiquidDark = darkColorScheme(
    primary = Color(0xFFB8F3DF),
    onPrimary = Color(0xFF102D32),
    primaryContainer = Color(0xFF244F49),
    onPrimaryContainer = Color(0xFFC9F8E8),
    background = Color(0xFF11141E),
    onBackground = Color(0xFFF4F5FA),
    surface = Color(0xFF1B2030),
    onSurface = Color(0xFFF4F5FA),
    surfaceVariant = Color(0xFF252C3E),
    onSurfaceVariant = Color(0xFFAFB7CB),
    outline = Color(0xFF78849B),
    outlineVariant = Color(0xFF343C50),
    error = Color(0xFFFFB4AB),
)

val LiquidLight = lightColorScheme(
    primary = Color(0xFF236A5A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9EBDF),
    onPrimaryContainer = Color(0xFF123C34),
    background = Color(0xFFF0F3F6),
    onBackground = Color(0xFF172335),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172335),
    surfaceVariant = Color(0xFFE1E6EE),
    onSurfaceVariant = Color(0xFF4D5A70),
    outline = Color(0xFF68768C),
    outlineVariant = Color(0xFFC9D1DE),
    error = Color(0xFFA52D27),
)

val LiquidShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// Supply verified, locally bundled fonts; defaults maintain an offline-safe fallback.
fun liquidTypography(
    displayFont: FontFamily = FontFamily.Default,
    bodyFont: FontFamily = FontFamily.Default,
): Typography {
    val displayLarge = TextStyle(fontFamily = displayFont, fontSize = 44.0f.sp, lineHeight = 48.0f.sp, fontWeight = FontWeight(700), letterSpacing = -1.4f.sp)
    val displaySmall = TextStyle(fontFamily = displayFont, fontSize = 34.0f.sp, lineHeight = 39.0f.sp, fontWeight = FontWeight(700), letterSpacing = -1.0f.sp)
    val headline = TextStyle(fontFamily = displayFont, fontSize = 28.0f.sp, lineHeight = 34.0f.sp, fontWeight = FontWeight(700), letterSpacing = -0.6f.sp)
    val title = TextStyle(fontFamily = displayFont, fontSize = 20.0f.sp, lineHeight = 26.0f.sp, fontWeight = FontWeight(650), letterSpacing = -0.25f.sp)
    val sectionTitle = TextStyle(fontFamily = displayFont, fontSize = 16.0f.sp, lineHeight = 22.0f.sp, fontWeight = FontWeight(650), letterSpacing = 0.0f.sp)
    val bodyLarge = TextStyle(fontFamily = bodyFont, fontSize = 16.0f.sp, lineHeight = 24.0f.sp, fontWeight = FontWeight(400), letterSpacing = 0.0f.sp)
    val body = TextStyle(fontFamily = bodyFont, fontSize = 14.0f.sp, lineHeight = 20.0f.sp, fontWeight = FontWeight(400), letterSpacing = 0.0f.sp)
    val label = TextStyle(fontFamily = bodyFont, fontSize = 12.0f.sp, lineHeight = 16.0f.sp, fontWeight = FontWeight(600), letterSpacing = 0.2f.sp)
    val caption = TextStyle(fontFamily = bodyFont, fontSize = 11.0f.sp, lineHeight = 15.0f.sp, fontWeight = FontWeight(400), letterSpacing = 0.0f.sp)
    return Typography(
        displayLarge = displayLarge,
        displayMedium = displaySmall,
        displaySmall = displaySmall,
        headlineLarge = headline,
        headlineMedium = headline,
        headlineSmall = title,
        titleLarge = title,
        titleMedium = sectionTitle,
        titleSmall = sectionTitle,
        bodyLarge = bodyLarge,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = label,
        labelMedium = label,
        labelSmall = caption,
    )
}

@Composable
fun PrismaticTheme(
    darkTheme: Boolean,
    displayFont: FontFamily = FontFamily.Default,
    bodyFont: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) LiquidDark else LiquidLight,
        typography = liquidTypography(displayFont, bodyFont),
        shapes = LiquidShapes,
        content = content,
    )
}

// Do not force the app-widget host radius from these app-only Shapes.
// Use existing native RemoteViews / XML resource qualifiers and the system radius.
