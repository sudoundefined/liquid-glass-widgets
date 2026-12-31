package com.liquidglass.widgets.widgets.smart

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import com.liquidglass.widgets.widgets.time.ClockFaces
import java.text.NumberFormat
import java.util.Locale

class SmartStackWidget : BaseGlassWidgetProvider() {

    companion object {
        /** Draw at a fixed logical height so font scaling never clips the page indicator. */
        internal fun bindPosition(context: Context, rv: RemoteViews, palette: GlassPalette, count: Int, index: Int) {
            rv.setViewVisibility(R.id.stk_dots, if (count > 1) View.VISIBLE else View.GONE)
            if (count <= 1) return
            val shown = minOf(count, 6)
            val selected = index - (index - shown / 2).coerceIn(0, count - shown)
            val marks = Bitmap.createBitmap(28 * shown + 16, 24, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(marks)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            var x = 0f
            repeat(shown) { pos ->
                if (pos == selected) {
                    paint.color = ClockFaces.accent(palette)
                    canvas.drawRoundRect(x + 6f, 5f, x + 38f, 19f, 7f, 7f, paint)
                    x += 44f
                } else {
                    paint.color = palette.secondaryText
                    paint.alpha = 145
                    canvas.drawCircle(x + 14f, 12f, 6f, paint)
                    x += 28f
                }
            }
            rv.setImageViewBitmap(R.id.stk_dots, marks)
            rv.setContentDescription(R.id.stk_dots, context.getString(R.string.widget_ui_stack_position, index + 1, count))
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
        val rv = RemoteViews(context.packageName, R.layout.widget_smart_stack)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val stack = prefs.getSmartStackConfig(appWidgetId)
        val deck = stack.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
        val idx = Math.floorMod(stack.activeIndex, deck.size)
        val slide = deck[idx]

        bindPosition(context, rv, palette, deck.size, idx)
        rv.setTextColor(R.id.stk_kicker, if (GalleryGlass.matches(config)) GalleryGlass.lilac else ClockFaces.accent(palette))
        rv.setTextColor(R.id.stk_primary, palette.primaryText)
        rv.setTextColor(R.id.stk_secondary, palette.secondaryText)

        val isClock = slide == "CLOCK"
        ClockFaces.stack(rv, palette, isClock, isClock && prefs.getUnitsConfig().use24HourClock,
            context.resources.configuration.locales[0] ?: java.util.Locale.getDefault())
        when (slide) {
            "CLOCK" -> Unit
            "BATTERY" -> {
                val bat = SystemStatsProvider(context, prefs).getPhoneBattery()
                val pct = bat.levelPct
                if (bat.isAvailable && pct != null) {
                    val c1 = if (bat.isCharging) Color.parseColor("#30D158") else if (pct <= 20) Color.parseColor("#FF453A") else Color.parseColor("#30D158")
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(144, pct / 100f, "$pct%", if (bat.isCharging) "CHG" else "BAT", c1, palette.accentColor, palette)
                    )
                    rv.setTextViewText(R.id.stk_primary, "${bat.name} · $pct%")
                    rv.setTextViewText(R.id.stk_secondary, context.getString(bat.power.label))
                } else {
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(144, 0f, "—", "BAT", palette.trackColor, palette.trackColor, palette)
                    )
                    rv.setTextViewText(R.id.stk_primary, "Battery unavailable")
                    rv.setTextViewText(R.id.stk_secondary, "Tap to retry")
                }
                rv.setTextViewText(R.id.stk_kicker, "DEVICE BATTERY")
            }
            "STEPS" -> {
                val summary = StepRepository(context, prefs).getTodaySteps()
                if (summary.hasPermission) {
                    val steps = summary.steps.coerceAtLeast(0L)
                    val frac = summary.progress
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(144, frac, "${(frac * 100).toInt()}%", "STEP", Color.parseColor("#30D158"), Color.parseColor("#5AC8FA"), palette)
                    )
                    rv.setTextViewText(R.id.stk_kicker, "DAILY STEPS")
                    rv.setTextViewText(R.id.stk_primary, "${NumberFormat.getIntegerInstance(Locale.getDefault()).format(steps)} steps")
                    rv.setTextViewText(R.id.stk_secondary, "Goal ${NumberFormat.getIntegerInstance(Locale.getDefault()).format(summary.goal)} · ${prefs.getHydrationState().consumedMl} ml water")
                } else {
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(144, 0f, "—", "STEP", palette.accentColor, palette.accentSecondary, palette)
                    )
                    rv.setTextViewText(R.id.stk_kicker, "DAILY STEPS")
                    rv.setTextViewText(R.id.stk_primary, "Activity access needed")
                    rv.setTextViewText(R.id.stk_secondary, "Enable in Settings → Permissions")
                }
            }
            "QUOTE" -> {
                val q = prefs.getCurrentQuote()
                rv.setImageViewBitmap(R.id.stk_visual, CanvasGaugeRenderer.renderQuoteGlyph(144, palette))
                rv.setTextViewText(R.id.stk_kicker, "DAILY QUOTE")
                rv.setTextViewText(R.id.stk_primary, "“${q.text}”")
                rv.setTextViewText(R.id.stk_secondary, "— ${q.author}")
            }
            "DATA" -> {
                val usage = SystemStatsProvider(context, prefs).getDataUsageSummary()
                if (usage.hasPermission) {
                    val total = (usage.wifiTodayBytes + usage.mobileTodayBytes).coerceAtLeast(1L)
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(
                            144,
                            usage.wifiTodayBytes.toFloat() / total.toFloat(),
                            UnitConverter.formatCompactBytes(usage.wifiTodayBytes),
                            "WIFI",
                            Color.parseColor("#5AC8FA"),
                            palette.accentColor,
                            palette
                        )
                    )
                    rv.setTextViewText(R.id.stk_kicker, "DATA USAGE TODAY")
                    rv.setTextViewText(R.id.stk_primary, "Wi-Fi ${UnitConverter.formatCompactBytes(usage.wifiTodayBytes)}")
                    rv.setTextViewText(R.id.stk_secondary, "Mobile ${UnitConverter.formatCompactBytes(usage.mobileTodayBytes)}")
                } else {
                    rv.setImageViewBitmap(
                        R.id.stk_visual,
                        CanvasGaugeRenderer.renderRing(144, 0f, "—", "DATA", palette.accentColor, palette.accentSecondary, palette)
                    )
                    rv.setTextViewText(R.id.stk_kicker, "DATA USAGE")
                    rv.setTextViewText(R.id.stk_primary, "Usage Access needed")
                    rv.setTextViewText(R.id.stk_secondary, "Enable in Settings → Permissions")
                }
            }
            else -> {
                val units = prefs.getUnitsConfig()
                val wx = com.liquidglass.widgets.core.data.WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId)
                val st = wx.status()
                rv.setViewVisibility(R.id.stk_next, if (wx.hasData) View.VISIBLE else View.GONE)
                if (wx.hasData) rv.setImageViewBitmap(
                    R.id.stk_visual,
                    AppleStyleIconSet.renderWeatherGlyph(
                        AppleStyleIconSet.wmoCodeToGlyph(wx.weatherCode, wx.isDay),
                        132
                    )
                )
                when (st.state) {
                    DataState.FRESH, DataState.STALE -> {
                        val badge = if (st.state == DataState.STALE) " · STALE" else ""
                        rv.setTextViewText(R.id.stk_kicker, "WEATHER · ${wx.cityName.uppercase(Locale.getDefault())}$badge")
                        rv.setTextViewText(R.id.stk_primary, UnitConverter.formatTemp(wx.currentTempC, units.useFahrenheit))
                        val aqiPart = wx.usAqi?.let { "US AQI $it · " } ?: ""
                        val condition = AppleStyleIconSet.wmoCodeToLabel(wx.weatherCode)
                        val detail = st.message ?: "${aqiPart}Humidity ${wx.humidityPct?.let { "$it%" } ?: "—"}"
                        rv.setTextViewText(R.id.stk_secondary, "$condition · $detail")
                    }
                    DataState.PERMISSION_REQUIRED -> {
                        rv.setTextViewText(R.id.stk_kicker, "WEATHER · PERMISSION")
                        rv.setTextViewText(R.id.stk_primary, "Location access needed")
                        rv.setTextViewText(R.id.stk_secondary, "Allow location or choose a city")
                    }
                    DataState.ERROR -> {
                        rv.setTextViewText(R.id.stk_kicker, "WEATHER · ERROR")
                        rv.setTextViewText(R.id.stk_primary, "Unable to sync")
                        rv.setTextViewText(R.id.stk_secondary, st.message ?: "Tap refresh in Glascend")
                    }
                    DataState.UNAVAILABLE -> {
                        rv.setTextViewText(R.id.stk_kicker, "WEATHER")
                        rv.setTextViewText(R.id.stk_primary, "No data yet")
                        rv.setTextViewText(R.id.stk_secondary, "Refresh in Glascend to sync")
                    }
                }
            }
        }

        val nextPi = actionPendingIntent(context, WidgetActionReceiver.ACTION_STACK_NEXT, appWidgetId, requestCodeOffset = 1)
        rv.setOnClickPendingIntent(R.id.stk_next, nextPi)
        rv.setOnClickPendingIntent(R.id.widget_root, nextPi)
        return rv
    }
}
