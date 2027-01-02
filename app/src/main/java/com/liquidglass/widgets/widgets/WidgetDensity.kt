package com.liquidglass.widgets.widgets

import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R

/** Keep native samples and placed widgets on the same layout rules. Dimensions are in dp. */
internal object WidgetDensity {
    private val hours = intArrayOf(R.id.hr_slot_1, R.id.hr_slot_2, R.id.hr_slot_3,
        R.id.hr_slot_4, R.id.hr_slot_5, R.id.hr_slot_6)
    private val days = intArrayOf(R.id.fd_slot_1, R.id.fd_slot_2, R.id.fd_slot_3, R.id.fd_slot_4, R.id.fd_slot_5)

    fun dayCount(height: Float, fontScale: Float): Int {
        val scale = fontScale.coerceAtLeast(1f)
        val header = 14f + 15f * scale
        return ((height - header) / maxOf(21f, 15f * scale)).toInt().coerceIn(2, 5)
    }

    fun hourCount(width: Float, fontScale: Float): Int =
        ((width - 12f) / (38f * fontScale.coerceAtLeast(1f))).toInt().coerceIn(2, 6)

    fun showRain(height: Float, fontScale: Float) = height >= 42f + 82f * fontScale.coerceAtLeast(1f)

    private fun setSlots(rv: RemoteViews, ids: IntArray, count: Int): Int {
        ids.forEachIndexed { index, id ->
            rv.setViewVisibility(id, if (index < count) View.VISIBLE else View.GONE)
        }
        return count
    }

    fun daily(rv: RemoteViews, height: Float, scale: Float) = setSlots(rv, days, dayCount(height, scale))
    fun hourly(rv: RemoteViews, width: Float, scale: Float) = setSlots(rv, hours, hourCount(width, scale))

    fun calculator(rv: RemoteViews, height: Float, scale: Float) {
        rv.setViewVisibility(R.id.calc_heading, if (height < 225f || scale >= 1.4f) View.GONE else View.VISIBLE)
    }

    fun worldClock(rv: RemoteViews, height: Float, scale: Float) {
        rv.setViewVisibility(R.id.wc_heading, if (height < 100f * scale) View.GONE else View.VISIBLE)
    }
}
