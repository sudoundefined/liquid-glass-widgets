package com.liquidglass.widgets

import android.app.Application
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.liquidglass.widgets.core.data.*
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.widgets.utility.CalculatorWidget
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class P2QualityTest {
    private fun item(type: String = "tasks") = StylePackItem(
        PortableWidgetProfile(PortableWidgetProfileCodec.SCHEMA, PortableWidgetProfileCodec.VERSION,
            type, PortableGlassAppearance.fromStyle(GlassStyleConfig()), 100)
    )

    @Test fun sameTypeWidgetsRequireUniqueLocalChoices() {
        val pack = StylePackCodec.decode(StylePackCodec.encode(listOf(item(), item())))
        StylePackCodec.checkTargets(pack, listOf(8, 9))
        for (bad in listOf(listOf(0, 9), listOf(8, 8), listOf(8), listOf(8, 9, 10))) {
            assertTrue(runCatching { StylePackCodec.checkTargets(pack, bad) }.isFailure)
        }
    }

    @Test fun noImplicitPersonalDataOrUnknownKeys() {
        val one = item()
        val content = one.copy(profile = one.profile.copy(content = PortableWidgetContent(notes = listOf("private"))))
        for (bad in listOf(emptyList(), List(13) { one }, listOf(content),
            listOf(one.copy(template = StylePackCodec.template(CustomCardTemplateV2()))))) {
            assertTrue(runCatching { StylePackCodec.encode(bad) }.isFailure)
        }
        val raw = StylePackCodec.encode(listOf(one))
        for (bad in listOf(raw.replaceFirst("{", "{\"appWidgetId\":13,"), "[".repeat(40), "x".repeat(256001))) {
            assertTrue(runCatching { StylePackCodec.decode(bad) }.isFailure)
        }
    }

    @Test fun normalizeMeshAndCardWithoutPickerOrSourceIdentity() {
        val card = CustomCardTemplateV2(id = "private_id", name = "private_name", photoUri = "content://private")
        val mesh = MeshWallpaperSpec(id = "private_mesh", name = "private_name")
        val payload = item("custom_builder").copy(template = StylePackCodec.template(card), mesh = StylePackCodec.mesh(mesh))
        val raw = StylePackCodec.encode(listOf(payload))
        assertFalse(raw.contains("private"))
        assertEquals(payload, StylePackCodec.decode(raw).items.single())
        assertTrue(runCatching { StylePackCodec.encode(listOf(payload.copy(template = card))) }.isFailure)
        assertTrue(runCatching {
            StylePackCodec.template(card.copy(blocks = listOf(CustomBlock("img", CustomBlockType.IMAGE))))
        }.isFailure)
        assertTrue(runCatching {
            StylePackCodec.encode(listOf(payload.copy(mesh = mesh.copy(softness = 9f))))
        }.isFailure)
    }

    @Test fun adaptiveForecastKeepsAllSlotsAtNormalSize() {
        assertEquals(5, WidgetDensity.dayCount(150f, 1f))
        assertEquals(6, WidgetDensity.hourCount(250f, 1f))
        assertEquals(3, WidgetDensity.dayCount(150f, 2f))
        assertEquals(3, WidgetDensity.hourCount(250f, 2f))
        assertFalse(WidgetDensity.showRain(124f, 2f))
        assertTrue(WidgetDensity.showRain(124f, 1f))
    }

    @Test fun calculatorHasTwentySeparateMeasuredTargets() {
        val app = RuntimeEnvironment.getApplication()
        val density = app.resources.displayMetrics.density
        val remote = RemoteViews(app.packageName, R.layout.widget_calculator)
        CalculatorWidget.keys.forEach { (id, label) -> remote.setTextViewText(id, label) }
        val root = remote.apply(app, FrameLayout(app))
        for (dp in listOf(210, 250, 310)) {
            val size = (dp * density).toInt()
            val spec = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
            root.measure(spec, spec)
            root.layout(0, 0, size, size)
            val cells = CalculatorWidget.keys.map { (id, _) ->
                val v = root.findViewById<View>(id)
                assertTrue(v.width > 0 && v.height > 0)
                v.left to v.top
            }
            assertEquals(20, cells.distinct().size)
        }
    }
}
