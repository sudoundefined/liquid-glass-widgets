package com.liquidglass.widgets.widgets.media

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

/**
 * Play-Store-safe Media Controls widget using permission-free universal media key
 * events (AudioManager.dispatchMediaKeyEvent) — requires no Notification Listener.
 */
class MediaPlayerWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_media_player)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val active = audio?.isMusicActive == true

        rv.setTextColor(R.id.mp_kicker, palette.accentColor)
        rv.setTextViewText(R.id.mp_title, context.getString(if (active) R.string.widget_ui_playing else R.string.widget_ui_media_title))
        rv.setTextViewText(R.id.mp_artist, context.getString(if (active) R.string.widget_ui_media_active_hint else R.string.widget_ui_media_idle_hint))
        rv.setTextColor(R.id.mp_title, palette.primaryText)
        rv.setViewVisibility(R.id.mp_artist, if (heightDp >= 136f) android.view.View.VISIBLE else android.view.View.GONE)
        rv.setTextColor(R.id.mp_artist, palette.secondaryText)
        rv.setTextColor(R.id.mp_prev, palette.primaryText)
        rv.setTextViewText(R.id.mp_play, if (active) "Ⅱ" else "▶")
        rv.setTextColor(R.id.mp_play, GalleryGlass.ink)
        rv.setTextColor(R.id.mp_next, palette.primaryText)

        val musicIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
        if (musicIntent.resolveActivity(context.packageManager) != null) {
            rv.setOnClickPendingIntent(R.id.mp_title, launchIntentPending(context, musicIntent, appWidgetId * 10 + 9))
        }
        rv.setOnClickPendingIntent(R.id.mp_prev, actionPendingIntent(context, WidgetActionReceiver.ACTION_MEDIA_PREV, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.mp_play, actionPendingIntent(context, WidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.mp_next, actionPendingIntent(context, WidgetActionReceiver.ACTION_MEDIA_NEXT, appWidgetId, requestCodeOffset = 3))
        return rv
    }
}
