package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.BitmapBudget
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class PhotoFrameWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_photo_frame)
        val gallery = GalleryGlass.matches(config)
        rv.setInt(R.id.widget_root, "setBackgroundResource", if (gallery) R.drawable.bg_gallery_frame else 0)
        val inset = if (gallery) (7 * context.resources.displayMetrics.density).toInt() else 0
        rv.setViewPadding(R.id.pf_image, inset, inset, inset, inset)
        val ov = prefs.getWidgetOverride(appWidgetId)
        val density = context.resources.displayMetrics.density
        val dims = BitmapBudget.computeSafeSize(widthDp, heightDp, density)
        val effScale = dims.width.toFloat() / widthDp.coerceAtLeast(1f)
        val cornerPx = config.cornerRadiusDp * effScale

        var ownsRawPhoto = false
        val rawPhoto = ov.photoUris.takeIf { it.isNotEmpty() }?.let { list ->
            val idx = ov.activePhotoIndex.mod(list.size)
            val decoded = com.liquidglass.widgets.core.glass.SafeImageDecoder.decodeBounded(
                context = context,
                uriStr = list[idx],
                maxDimPx = maxOf(dims.width, dims.height).coerceIn(256, 1024)
            )
            if (decoded != null) ownsRawPhoto = true
            decoded
        } ?: ProceduralWallpaperGenerator.generate("dawn_aurora", dims.width, dims.height)

        val framed = LiquidGlassRenderer.renderFramedPhoto(
            source = rawPhoto,
            targetW = dims.width,
            targetH = dims.height,
            cornerRadiusPx = cornerPx,
            palette = palette,
            densityScale = effScale
        )
        if (ownsRawPhoto && !rawPhoto.isRecycled) {
            rawPhoto.recycle()
        }
        rv.setImageViewBitmap(R.id.pf_image, framed)
        rv.setViewVisibility(R.id.pf_caption,
            if (ov.photoUris.isNotEmpty() && ov.photoCaption.isBlank()) android.view.View.GONE else android.view.View.VISIBLE)
        rv.setTextViewText(
            R.id.pf_caption,
            if (ov.photoUris.isEmpty()) "Tap Studio to pick photos" else ov.photoCaption
        )
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            if (ov.photoUris.size > 1) actionPendingIntent(context, WidgetActionReceiver.ACTION_PHOTO_NEXT, appWidgetId)
            else configPendingIntent(context, appWidgetId)
        )
        return rv
    }
}
