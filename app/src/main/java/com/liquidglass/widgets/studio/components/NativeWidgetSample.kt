package com.liquidglass.widgets.studio.components

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.core.data.SmartStackConfig
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.WeatherGlyph
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetSizeClass
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import com.liquidglass.widgets.widgets.time.ClockFaces
import com.liquidglass.widgets.widgets.time.WorldClockWidget
import com.liquidglass.widgets.widgets.utility.CalculatorWidget

/** Render at launcher dimensions before fitting the complete card into the catalog slot. */
internal data class PreviewBounds(val width: Float, val height: Float) {
    companion object {
        fun forSize(size: String) = when (size) {
            "4×1" -> PreviewBounds(320f, 80f)
            "4×2" -> PreviewBounds(320f, 156f)
            "4×4" -> PreviewBounds(320f, 320f)
            else -> PreviewBounds(158f, 158f)
        }
    }
}

/**
 * Local illustrative data only. Use the launcher's XML, graphic primitives and material renderer.
 * Never instantiate a provider or run its refresh, persistence or click paths while browsing.
 */
internal class NativeWidgetSample(
    private val context: Context,
    private val bounds: PreviewBounds,
    private val config: GlassStyleConfig,
    private val use24: Boolean,
    private val instance: WidgetConfigOverride = WidgetConfigOverride(),
    private val mesh: MeshWallpaperSpec? = null,
    private val stack: SmartStackConfig = SmartStackConfig()
) {
    private val width = bounds.width
    private val height = bounds.height
    private val strip = BaseGlassWidgetProvider.classifySize(width, height) == WidgetSizeClass.COMPACT_STRIP
    private val compactToggles = width < 308f || height < 94f || context.resources.configuration.fontScale > 1.15f
    private val gallery = GalleryGlass.matches(config)
    private val palette = GlassPaletteResolver.resolve(context, config, meshSpec = mesh).let {
        if (gallery) GalleryGlass.palette(it) else it
    }
    private val ink = palette.primaryText
    private val sub = palette.secondaryText
    private val accent = ClockFaces.accent(palette)
    private val blue = if (gallery) GalleryGlass.blue else accent
    private val gold = if (gallery) GalleryGlass.gold else accent
    private lateinit var rv: RemoteViews

    fun build(id: String, alarm: Long? = null): RemoteViews {
        val layout = when (id) {
            "analog_clock" -> R.layout.widget_analog_clock
            "digital_pill" -> if (strip) R.layout.widget_digital_pill_clock_strip else R.layout.widget_digital_pill_clock
            "world_clock" -> R.layout.widget_world_clock
            "flip_date" -> when {
                instance.flipModeOverride == "DATE" -> R.layout.widget_minimal_date
                width < 220f -> R.layout.widget_flip_clock_compact
                else -> R.layout.widget_flip_clock
            }
            "current_weather" -> if (strip) R.layout.widget_current_weather_strip else R.layout.widget_current_weather
            "hourly_forecast" -> R.layout.widget_hourly_forecast
            "five_day" -> R.layout.widget_five_day_forecast
            "uv_aqi" -> R.layout.widget_uv_aqi
            "sun_moon_arc" -> R.layout.widget_sun_moon_arc
            "rain_radar" -> R.layout.widget_rain_radar
            "city_compare" -> R.layout.widget_city_compare
            "battery_rings" -> R.layout.widget_battery_rings
            "storage_gauge" -> R.layout.widget_storage_gauge
            "ram_monitor" -> R.layout.widget_ram_monitor
            "quick_toggles" -> if (compactToggles) R.layout.widget_quick_toggles_compact else R.layout.widget_quick_toggles
            "network_speed" -> R.layout.widget_network_speed
            "step_counter" -> R.layout.widget_step_counter
            "water_habit" -> R.layout.widget_water_habit
            "photo_frame" -> R.layout.widget_photo_frame
            "daily_quotes" -> R.layout.widget_daily_quotes
            "countdown" -> R.layout.widget_countdown
            "breathing" -> R.layout.widget_breathing
            "calculator" -> R.layout.widget_calculator
            "screen_time" -> R.layout.widget_screen_time
            "data_usage" -> if (strip) R.layout.widget_data_usage_strip else R.layout.widget_data_usage
            "currency_unit" -> R.layout.widget_currency_unit
            "shortcuts_dock" -> R.layout.widget_shortcuts_dock
            "smart_stack" -> R.layout.widget_smart_stack
            "tasks" -> R.layout.widget_tasks
            "notes" -> R.layout.widget_notes
            "pomodoro" -> R.layout.widget_pomodoro
            "agenda" -> R.layout.widget_agenda
            "expense_ring" -> R.layout.widget_expense_ring
            "media_player" -> R.layout.widget_media_player
            "custom_builder" -> R.layout.widget_custom_builder
            else -> error("Unknown widget preview: $id")
        }
        rv = RemoteViews(context.packageName, layout)
        if (id == "photo_frame") {
            val source = ProceduralWallpaperGenerator.generate("dawn_aurora", 320, 320)
            rv.setImageViewBitmap(R.id.pf_image, LiquidGlassRenderer.renderFramedPhoto(
                source, 320, 320, config.cornerRadiusDp * 2f, palette, 2f
            ))
            rv.setViewVisibility(R.id.pf_caption, View.GONE)
            if (!gallery) rv.setInt(R.id.widget_root, "setBackgroundResource", 0)
            val inset = if (gallery) (7 * context.resources.displayMetrics.density).toInt() else 0
            rv.setViewPadding(R.id.pf_image, inset, inset, inset, inset)
            return rv
        }
        val card = LiquidGlassRenderer.renderCardOrNull(
            context, width, height, config, meshSpec = mesh, resolvedPalette = palette,
            cornerRadiusOverrideDp = when (id) {
                "digital_pill" -> if (strip) height * 0.45f else config.cornerRadiusDp
                "flip_date" -> if (instance.flipModeOverride == "DATE") 25f else null
                "analog_clock", "world_clock", "daily_quotes", "step_counter", "calculator",
                "data_usage", "current_weather", "uv_aqi" -> 25f
                "shortcuts_dock" -> 28f
                else -> null
            }
        )
        if (card != null) rv.setImageViewBitmap(R.id.glass_bg, card)
        else rv.setImageViewResource(R.id.glass_bg, BaseGlassWidgetProvider.fallbackDrawableFor(config, palette))
        when (id) {
            "analog_clock" -> ClockFaces.analog(rv, R.id.analog_clock, palette, 320)
            "digital_pill" -> ClockFaces.digital(context, rv, palette, width, height, use24, alarm)
            "world_clock" -> WorldClockWidget.bindCities(context, rv, palette, instance.worldZones.take(4), use24, width, height)
            "flip_date" -> if (instance.flipModeOverride == "DATE") {
                ClockFaces.date(context, rv, palette)
            } else ClockFaces.flip(rv, palette, use24)
            "smart_stack" -> stackSlide()
            "current_weather", "hourly_forecast", "five_day", "uv_aqi",
            "sun_moon_arc", "rain_radar", "city_compare" -> weather(id)
            "battery_rings", "storage_gauge", "ram_monitor", "network_speed", "quick_toggles",
            "screen_time", "data_usage", "shortcuts_dock" -> device(id)
            else -> personal(id)
        }
        return rv
    }

    private fun text(view: Int, value: String, color: Int = ink) {
        rv.setTextViewText(view, value)
        rv.setTextColor(view, color)
    }

    private fun ring(view: Int, value: String, fraction: Float, color: Int, label: String = "") {
        rv.setImageViewBitmap(view, CanvasGaugeRenderer.renderRing(160, fraction, value, label, color, color, palette))
    }

    private fun bar(view: Int, fraction: Float, color: Int) {
        rv.setImageViewBitmap(view, CanvasGaugeRenderer.renderHorizontalBar(256, 12, fraction, color, color, palette))
    }

    private fun sky(view: Int, glyph: WeatherGlyph) {
        rv.setImageViewBitmap(view, AppleStyleIconSet.renderWeatherGlyph(glyph, 96))
    }

    private fun stackSlide() {
        val slides = stack.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
        val index = Math.floorMod(stack.activeIndex, slides.size)
        val slide = slides[index]
        ClockFaces.stack(rv, palette, slide == "CLOCK", use24, context.resources.configuration.locales[0] ?: java.util.Locale.getDefault())
        SmartStackWidget.bindPosition(context, rv, palette, slides.size, index)
        fun caption(title: String, primary: String, secondary: String) {
            text(R.id.stk_kicker, title, if (gallery) GalleryGlass.lilac else accent)
            text(R.id.stk_primary, primary)
            text(R.id.stk_secondary, secondary, sub)
        }
        when (slide) {
            "CLOCK" -> Unit
            "STEPS" -> {
                caption("DAILY STEPS", "6,240 steps", "Goal 10,000")
                ring(R.id.stk_visual, "62%", 0.62f, accent, "STEP")
            }
            "BATTERY" -> {
                caption("DEVICE BATTERY", "Phone · 78%", "Charging")
                ring(R.id.stk_visual, "78%", 0.78f, accent, "CHG")
            }
            "DATA" -> {
                caption("DATA USAGE TODAY", "Wi-Fi 1.2 GB", "Mobile 600 MB")
                ring(R.id.stk_visual, "1.2 GB", 0.67f, blue, "WIFI")
            }
            "QUOTE" -> {
                caption("DAILY QUOTE", "Make time for the little things.", "Glascend")
                rv.setImageViewBitmap(R.id.stk_visual, CanvasGaugeRenderer.renderQuoteGlyph(144, palette))
            }
            else -> {
                caption("WEATHER · BENGALURU", "24°", "Partly cloudy · Humidity 65%")
                sky(R.id.stk_visual, WeatherGlyph.PARTLY_CLOUDY_DAY)
            }
        }
    }

    private fun weather(id: String) {
        when (id) {
            "current_weather" -> {
                text(R.id.wx_city, "BENGALURU", accent)
                text(R.id.wx_temp, "24°")
                text(R.id.wx_condition, "Partly cloudy")
                text(R.id.wx_meta, "H 28°   L 19°", sub)
                sky(R.id.wx_icon, WeatherGlyph.PARTLY_CLOUDY_DAY)
                if (!strip) rv.setViewVisibility(R.id.wx_badge, View.GONE)
            }
            "hourly_forecast" -> {
                val scale = context.resources.configuration.fontScale
                val visible = WidgetDensity.hourly(rv, width, scale)
                text(R.id.hr_header, context.resources.getQuantityString(R.plurals.widget_ui_hours, visible, visible), blue)
                val times = intArrayOf(R.id.hr_t1, R.id.hr_t2, R.id.hr_t3, R.id.hr_t4, R.id.hr_t5, R.id.hr_t6)
                val icons = intArrayOf(R.id.hr_i1, R.id.hr_i2, R.id.hr_i3, R.id.hr_i4, R.id.hr_i5, R.id.hr_i6)
                val temps = intArrayOf(R.id.hr_v1, R.id.hr_v2, R.id.hr_v3, R.id.hr_v4, R.id.hr_v5, R.id.hr_v6)
                val rain = intArrayOf(R.id.hr_p1, R.id.hr_p2, R.id.hr_p3, R.id.hr_p4, R.id.hr_p5, R.id.hr_p6)
                for (i in 0 until visible) {
                    rv.setViewVisibility(rain[i], if (WidgetDensity.showRain(height, scale)) View.VISIBLE else View.GONE)
                    text(times[i], if (i == 0) context.getString(R.string.widget_ui_now) else "${10 + i}", sub)
                    sky(icons[i], if (i < 3) WeatherGlyph.CLEAR_DAY else WeatherGlyph.CLOUDY)
                    text(temps[i], "${23 + minOf(i, 3)}°")
                    text(rain[i], "${i * 5}%", accent)
                }
            }
            "five_day" -> {
                val visible = WidgetDensity.daily(rv, height, context.resources.configuration.fontScale)
                text(R.id.fd_header, context.resources.getQuantityString(R.plurals.widget_ui_days, visible, visible), blue)
                val days = intArrayOf(R.id.fd_d1, R.id.fd_d2, R.id.fd_d3, R.id.fd_d4, R.id.fd_d5)
                val icons = intArrayOf(R.id.fd_i1, R.id.fd_i2, R.id.fd_i3, R.id.fd_i4, R.id.fd_i5)
                val lows = intArrayOf(R.id.fd_min1, R.id.fd_min2, R.id.fd_min3, R.id.fd_min4, R.id.fd_min5)
                val highs = intArrayOf(R.id.fd_max1, R.id.fd_max2, R.id.fd_max3, R.id.fd_max4, R.id.fd_max5)
                val bars = intArrayOf(R.id.fd_bar1, R.id.fd_bar2, R.id.fd_bar3, R.id.fd_bar4, R.id.fd_bar5)
                for (i in 0 until visible) {
                    val low = 18 + i % 3
                    val high = 26 + i
                    text(days[i], listOf("Tue", "Wed", "Thu", "Fri", "Sat")[i])
                    sky(icons[i], if (i % 2 == 0) WeatherGlyph.CLEAR_DAY else WeatherGlyph.CLOUDY)
                    text(lows[i], "$low°", sub)
                    text(highs[i], "$high°")
                    rv.setImageViewBitmap(bars[i], CanvasGaugeRenderer.renderTempRangeBar(
                        190, 18, 18f, 30f, low.toFloat(), high.toFloat(), null, palette
                    ))
                }
            }
            "uv_aqi" -> {
                text(R.id.ua_title, "AIR QUALITY", blue)
                text(R.id.ua_level, "Good", accent)
                ring(R.id.ua_ring_uv, "4", 4f / 11f, gold, "UV")
                ring(R.id.ua_ring_aqi, "42", 0.21f, accent, "AQI")
                rv.setImageViewBitmap(R.id.ua_aqi_scale, CanvasGaugeRenderer.renderAqiScaleBar(240, 12, 42, palette))
                text(R.id.ua_footer, "Humidity 65%", sub)
            }
            "sun_moon_arc" -> {
                text(R.id.sm_header, "SUN PATH", gold)
                text(R.id.sm_sunrise, "6:12 am")
                text(R.id.sm_sunset, "6:38 pm")
                text(R.id.sm_moon_label, "50% lit", sub)
                rv.setImageViewBitmap(R.id.sm_moon_icon, CanvasGaugeRenderer.renderMoonPhase(64, 0.25f, palette))
                rv.setImageViewBitmap(R.id.sm_arc, CanvasGaugeRenderer.renderSunArc(380, 148, 0.38f, true, palette))
            }
            "rain_radar" -> {
                text(R.id.rain_kicker, "RAIN FORECAST", blue)
                text(R.id.rain_summary, "Showers possible")
                text(R.id.rain_strip, "12h  ·  13h  ·  14h  ·  15h", sub)
                ring(R.id.rain_ring, "60%", 0.6f, blue)
            }
            "city_compare" -> {
                rv.setTextColor(R.id.cc_heading, blue)
                text(R.id.cc_city_a, "Delhi", sub)
                text(R.id.cc_temp_a, "27°")
                text(R.id.cc_cond_a, "Sunny", accent)
                sky(R.id.cc_icon_a, WeatherGlyph.CLEAR_DAY)
                text(R.id.cc_city_b, "London", sub)
                text(R.id.cc_temp_b, "16°")
                text(R.id.cc_cond_b, "Cloudy", accent)
                sky(R.id.cc_icon_b, WeatherGlyph.CLOUDY)
            }
        }
    }

    private fun device(id: String) {
        when (id) {
            "battery_rings" -> {
                text(R.id.bat_header, "Charging", accent)
                ring(R.id.bat_ring_1, "78%", 0.78f, accent)
                text(R.id.bat_lbl_1, "Phone", sub)
                ring(R.id.bat_ring_2, "56%", 0.56f, blue)
                text(R.id.bat_lbl_2, "Watch", sub)
                if (width >= 220f) {
                    ring(R.id.bat_ring_3, "92%", 0.92f, if (gallery) GalleryGlass.lilac else blue)
                    text(R.id.bat_lbl_3, "Buds", sub)
                } else rv.setViewVisibility(R.id.bat_slot_3, View.GONE)
                rv.setViewVisibility(R.id.bat_slot_4, View.GONE)
            }
            "storage_gauge" -> {
                text(R.id.st_title, "STORAGE", blue)
                ring(R.id.st_ring, "64%", 0.64f, blue)
                text(R.id.st_detail, "46 GB free", sub)
            }
            "ram_monitor" -> {
                val tint = if (gallery) GalleryGlass.lilac else accent
                text(R.id.ram_title, "MEMORY", tint)
                ring(R.id.ram_ring, "48%", 0.48f, tint)
                text(R.id.ram_detail, "4.2 GB avail", sub)
            }
            "network_speed" -> {
                text(R.id.net_header, "NETWORK", accent)
                text(R.id.net_transport, "Wi-Fi")
                text(R.id.net_label, "Since tap: 10 MB", sub)
                rv.setImageViewResource(R.id.net_icon, R.drawable.ic_widget_wifi)
                rv.setInt(R.id.net_icon, "setColorFilter", accent)
            }
            "quick_toggles" -> {
                if (!compactToggles) rv.setTextColor(R.id.qt_title, accent)
                fun tile(box: Int, icon: Int, label: Int, glyph: String, title: String) {
                    if (compactToggles) text(box, title)
                    else {
                        text(icon, glyph)
                        text(label, title)
                        rv.setInt(icon, "setBackgroundResource", R.drawable.bg_glass_pill)
                    }
                }
                tile(R.id.qt_torch, R.id.qt_torch_icon, R.id.qt_torch_label, "✦", "Torch")
                tile(R.id.qt_dnd, R.id.qt_dnd_icon, R.id.qt_dnd_label, "☾", "DND")
                tile(R.id.qt_ringer, R.id.qt_ringer_icon, R.id.qt_ringer_label, "♪", "Ring")
                tile(R.id.qt_rotate, R.id.qt_rotate_icon, R.id.qt_rotate_label, "↻", "Rotate")
                tile(R.id.qt_internet, R.id.qt_internet_icon, R.id.qt_internet_label, "⇅", "Internet")
                tile(R.id.qt_bt, R.id.qt_bt_icon, R.id.qt_bt_label, "BT", "Bluetooth")
            }
            "screen_time" -> {
                text(R.id.scr_title, "SCREEN TIME", blue)
                text(R.id.scr_total, "2h 16m")
                text(R.id.scr_app_1, "Maps · 48m", sub)
                text(R.id.scr_app_2, "Music · 35m", sub)
                text(R.id.scr_app_3, "Mail · 21m", sub)
                rv.setImageViewBitmap(R.id.scr_chart, CanvasGaugeRenderer.renderMiniBarChart(
                    112, 96, listOf(48f, 35f, 21f), accent, palette
                ))
            }
            "data_usage" -> {
                text(R.id.du_title, "DATA USAGE", blue)
                text(R.id.du_badge, "Today", accent)
                text(R.id.du_total, "1.8 GB")
                text(R.id.du_wifi, "Wi-Fi · 1.2 GB", sub)
                text(R.id.du_mobile, "Mobile · 600 MB", sub)
                if (!strip) rv.setImageViewBitmap(R.id.du_spark, CanvasGaugeRenderer.renderMiniBarChart(
                    112, 96, listOf(1200f, 600f), accent, palette
                ))
            }
            "shortcuts_dock" -> {
                rv.setInt(R.id.sc_icon_1, "setColorFilter", accent)
                rv.setInt(R.id.sc_icon_2, "setColorFilter", blue)
                rv.setInt(R.id.sc_icon_3, "setColorFilter", gold)
                rv.setInt(R.id.sc_icon_4, "setColorFilter", ink)
            }
        }
    }

    private fun personal(id: String) {
        when (id) {
            "step_counter" -> {
                text(R.id.step_header, "STEPS TODAY", accent)
                ring(R.id.step_ring, "6,240", 0.624f, accent)
                text(R.id.step_meta, "Goal 10,000", sub)
                text(R.id.step_source, "4.7 km · 250 kcal", sub)
            }
            "water_habit" -> {
                rv.setTextColor(R.id.wh_header, accent)
                text(R.id.wh_amount, "1,250 ml")
                text(R.id.wh_habit, "○ Habit", sub)
                bar(R.id.wh_progress, 0.625f, blue)
                rv.setTextColor(R.id.wh_minus, ink)
                rv.setTextColor(R.id.wh_plus, GalleryGlass.ink)
            }
            "daily_quotes" -> {
                text(R.id.dq_header, "DAILY QUOTE", accent)
                rv.setTextColor(R.id.dq_shuffle, accent)
                text(R.id.dq_text, "Make time for the little things.")
                text(R.id.dq_author, "Glascend", sub)
            }
            "countdown" -> {
                val tint = if (gallery) GalleryGlass.rose else accent
                text(R.id.cd_title, "COUNTDOWN", tint)
                text(R.id.cd_days, "12")
                text(R.id.cd_sub, "days to go", sub)
                bar(R.id.cd_bar, 0.7f, tint)
            }
            "breathing" -> {
                text(R.id.br_header, "BREATHE", accent)
                ring(R.id.br_ring, "4s", 0.42f, accent)
                text(R.id.br_title, "Inhale", sub)
            }
            "calculator" -> {
                WidgetDensity.calculator(rv, height, context.resources.configuration.fontScale)
                rv.setTextColor(R.id.calc_header, accent)
                text(R.id.calc_display, "128")
                text(R.id.calc_expr, "64 × 2", sub)
                CalculatorWidget.keys.forEach { (view, symbol) ->
                    text(view, symbol, when (symbol) {
                        "=" -> GalleryGlass.ink
                        "AC", "±", "%", "÷", "×", "−", "+" -> accent
                        else -> ink
                    })
                }
            }
            "currency_unit" -> {
                text(R.id.cu_mode, "CURRENCY", blue)
                text(R.id.cu_source, "USD", sub)
                text(R.id.cu_target, "EUR", sub)
                text(R.id.cu_from, "100")
                text(R.id.cu_to, "86.40", accent)
                text(R.id.cu_meta, "Sample rate", sub)
                rv.setTextColor(R.id.cu_swap, ink)
            }
            "tasks" -> {
                text(R.id.tsk_header, "TASKS · 1/3 DONE", accent)
                text(R.id.tsk_1, "✓  Morning walk", accent)
                text(R.id.tsk_2, "○  Read a book")
                text(R.id.tsk_3, "○  Call home")
            }
            "notes" -> {
                text(R.id.note_kicker, "NOTES", gold)
                text(R.id.note_body, "A quiet place for ideas.")
                text(R.id.note_hint, "1 of 3", sub)
            }
            "pomodoro" -> {
                text(R.id.pomo_kicker, "FOCUS", accent)
                text(R.id.pomo_status, "25:00")
                rv.setTextColor(R.id.pomo_reset, sub)
                rv.setTextColor(R.id.pomo_mode, accent)
                rv.setTextColor(R.id.pomo_toggle, GalleryGlass.ink)
                bar(R.id.pomo_progress, 0f, accent)
            }
            "agenda" -> {
                val tint = if (gallery) GalleryGlass.lilac else accent
                rv.setTextColor(R.id.ag_header, tint)
                rv.setTextColor(R.id.ag_day, ink)
                rv.setTextColor(R.id.ag_weekday, ink)
                rv.setTextColor(R.id.ag_month, sub)
                rv.setTextColor(R.id.ag_link, tint)
            }
            "expense_ring" -> {
                text(R.id.exp_kicker, "DAILY EXPENSE", gold)
                ring(R.id.exp_ring, "68%", 0.68f, gold)
                text(R.id.exp_amount, "34 / 50")
                rv.setTextColor(R.id.exp_add, ink)
                rv.setTextColor(R.id.exp_reset, sub)
            }
            "media_player" -> {
                rv.setTextColor(R.id.mp_kicker, accent)
                rv.setTextColor(R.id.mp_title, ink)
                rv.setTextColor(R.id.mp_artist, sub)
                rv.setTextColor(R.id.mp_prev, ink)
                rv.setTextColor(R.id.mp_play, GalleryGlass.ink)
                rv.setTextColor(R.id.mp_next, ink)
            }
            "custom_builder" -> {
                val title = RemoteViews(context.packageName, R.layout.widget_custom_block_text)
                title.setTextViewText(R.id.cb_blk_text, "My widget")
                title.setTextColor(R.id.cb_blk_text, accent)
                val time = RemoteViews(context.packageName, R.layout.widget_custom_block_time)
                ClockFaces.format(time, R.id.cb_blk_clock, if (use24) "HH:mm" else "h:mm")
                time.setTextColor(R.id.cb_blk_clock, ink)
                val bar = RemoteViews(context.packageName, R.layout.widget_custom_block_progress)
                bar.setProgressBar(R.id.cb_blk_progress, 100, 70, false)
                for (block in listOf(title, time, bar)) rv.addView(R.id.cb_root_vertical, block)
            }
            else -> error("Missing sample content: $id")
        }
    }
}
