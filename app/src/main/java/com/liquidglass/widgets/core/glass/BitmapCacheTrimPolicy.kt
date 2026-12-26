package com.liquidglass.widgets.core.glass

/**
 * The running-low/critical callbacks use values 10/15, below UI_HIDDEN (20).
 * Trim references only; bitmaps may still be held by a launcher or Compose.
 */
object BitmapCacheTrimPolicy {
    fun targetBytes(level: Int, maximum: Int): Int = when {
        level >= 60 || level == 15 -> 0
        level >= 40 || level == 10 -> maximum / 4
        level >= 20 -> maximum / 2
        else -> maximum
    }
}
