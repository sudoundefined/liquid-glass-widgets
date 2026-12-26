package com.liquidglass.widgets.core.glass

import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin StackBlur on ARGB pixel arrays so widget wallpaper cropping works
 * cleanly on Android 14+ without deprecated RenderScript or native libs.
 */
object FastStackBlur {

    fun blurPixels(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        require(width >= 0 && height >= 0 && width.toLong() * height == pixels.size.toLong()) { "Pixel dimensions do not match input" }
        val r = radius.coerceIn(0, 64)
        if (r < 1 || width < 2 || height < 2) return pixels

        val pix = pixels.copyOf()
        val wm = width - 1
        val hm = height - 1
        val wh = width * height
        val div = r + r + 1

        // Intermediate RGB fits in one Int per pixel, not three IntArrays.
        val horizontal = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var x: Int
        var y: Int
        var p: Int
        var yp: Int
        var yi = 0
        var yw = 0

        val vmin = IntArray(max(width, height))
        var divsum = (div + 1) shr 1
        divsum *= divsum
        // Very large radii would allocate a multi-megabyte division table.
        val dv = if (r <= 20) IntArray(256 * divsum) { it / divsum } else null
        fun divide(sum: Int): Int = dv?.get(sum) ?: (sum / divsum)

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = r + 1
        var routsum: Int
        var goutsum: Int
        var boutsum: Int
        var rinsum: Int
        var ginsum: Int
        var binsum: Int

        y = 0
        while (y < height) {
            rinsum = 0; ginsum = 0; binsum = 0
            routsum = 0; goutsum = 0; boutsum = 0
            rsum = 0; gsum = 0; bsum = 0
            for (i in -r..r) {
                p = pix[yi + min(wm, max(i, 0))]
                sir = stack[i + r]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = (p and 0x0000ff)
                rbs = r1 - kotlin.math.abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
            }
            stackpointer = r
            x = 0
            while (x < width) {
                horizontal[yi] = (divide(rsum) shl 16) or (divide(gsum) shl 8) or divide(bsum)

                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - r + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                if (y == 0) vmin[x] = min(x + r + 1, wm)
                p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = (p and 0x0000ff)

                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]

                yi++
                x++
            }
            yw += width
            y++
        }

        x = 0
        while (x < width) {
            rinsum = 0; ginsum = 0; binsum = 0
            routsum = 0; goutsum = 0; boutsum = 0
            rsum = 0; gsum = 0; bsum = 0
            yp = -r * width
            for (i in -r..r) {
                yi = max(0, yp) + x
                sir = stack[i + r]
                val rgb = horizontal[yi]
                sir[0] = (rgb ushr 16) and 255; sir[1] = (rgb ushr 8) and 255; sir[2] = rgb and 255
                rbs = r1 - kotlin.math.abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += width
            }
            yi = x
            stackpointer = r
            y = 0
            while (y < height) {
                pix[yi] = (pix[yi] and -0x1000000) or (divide(rsum) shl 16) or (divide(gsum) shl 8) or divide(bsum)

                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - r + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                if (x == 0) vmin[y] = min(y + r1, hm) * width
                p = x + vmin[y]
                val rgb = horizontal[p]
                sir[0] = (rgb ushr 16) and 255; sir[1] = (rgb ushr 8) and 255; sir[2] = rgb and 255

                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]

                yi += width
                y++
            }
            x++
        }
        return pix
    }

    fun blurBitmap(source: android.graphics.Bitmap, radius: Int): android.graphics.Bitmap {
        if (radius <= 0) return source
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val blurred = blurPixels(pixels, w, h, radius)
        return android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888).also {
            it.setPixels(blurred, 0, w, 0, 0, w, h)
        }
    }
}
