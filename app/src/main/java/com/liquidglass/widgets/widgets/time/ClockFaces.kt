package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.graphics.drawable.Icon
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.SmartContrastEngine
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Date
import java.util.Locale

/** Shared by the launcher and the read-only in-app views. No timers or actions here. */
internal object ClockFaces {
    fun accent(palette: GlassPalette): Int {
        val ratio = palette.contrastRatioAccent
        return if (ratio != null && ratio < SmartContrastEngine.WCAG_AA_NORMAL) {
            palette.primaryText
        } else palette.accentColor
    }

    fun format(rv: RemoteViews, id: Int, pattern: String) {
        rv.setCharSequence(id, "setFormat12Hour", pattern)
        rv.setCharSequence(id, "setFormat24Hour", pattern)
    }

    fun analog(rv: RemoteViews, id: Int, palette: GlassPalette, size: Int) {
        fun hand(length: Float, stroke: Float, color: Int) = Icon.createWithBitmap(
            CanvasGaugeRenderer.renderClockHand(size, length, stroke, color)
        )
        rv.setIcon(id, "setDial", Icon.createWithBitmap(CanvasGaugeRenderer.renderAnalogClockDial(size, palette)))
        rv.setIcon(id, "setHourHand", hand(0.24f, 0.04f, palette.primaryText))
        rv.setIcon(id, "setMinuteHand", hand(0.33f, 0.027f, palette.primaryText))
        if (id == R.id.analog_clock) {
            rv.setIcon(id, "setSecondHand", hand(0.37f, 0.012f, accent(palette)))
        }
    }

    fun digital(
        context: Context, rv: RemoteViews, palette: GlassPalette, width: Float, height: Float,
        use24: Boolean, alarmMillis: Long?
    ) {
        val locale = context.resources.configuration.locales[0] ?: java.util.Locale.getDefault()
        val scale = context.resources.configuration.fontScale
        val hasAlarm = alarmMillis != null
        val mergeDate = hasAlarm && (height < 86f * scale || width < 220f)
        val short = width < 255f || scale >= 1.3f
        val dateSkeleton = if (mergeDate) "EMMMd" else "MMMd"
        format(rv, R.id.clock_time, if (use24) "HH:mm" else "h:mm")
        format(rv, R.id.clock_weekday, if (short) "EEE" else "EEEE")
        format(rv, R.id.clock_date, DateFormat.getBestDateTimePattern(locale, dateSkeleton))
        rv.setTextColor(R.id.clock_time, palette.primaryText)
        rv.setTextColor(R.id.clock_weekday, palette.primaryText)
        rv.setTextColor(R.id.clock_date, if (mergeDate) palette.primaryText else palette.secondaryText)
        rv.setViewVisibility(R.id.clock_weekday, if (mergeDate) View.GONE else View.VISIBLE)
        rv.setViewVisibility(R.id.clock_alarm, if (hasAlarm) View.VISIBLE else View.GONE)

        // Center a bounded group even if the launcher allocates an extra row.
        val rows = if (hasAlarm && !mergeDate) 3 else 2
        val maxGroup = rows * 21f * scale
        val available = (height - if (height < 105f) 14f else 20f).coerceAtLeast(34f)
        rv.setViewLayoutHeight(R.id.clock_details, minOf(available, maxGroup), TypedValue.COMPLEX_UNIT_DIP)
        if (alarmMillis != null) {
            val stamp = Date(alarmMillis)
            val time = if (use24) "HH:mm" else "h:mm a"
            val label = SimpleDateFormat("EEE $time", locale).format(stamp)
            val icon = if (palette.isDark) R.drawable.ic_clock_alarm_light else R.drawable.ic_clock_alarm_dark
            rv.setTextViewCompoundDrawablesRelative(R.id.clock_alarm, icon, 0, 0, 0)
            rv.setTextViewText(R.id.clock_alarm, label)
            rv.setContentDescription(R.id.clock_alarm, context.getString(R.string.widget_ui_next_alarm, label))
            rv.setTextColor(R.id.clock_alarm, accent(palette))
        }
    }

    fun date(context: Context, rv: RemoteViews, palette: GlassPalette) {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val today = LocalDate.now()
        val weekNum = today.get(WeekFields.of(locale).weekOfYear())
        rv.setTextViewText(R.id.date_weekday, today.dayOfWeek.getDisplayName(TextStyle.FULL, locale).uppercase(locale))
        rv.setTextColor(R.id.date_weekday, accent(palette))
        rv.setTextViewText(R.id.date_day, today.dayOfMonth.toString())
        rv.setTextColor(R.id.date_day, palette.primaryText)
        rv.setTextViewText(R.id.date_month, "${today.month.getDisplayName(TextStyle.SHORT, locale)} · W$weekNum")
        rv.setTextColor(R.id.date_month, palette.secondaryText)
    }

    fun flip(rv: RemoteViews, palette: GlassPalette, use24: Boolean) {
        format(rv, R.id.flip_hour, if (use24) "HH" else "hh")
        rv.setTextColor(R.id.flip_hour, palette.primaryText)
        rv.setTextColor(R.id.flip_minute, palette.primaryText)
        rv.setTextColor(R.id.flip_day_badge, accent(palette))
        rv.setTextColor(R.id.flip_day, palette.primaryText)
    }

    fun stack(rv: RemoteViews, palette: GlassPalette, clock: Boolean, use24: Boolean, locale: Locale) {
        val time = if (clock) View.VISIBLE else View.GONE
        val content = if (clock) View.GONE else View.VISIBLE
        for (id in intArrayOf(R.id.stk_clock, R.id.stk_date, R.id.stk_analog)) rv.setViewVisibility(id, time)
        for (id in intArrayOf(R.id.stk_kicker, R.id.stk_primary, R.id.stk_secondary, R.id.stk_visual)) {
            rv.setViewVisibility(id, content)
        }
        rv.setViewVisibility(R.id.stk_next, View.VISIBLE)
        if (!clock) return
        format(rv, R.id.stk_clock, if (use24) "HH:mm" else "h:mm a")
        format(rv, R.id.stk_date, DateFormat.getBestDateTimePattern(locale, "EMMMd"))
        rv.setTextColor(R.id.stk_clock, palette.primaryText)
        rv.setTextColor(R.id.stk_date, palette.secondaryText)
        analog(rv, R.id.stk_analog, palette, 160)
    }
}
