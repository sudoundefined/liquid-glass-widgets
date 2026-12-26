package com.liquidglass.widgets.core.glass

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

/**
 * Hardened image decoder for user-picked content:// URIs.
 * Enforces scheme validation, bounds-only pre-decode, dynamic power-of-2 downsampling,
 * pixel-budget limits, safe exception handling, and intermediate bitmap recycling.
 */
object SafeImageDecoder {

    const val DEFAULT_MAX_DIM_PX = 1024
    const val MAX_PIXELS = 1_048_576L // 1 MP ceiling for widget bitmaps

    fun isSafeContentUri(uriStr: String?): Boolean {
        if (uriStr.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriStr.trim())
            uri.scheme.equals("content", ignoreCase = true) && !uri.authority.isNullOrBlank()
        }.getOrDefault(false)
    }

    /** Pure JVM power-of-2 sample-size calculation keeping decoded dimensions bounded. */
    fun computeInSampleSize(srcW: Int, srcH: Int, maxDimPx: Int): Int {
        if (srcW <= 0 || srcH <= 0 || maxDimPx <= 0) return 1
        var sample = 1
        while ((srcW / sample) > maxDimPx * 2 || (srcH / sample) > maxDimPx * 2 ||
            ((srcW.toLong() / sample) * (srcH.toLong() / sample)) > MAX_PIXELS * 4L
        ) {
            sample *= 2
            if (sample >= 64) break
        }
        return sample
    }

    fun tryPersistReadPermission(context: Context, uri: Uri): Boolean {
        if (!uri.scheme.equals("content", ignoreCase = true)) return false
        return runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Decodes a content:// image URI safely bounded to [maxDimPx] on its longest edge.
     * Returns null on invalid scheme, revoked permission, I/O error, corrupt image, or OOM.
     */
    fun decodeBounded(
        context: Context,
        uriStr: String?,
        maxDimPx: Int = DEFAULT_MAX_DIM_PX
    ): Bitmap? {
        if (!isSafeContentUri(uriStr)) return null
        val uri = runCatching { Uri.parse(uriStr!!.trim()) }.getOrNull() ?: return null
        val safeMax = maxDimPx.coerceIn(64, 1440)

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val openedBounds = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
                true
            } ?: return null
            if (!openedBounds || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, safeMax)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return null

            val longest = maxOf(decoded.width, decoded.height)
            if (longest > safeMax) {
                val ratio = safeMax.toFloat() / longest.toFloat()
                val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled !== decoded && !decoded.isRecycled) decoded.recycle()
                scaled
            } else {
                decoded
            }
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
