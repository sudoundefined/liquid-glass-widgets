package com.liquidglass.widgets.widgets.custom

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.BlockAlignment
import com.liquidglass.widgets.core.data.BlockLayoutOrientation
import com.liquidglass.widgets.core.data.CountdownEvent
import com.liquidglass.widgets.core.data.CustomBlock
import com.liquidglass.widgets.core.data.CustomBlockType
import com.liquidglass.widgets.core.data.CustomBuilderValidator
import com.liquidglass.widgets.core.data.CustomWidgetTapAction
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.core.glass.SafeImageDecoder
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.studio.MainActivity
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

/**
 * Native Custom Builder 2.0 renderer (v1.3.1):
 * Renders strictly validated declarative CustomCardTemplateV2 blocks directly into RemoteViews
 * without lossy legacy v1 conversion. Supports H/V layouts, alignment, padding, spacing,
 * material & accent overrides, bounded content:// photos, ProgressBar, live TextClock,
 * battery, honest cached weather, countdown, and safe tap actions.
 */
class CustomBuilderWidget : BaseGlassWidgetProvider() {

    companion object {
        fun resolveIconGlyph(iconKey: String): String = when (iconKey.lowercase(Locale.US)) {
            "sun" -> "☀"
            "moon" -> "☾"
            "star" -> "★"
            "heart" -> "♥"
            "bolt", "zap" -> "⚡"
            "clock" -> "◷"
            "check" -> "✓"
            "target", "focus" -> "◎"
            "wave" -> "≈"
            "leaf" -> "❧"
            else -> "✦"
        }

        fun resolveCountdownLabel(
            events: List<CountdownEvent>,
            selectedId: String?,
            nowMs: Long = System.currentTimeMillis()
        ): String {
            val ev = events.firstOrNull { it.id == selectedId } ?: events.firstOrNull()
                ?: return "No countdown set"
            val diffMs = ev.targetEpochMs - nowMs
            val days = if (diffMs <= 0L) 0L else ceil(diffMs.toDouble() / 86_400_000.0).toLong()
            return if (days == 0L) "${ev.title} · Today" else "${ev.title} · ${days}d left"
        }

        fun mapGravity(alignment: BlockAlignment, orientation: BlockLayoutOrientation): Int =
            when (orientation) {
                BlockLayoutOrientation.VERTICAL -> when (alignment) {
                    BlockAlignment.START -> Gravity.START or Gravity.CENTER_VERTICAL
                    BlockAlignment.CENTER -> Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
                    BlockAlignment.END -> Gravity.END or Gravity.CENTER_VERTICAL
                }
                BlockLayoutOrientation.HORIZONTAL -> when (alignment) {
                    BlockAlignment.START -> Gravity.START or Gravity.CENTER_VERTICAL
                    BlockAlignment.CENTER -> Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
                    BlockAlignment.END -> Gravity.END or Gravity.CENTER_VERTICAL
                }
            }
    }

    override suspend fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: GlassStyleConfig,
        palette: GlassPalette,
        prefs: GlassPreferencesRepository,
        widthDp: Float,
        heightDp: Float,
        isWide: Boolean
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_custom_builder)
        val template = CustomBuilderValidator.sanitize(prefs.getCustomTemplateForWidget(appWidgetId))
        val ov = prefs.getWidgetOverride(appWidgetId)
        val units = prefs.getUnitsConfig()

        // Apply per-template material & accent override if declared
        val explicitStyle = com.liquidglass.widgets.core.data.ConfigHierarchyResolver.hasVisualOverride(ov)
        val effectiveConfig = if (explicitStyle) config else config.copy(
            glassMaterial = template.materialOverride ?: config.glassMaterial,
            preset = template.materialOverride?.toLegacyPreset() ?: config.preset,
            accentKey = template.accentKey.ifBlank { config.accentKey }
        )
        val activeMesh = prefs.getMeshSpecById(effectiveConfig.customMeshSpecId)
        val effectivePalette = if (effectiveConfig != config) {
            val resolved = GlassPaletteResolver.resolve(context, effectiveConfig, meshSpec = activeMesh)
            if (GalleryGlass.matches(effectiveConfig)) GalleryGlass.palette(resolved) else resolved
        } else {
            palette
        }
        applyGlassBackground(
            context = context,
            rv = rv,
            widthDp = widthDp,
            heightDp = heightDp,
            config = effectiveConfig,
            resolvedPalette = effectivePalette,
            meshSpec = activeMesh
        )

        val density = context.resources.displayMetrics.density
        val padPx = (template.paddingDp * density).toInt().coerceIn(8, 56)
        val spacePx = (template.spacingDp * density).toInt().coerceIn(2, 32)
        val isHorizontal = template.orientation == BlockLayoutOrientation.HORIZONTAL

        val activeContainerId = if (isHorizontal) R.id.cb_root_horizontal else R.id.cb_root_vertical
        val hiddenContainerId = if (isHorizontal) R.id.cb_root_vertical else R.id.cb_root_horizontal
        rv.setViewVisibility(activeContainerId, View.VISIBLE)
        rv.setViewVisibility(hiddenContainerId, View.GONE)
        rv.removeAllViews(activeContainerId)
        rv.removeAllViews(hiddenContainerId)

        rv.setViewPadding(activeContainerId, padPx, padPx, padPx, padPx)
        rv.setInt(activeContainerId, "setGravity", mapGravity(template.alignment, template.orientation))

        val sys by lazy { SystemStatsProvider(context, prefs) }
        val wx = if (template.blocks.any { it.type == CustomBlockType.WEATHER }) {
            com.liquidglass.widgets.core.data.WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId)
        } else null
        val countdowns = if (template.blocks.any { it.type == CustomBlockType.COUNTDOWN }) {
            prefs.getCountdowns()
        } else emptyList()

        template.blocks.forEachIndexed { index, block ->
            val blockRv = buildBlockView(
                context = context,
                block = block,
                photoUri = template.photoUri,
                palette = effectivePalette,
                textScalePct = ov.textScalePct,
                isHorizontal = isHorizontal,
                spacingPx = if (index == 0) 0 else spacePx,
                useFahrenheit = units.useFahrenheit,
                sys = sys,
                weather = wx,
                countdowns = countdowns,
                countdownId = ov.countdownId,
                density = density
            )
            rv.addView(activeContainerId, blockRv)
        }

        val clickPi = when (template.tapAction) {
            CustomWidgetTapAction.REFRESH -> actionPendingIntent(
                context, WidgetActionReceiver.ACTION_REFRESH_CUSTOM_BUILDER, appWidgetId, requestCodeOffset = 1
            )
            CustomWidgetTapAction.OPEN_CALENDAR -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 2,
                Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            CustomWidgetTapAction.OPEN_CLOCK -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 3,
                Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            CustomWidgetTapAction.OPEN_APP -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 4,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        rv.setOnClickPendingIntent(R.id.widget_root, clickPi)
        return rv
    }

    private fun buildBlockView(
        context: Context,
        block: CustomBlock,
        photoUri: String?,
        palette: GlassPalette,
        textScalePct: Int,
        isHorizontal: Boolean,
        spacingPx: Int,
        useFahrenheit: Boolean,
        sys: SystemStatsProvider,
        weather: com.liquidglass.widgets.core.data.WeatherSnapshot?,
        countdowns: List<CountdownEvent>,
        countdownId: String?,
        density: Float
    ): RemoteViews {
        val padStart = if (isHorizontal) spacingPx else 0
        val padTop = if (isHorizontal) 0 else spacingPx

        return when (block.type) {
            CustomBlockType.TIME -> RemoteViews(context.packageName, R.layout.widget_custom_block_time).apply {
                setTextColor(R.id.cb_blk_clock, palette.primaryText)
                setTextViewTextSize(R.id.cb_blk_clock, TypedValue.COMPLEX_UNIT_SP, scaledSp(block.sizeSp.toFloat(), textScalePct))
                setViewPadding(R.id.cb_blk_clock, padStart, padTop, 0, 0)
            }

            CustomBlockType.PROGRESS -> RemoteViews(context.packageName, R.layout.widget_custom_block_progress).apply {
                val pct = block.progressPct.coerceIn(0, 100)
                setProgressBar(R.id.cb_blk_progress, 100, pct, false)
                setColorStateList(R.id.cb_blk_progress, "setProgressTintList", ColorStateList.valueOf(palette.accentColor))
                setColorStateList(R.id.cb_blk_progress, "setProgressBackgroundTintList", ColorStateList.valueOf(palette.trackColor))
                setViewPadding(R.id.cb_blk_progress, padStart, padTop, 0, 0)
            }

            CustomBlockType.IMAGE -> {
                val maxPx = (140 * density).toInt().coerceIn(96, 360)
                val decoded = SafeImageDecoder.decodeBounded(context, photoUri, maxPx)
                if (decoded != null) {
                    val framed = LiquidGlassRenderer.renderFramedPhoto(
                        source = decoded,
                        targetW = (84 * density).toInt().coerceIn(64, 220),
                        targetH = (56 * density).toInt().coerceIn(44, 150),
                        cornerRadiusPx = 10f * density,
                        palette = palette,
                        densityScale = density
                    )
                    if (!decoded.isRecycled) decoded.recycle()
                    RemoteViews(context.packageName, R.layout.widget_custom_block_image).apply {
                        setImageViewBitmap(R.id.cb_blk_image, framed)
                        setViewPadding(R.id.cb_blk_image, padStart, padTop, 0, 0)
                    }
                } else {
                    buildTextBlock(
                        context = context,
                        text = if (photoUri == null) "▣ No photo" else "▣ Photo unavailable",
                        sizeSp = scaledSp(11f, textScalePct),
                        bold = false,
                        color = palette.tertiaryText,
                        padStart = padStart,
                        padTop = padTop
                    )
                }
            }

            CustomBlockType.TEXT -> buildTextBlock(
                context = context,
                text = block.text.ifBlank { "Glascend" },
                sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                bold = block.bold,
                color = if (block.sizeSp <= 11) palette.accentColor else palette.primaryText,
                padStart = padStart,
                padTop = padTop
            )

            CustomBlockType.DATE -> buildTextBlock(
                context = context,
                text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                bold = block.bold,
                color = palette.primaryText,
                padStart = padStart,
                padTop = padTop
            )

            CustomBlockType.ICON -> buildTextBlock(
                context = context,
                text = resolveIconGlyph(block.iconKey),
                sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                bold = block.bold,
                color = palette.accentColor,
                padStart = padStart,
                padTop = padTop
            )

            CustomBlockType.BATTERY -> {
                val b = sys.getPhoneBattery()
                val label = if (b.isAvailable && b.levelPct != null) {
                    "${b.levelPct}%${if (b.isCharging) " ⚡" else ""}"
                } else {
                    "— Battery"
                }
                buildTextBlock(
                    context = context,
                    text = label,
                    sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                    bold = block.bold,
                    color = palette.primaryText,
                    padStart = padStart,
                    padTop = padTop
                )
            }

            CustomBlockType.WEATHER -> {
                val label = if (weather != null) {
                    when (weather.status().state) {
                        DataState.FRESH -> UnitConverter.formatTemp(weather.currentTempC, useFahrenheit)
                        DataState.STALE -> "${UnitConverter.formatTemp(weather.currentTempC, useFahrenheit)} · Stale"
                        else -> "— Weather"
                    }
                } else "— Weather"
                buildTextBlock(
                    context = context,
                    text = label,
                    sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                    bold = block.bold,
                    color = palette.primaryText,
                    padStart = padStart,
                    padTop = padTop
                )
            }

            CustomBlockType.COUNTDOWN -> buildTextBlock(
                context = context,
                text = resolveCountdownLabel(countdowns, countdownId),
                sizeSp = scaledSp(block.sizeSp.toFloat(), textScalePct),
                bold = block.bold,
                color = palette.secondaryText,
                padStart = padStart,
                padTop = padTop
            )
        }
    }

    private fun buildTextBlock(
        context: Context,
        text: String,
        sizeSp: Float,
        bold: Boolean,
        color: Int,
        padStart: Int,
        padTop: Int
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_custom_block_text).apply {
        val content: CharSequence = if (bold) {
            SpannableString(text).apply {
                setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else {
            text
        }
        setTextViewText(R.id.cb_blk_text, content)
        setTextColor(R.id.cb_blk_text, color)
        setTextViewTextSize(R.id.cb_blk_text, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setViewPadding(R.id.cb_blk_text, padStart, padTop, 0, 0)
    }
}
