package com.liquidglass.widgets.studio.components

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.AndroidView
import com.liquidglass.widgets.core.data.ConfigHierarchyResolver
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SmartStackConfig
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetOwnershipValidator
import com.liquidglass.widgets.core.data.WidgetPickerPreview
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.RefreshOnResume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val previewSlots = Semaphore(2)

/** Keep the launcher aspect ratio. Child measurement is independent of the catalog column width. */
internal class WidgetPreviewHost(context: Context) : ViewGroup(context) {
    private var source: RemoteViews? = null
    private var naturalWidth = 1
    private var naturalHeight = 1

    init {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        descendantFocusability = FOCUS_BLOCK_DESCENDANTS
    }

    // A nested control (e.g. a calculator key) must never steal taps or swipes from the card.
    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean = false

    fun show(views: RemoteViews?, bounds: PreviewBounds, fallback: Int) {
        if (views === source && childCount != 0) return
        val child = try {
            views?.apply(context, this)
        } catch (error: RuntimeException) {
            Log.w("WidgetPreview", "Cannot inflate preview layout", error)
            null
        }
        val density = resources.displayMetrics.density
        naturalWidth = (bounds.width * density).roundToInt()
        naturalHeight = (bounds.height * density).roundToInt()
        removeAllViews()
        source = views
        if (child != null) addView(child)
        else if (fallback != 0) View.inflate(context, fallback, this)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(resolveSize(naturalWidth, widthMeasureSpec), resolveSize(naturalHeight, heightMeasureSpec))
        getChildAt(0)?.measure(
            MeasureSpec.makeMeasureSpec(naturalWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(naturalHeight, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val child = getChildAt(0) ?: return
        val fit = minOf(width.toFloat() / naturalWidth, height.toFloat() / naturalHeight)
        child.layout(0, 0, naturalWidth, naturalHeight)
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = fit
        child.scaleY = fit
        child.translationX = (width - naturalWidth * fit) / 2f
        child.translationY = (height - naturalHeight * fit) / 2f
    }
}

private data class SampleFrame(val views: RemoteViews?, val bounds: PreviewBounds)

private fun measuredBounds(context: Context, id: Int, fallback: PreviewBounds): PreviewBounds {
    val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(id)
    // Match BaseGlassWidgetProvider's primary orientation and cap outlier OEM dimensions.
    val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
    val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
    if (w <= 0 || h <= 0) return fallback
    return PreviewBounds(w.coerceIn(110, 460).toFloat(), h.coerceIn(56, 460).toFloat())
}

@Composable
internal fun WidgetLibraryMiniPreview(
    widgetId: String,
    glassConfig: GlassStyleConfig,
    modifier: Modifier = Modifier,
    size: String? = null,
    instance: WidgetConfigOverride? = null,
    instanceId: Int? = null,
    testMaterial: Boolean = false
) {
    val entry = remember(widgetId) { WidgetRegistry.resolveByIdOrAlias(widgetId) } ?: return
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val bounds = PreviewBounds.forSize(size ?: entry.supportedSizes.first())
    val repository = remember(context) { GlassPreferencesRepository(context.applicationContext) }
    val fallback = WidgetPickerPreview.layout(entry.providerClass)
    var generation by remember { mutableIntStateOf(0) }
    // Wait for the initial lifecycle callback instead of rendering twice on entry.
    RefreshOnResume { generation++ }
    key(entry.id, bounds, instanceId) {
        val sample by produceState<SampleFrame?>(null, glassConfig, instance, testMaterial, generation, size,
            config.fontScale, config.uiMode, config.locales) {
            if (generation == 0) return@produceState
            value = try {
                withContext(Dispatchers.Default) {
                    previewSlots.withPermit {
                        val owned = instanceId?.takeIf {
                            WidgetOwnershipValidator.isOwnedWidget(context, it, entry.providerClass)
                        }
                        // Pure material swatches need no preferences. Read all other inputs together.
                        val needsClock = when (entry.id) {
                            "analog_clock", "digital_pill", "world_clock", "flip_date", "smart_stack", "custom_builder" -> true
                            else -> false
                        }
                        val prefs = if (!testMaterial || needsClock || owned != null ||
                            !glassConfig.customMeshSpecId.isNullOrBlank()
                        ) repository.widgetPreferencesSnapshot() else null
                        val draft = instance ?: owned?.let { prefs?.getWidgetOverride(it) }
                        val dimensions = if (owned != null && size == null) measuredBounds(context, owned, bounds) else bounds
                        val style = if (testMaterial) glassConfig else ConfigHierarchyResolver.resolve(
                            draft, prefs?.getTypeDefault(entry.id), glassConfig
                        ).config
                        val mesh = prefs?.getMeshSpecById(style.customMeshSpecId)
                        val use24 = needsClock && prefs?.getUnitsConfig()?.use24HourClock == true
                        val alarm = if (entry.id == "digital_pill") {
                            context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
                        } else null
                        val stack = when {
                            entry.id != "smart_stack" || prefs == null -> SmartStackConfig()
                            owned != null -> prefs.getSmartStackConfig(owned)
                            else -> prefs.getSmartStackConfig()
                        }
                        val views = NativeWidgetSample(
                            context, dimensions, style, use24, draft ?: WidgetConfigOverride(), mesh, stack
                        ).build(entry.id, alarm)
                        SampleFrame(views, dimensions)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("WidgetPreview", "Using gallery fallback for ${entry.id}", error)
                SampleFrame(null, bounds)
            }
        }
        AndroidView(
            factory = { WidgetPreviewHost(it) },
            modifier = modifier.fillMaxSize().clearAndSetSemantics { },
            update = { host -> sample?.let { host.show(it.views, it.bounds, fallback) } }
        )
    }
}
