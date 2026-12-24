package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.BitmapBudget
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
        val ov = prefs.getWidgetOverride(appWidgetId)
        val density = context.resources.displayMetrics.density
        val dims = BitmapBudget.computeSafeSize(widthDp, heightDp, density)
        val effScale = dims.width.toFloat() / widthDp.coerceAtLeast(1f)
        val cornerPx = config.cornerRadiusDp * effScale

        val rawPhoto = ov.photoUris.takeIf { it.isNotEmpty() }?.let { list ->
            val idx = ov.activePhotoIndex.mod(list.size)
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(list[idx]))?.use { s ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(s, null, opts)
                }
            }.getOrNull()
        } ?: ProceduralWallpaperGenerator.generate("dawn_aurora", dims.width, dims.height)

        val framed = LiquidGlassRenderer.renderFramedPhoto(
            source = rawPhoto,
            targetW = dims.width,
            targetH = dims.height,
            cornerRadiusPx = cornerPx,
            palette = palette,
            densityScale = effScale
        )
        rv.setImageViewBitmap(R.id.pf_image, framed)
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
