package com.liquidglass.widgets

import android.content.res.Configuration
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.liquidglass.widgets.core.data.SmartStackConfig
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.components.NativeWidgetSample
import com.liquidglass.widgets.studio.components.PreviewBounds
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NativeWidgetPreviewTest {
    @Test fun everyCatalogLayoutInflatesAsReadOnlyRemoteViews() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals(35, WidgetRegistry.catalog.size)
        for (entry in WidgetRegistry.catalog) {
            for (size in entry.supportedSizes) {
                val sample = NativeWidgetSample(app, PreviewBounds.forSize(size), GlassStyleConfig(), true)
                val root = sample.build(entry.id).apply(app, FrameLayout(app))
                assertFalse("${entry.id} $size", root.hasOnClickListeners())
            }
        }
    }

    @Test fun stackClockReplacesTheStaticImageAndResetsOnReuse() {
        val app = RuntimeEnvironment.getApplication()
        fun slide(index: Int) = NativeWidgetSample(
            app, PreviewBounds(320f, 110f), GlassStyleConfig(), true,
            stack = SmartStackConfig(listOf("WEATHER", "CLOCK"), index)
        ).build("smart_stack")
        val root = slide(1).apply(app, FrameLayout(app))
        fun visible(id: Int) = root.findViewById<View>(id).visibility == View.VISIBLE
        assertTrue(visible(R.id.stk_analog) && visible(R.id.stk_date) && visible(R.id.stk_clock))
        assertFalse(visible(R.id.stk_visual))
        assertFalse(root.findViewById<View>(R.id.stk_next).hasOnClickListeners())
        slide(0).reapply(app, root)
        assertFalse(visible(R.id.stk_analog) || visible(R.id.stk_date) || visible(R.id.stk_clock))
        assertTrue(visible(R.id.stk_visual) && visible(R.id.stk_primary))
    }

    @Test fun alarmStaysInsideTheCardAndClearsOnReuse() {
        val app = RuntimeEnvironment.getApplication()
        for (scale in listOf(1f, 1.3f, 2f)) {
            val context = app.createConfigurationContext(Configuration(app.resources.configuration).apply {
                fontScale = scale
            })
            val density = context.resources.displayMetrics.density
            fun exact(px: Int) = View.MeasureSpec.makeMeasureSpec(px, View.MeasureSpec.EXACTLY)
            for (height in listOf(80f, 110f, 156f)) {
                val bounds = PreviewBounds(320f, height)
                val sample = NativeWidgetSample(context, bounds, GlassStyleConfig(), false)
                val root = sample.build("digital_pill", 1735727400000L).apply(context, FrameLayout(context))
                val w = (bounds.width * density).roundToInt()
                val h = (height * density).roundToInt()
                root.measure(exact(w), exact(h))
                root.layout(0, 0, w, h)
                val details = root.findViewById<View>(R.id.clock_details)
                val alarm = root.findViewById<TextView>(R.id.clock_alarm)
                assertTrue(details.top > 0 && details.bottom < h)
                assertTrue(alarm.height > 0 && alarm.bottom <= details.height)
                assertEquals(View.VISIBLE, alarm.visibility)
                assertTrue(alarm.contentDescription.isNotBlank())
                val day = root.findViewById<View>(R.id.clock_weekday)
                assertEquals(if (height < 86f * scale) View.GONE else View.VISIBLE, day.visibility)
                sample.build("digital_pill").reapply(context, root)
                assertEquals(View.GONE, alarm.visibility)
                assertEquals(View.VISIBLE, day.visibility)
            }
        }
    }
}
