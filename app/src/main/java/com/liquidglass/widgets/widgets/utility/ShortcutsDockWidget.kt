package com.liquidglass.widgets.widgets.utility

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.MainActivity
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider

class ShortcutsDockWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_shortcuts_dock)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 28f, resolvedPalette = palette)

        val gallery = GalleryGlass.matches(config)
        rv.setInt(R.id.sc_icon_1, "setColorFilter", palette.accentColor)
        rv.setInt(R.id.sc_icon_2, "setColorFilter", if (gallery) GalleryGlass.blue else palette.primaryText)
        rv.setInt(R.id.sc_icon_3, "setColorFilter", if (gallery) GalleryGlass.gold else palette.primaryText)
        rv.setInt(R.id.sc_icon_4, "setColorFilter", palette.primaryText)

        val fallback = Intent(context, MainActivity::class.java)
        val dial = Intent(Intent.ACTION_DIAL).takeIf { it.resolveActivity(context.packageManager) != null } ?: fallback
        val cam = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).takeIf { it.resolveActivity(context.packageManager) != null } ?: fallback
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).takeIf { it.resolveActivity(context.packageManager) != null } ?: fallback

        rv.setOnClickPendingIntent(R.id.sc_1, launchIntentPending(context, dial, appWidgetId * 10 + 1))
        rv.setOnClickPendingIntent(R.id.sc_2, launchIntentPending(context, cam, appWidgetId * 10 + 2))
        rv.setOnClickPendingIntent(R.id.sc_3, launchIntentPending(context, web, appWidgetId * 10 + 3))
        rv.setOnClickPendingIntent(R.id.sc_4, launchIntentPending(context, Intent(context, MainActivity::class.java), appWidgetId * 10 + 4))
        return rv
    }
}
