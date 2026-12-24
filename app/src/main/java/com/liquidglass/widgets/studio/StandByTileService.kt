package com.liquidglass.widgets.studio

import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.TileService

/**
 * Quick Settings tile to launch Liquid Glass Bedside Mode in one swipe.
 */
class StandByTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, StandByActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pi = PendingIntent.getActivity(
            this,
            701,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        startActivityAndCollapse(pi)
    }
}
