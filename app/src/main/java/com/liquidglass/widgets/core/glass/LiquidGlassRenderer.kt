package com.liquidglass.widgets.core.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import java.util.Random

/**
 * Renders Liquid Glass surfaces onto Canvas Bitmaps:
 * optional frosted wallpaper crop -> translucent refractive gradient ->
 * caustic top-left sheen -> film grain -> dual Fresnel specular rim -> shadow.
 * Use [renderCardOrNull] when falling back to XML optical drawables on low-memory devices.
 */
object LiquidGlassRenderer {

    @Volatile
    private var cachedGrainTile: Bitmap? = null

    fun renderCardOrNull(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        config: GlassStyleConfig,
        splitCrease: Boolean = false,
        cornerRadiusOverrideDp: Float? = null,
        blurBackdropOverride: Bitmap? = null,
        meshSpec: MeshWallpaperSpec? = null,
        resolvedPalette: GlassPalette? = null
    ): Bitmap? = try {
        renderCard(
            context = context,
            widthDp = widthDp,
            heightDp = heightDp,
            config = config,
            splitCrease = splitCrease,
            cornerRadiusOverrideDp = cornerRadiusOverrideDp,
            blurBackdropOverride = blurBackdropOverride,
            meshSpec = meshSpec,
            resolvedPalette = resolvedPalette
        )
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }

    fun renderCard(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        config: GlassStyleConfig,
        splitCrease: Boolean = false,
        cornerRadiusOverrideDp: Float? = null,
        blurBackdropOverride: Bitmap? = null,
        meshSpec: MeshWallpaperSpec? = null,
        resolvedPalette: GlassPalette? = null
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val dims = BitmapBudget.computeSafeSize(widthDp, heightDp, density)
        val effectiveConfig = if (meshSpec != null) {
            config.copy(customMeshSpecId = meshSpec.id, customMeshSignature = meshSpec.contentSignature())
        } else {
            config
        }
        val palette = resolvedPalette ?: GlassPaletteResolver.resolve(context, effectiveConfig, meshSpec = meshSpec)
        val safeWidth = widthDp.takeIf { it.isFinite() }?.coerceIn(72f, 460f) ?: 160f
        val effScale = dims.width.toFloat() / safeWidth
        val cornerDp = (cornerRadiusOverrideDp ?: effectiveConfig.cornerRadiusDp)
            .takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 24f
        val cornerPx = (cornerDp * effScale).coerceAtMost(minOf(dims.width, dims.height) * 0.48f)

        // User-selected content is decoded again so revoking URI access cannot expose a cached photo.
        val cacheKey = if (blurBackdropOverride == null && effectiveConfig.wallpaperUri.isNullOrBlank()) {
            GlassBitmapCache.cardKey(
                width = dims.width,
                height = dims.height,
                cornerRadiusPx = cornerPx,
                config = effectiveConfig,
                isDark = palette.isDark,
                splitCrease = splitCrease,
                accentColor = palette.accentColor,
                densityScale = effScale,
                palette = palette
            )
        } else null

        // If the wallpaper grant was revoked or a backdrop was explicitly supplied,
        // render fresh. Never store user photo pixels in this process cache.
        val render = drawCard@{
            // This branch participates in the same size budget, cache, and OOM fallback.
            if (blurBackdropOverride == null && !splitCrease && GalleryGlass.matches(effectiveConfig)) {
                return@drawCard GalleryGlass.render(dims.width, dims.height, effScale)
            }
            val backdrop = blurBackdropOverride ?: if (effectiveConfig.wallpaperBlurEnabled) {
                loadBlurredBackdrop(context, effectiveConfig, dims.width, dims.height, meshSpec)
            } else null
            try {
                renderCardBitmap(
                    width = dims.width,
                    height = dims.height,
                    cornerRadiusPx = cornerPx,
                    palette = palette,
                    config = effectiveConfig,
                    densityScale = effScale,
                    splitCrease = splitCrease,
                    blurredBackdrop = backdrop
                )
            } finally {
                if (backdrop != null && blurBackdropOverride == null && !backdrop.isRecycled) {
                    backdrop.recycle()
                }
            }
        }
        return if (cacheKey != null) GlassBitmapCache.getOrRender(cacheKey, render) else render()
    }

    fun renderCardBitmap(
        width: Int,
        height: Int,
        cornerRadiusPx: Float,
        palette: GlassPalette,
        config: GlassStyleConfig,
        densityScale: Float = 2f,
        splitCrease: Boolean = false,
        blurredBackdrop: Bitmap? = null
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val shadowPad = (3.5f * densityScale).coerceIn(2f, 10f)
        val rect = RectF(shadowPad, shadowPad * 0.7f, width - shadowPad, height - shadowPad * 1.2f)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }

        // 1. Dual-pass soft ambient + contact drop shadow
        val ambientShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.TRANSPARENT
            setShadowLayer(
                shadowPad * 1.9f,
                0f,
                shadowPad * 0.85f,
                palette.shadowColor
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, ambientShadowPaint)
        val contactShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.TRANSPARENT
            setShadowLayer(
                shadowPad * 0.7f,
                0f,
                shadowPad * 0.35f,
                GlassPaletteResolver.withAlpha(Color.BLACK, if (palette.isDark) 0.36f else 0.14f)
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, contactShadowPaint)

        // 2. Clipped interior glass layers
        canvas.save()
        canvas.clipPath(clipPath)

        // 2a. Optional frosted wallpaper crop
        if (blurredBackdrop != null) {
            val src = Rect(0, 0, blurredBackdrop.width, blurredBackdrop.height)
            canvas.drawBitmap(blurredBackdrop, src, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // 2b. Base translucent diagonal refractive fill
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(palette.fillTop, palette.fillMid, palette.fillBottom),
                floatArrayOf(0f, 0.44f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, fillPaint)

        // 2b2. Adaptive Smart Contrast readability scrim (Phase 3)
        if (Color.alpha(palette.contrastScrimColor) > 0) {
            canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.contrastScrimColor })
        }

        // 2c. Top-left curved caustic sheen
        val causticRadius = maxOf(rect.width(), rect.height()) * 0.68f
        val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.left + rect.width() * 0.16f,
                rect.top + rect.height() * 0.06f,
                causticRadius,
                intArrayOf(palette.sheenColor, GlassPaletteResolver.withAlpha(Color.WHITE, 0.04f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, causticPaint)

        // 2d. Subtle chromatic dispersion lens bounce (cool cyan bottom-right + faint warm top-right)
        val counterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.right - rect.width() * 0.10f,
                rect.bottom - rect.height() * 0.06f,
                causticRadius * 0.58f,
                intArrayOf(
                    GlassPaletteResolver.withAlpha(palette.accentColor, if (palette.isDark) 0.18f else 0.12f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, counterPaint)
        val warmBouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.right - rect.width() * 0.22f,
                rect.top + rect.height() * 0.14f,
                causticRadius * 0.40f,
                intArrayOf(
                    GlassPaletteResolver.withAlpha(Color.rgb(255, 226, 198), if (palette.isDark) 0.08f else 0.14f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, warmBouncePaint)

        // 2e. Subtle film grain texture to eliminate gradient banding
        if (config.grainEnabled) {
            val grainTile = getOrCreateGrainTile()
            val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(grainTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                alpha = if (palette.isDark) 11 else 8
            }
            canvas.drawRect(rect, grainPaint)
        }

        // 2f. Thin top inner highlight ribbon (liquid lens thickness)
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.top + rect.height() * 0.22f,
                intArrayOf(palette.innerBevel, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.22f, ribbonPaint)

        // 2g. Optional flip clock horizontal split crease
        if (splitCrease) {
            val midY = rect.centerY()
            canvas.drawLine(
                rect.left, midY, rect.right, midY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (palette.isDark) Color.argb(120, 0, 0, 0) else Color.argb(46, 0, 0, 0)
                    strokeWidth = (1.2f * densityScale).coerceAtLeast(1.5f)
                }
            )
            canvas.drawLine(
                rect.left, midY + (1.2f * densityScale), rect.right, midY + (1.2f * densityScale),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = GlassPaletteResolver.withAlpha(Color.WHITE, if (palette.isDark) 0.20f else 0.45f)
                    strokeWidth = (0.75f * densityScale).coerceAtLeast(1f)
                }
            )
        }

        canvas.restore()

        // 3. Outer directional Fresnel specular rim stroke
        val rimStroke = (1.5f * densityScale).coerceIn(1.5f, 4.5f)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimStroke
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(palette.rimBright, palette.rimSubtle, palette.rimBottom),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val rimInset = rimStroke * 0.5f
        val rimRect = RectF(rect.left + rimInset, rect.top + rimInset, rect.right - rimInset, rect.bottom - rimInset)
        canvas.drawRoundRect(rimRect, cornerRadiusPx - rimInset, cornerRadiusPx - rimInset, rimPaint)

        // 4. Inner micro-bevel ring
        val innerInset = rimStroke * 1.45f
        val innerRect = RectF(
            rect.left + innerInset, rect.top + innerInset,
            rect.right - innerInset, rect.bottom - innerInset
        )
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (0.65f * densityScale).coerceIn(0.8f, 1.8f)
            color = GlassPaletteResolver.withAlpha(palette.innerBevel, 0.65f)
        }
        canvas.drawRoundRect(
            innerRect,
            (cornerRadiusPx - innerInset).coerceAtLeast(4f),
            (cornerRadiusPx - innerInset).coerceAtLeast(4f),
            innerPaint
        )

        return bmp
    }

    /**
     * Rounds a user photo bitmap into a frosted squircle with a crisp specular glass rim.
     */
    fun renderFramedPhoto(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        cornerRadiusPx: Float,
        palette: GlassPalette,
        densityScale: Float = 2f
    ): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val pad = (3f * densityScale).coerceIn(2f, 8f)
        val rect = RectF(pad, pad, targetW - pad, targetH - pad)
        val clip = Path().apply { addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clip)
        // Center-crop scale
        val srcRatio = source.width.toFloat() / source.height.coerceAtLeast(1)
        val dstRatio = rect.width() / rect.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (source.height * dstRatio).toInt()
            val x = (source.width - cropW) / 2
            Rect(x, 0, x + cropW, source.height)
        } else {
            val cropH = (source.width / dstRatio).toInt()
            val y = (source.height - cropH) / 2
            Rect(0, y, source.width, y + cropH)
        }
        canvas.drawBitmap(source, srcRect, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        // Bottom caption readability scrim
        canvas.drawRect(
            rect.left, rect.bottom - rect.height() * 0.34f, rect.right, rect.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.bottom - rect.height() * 0.34f, rect.left, rect.bottom,
                    Color.TRANSPARENT, Color.argb(145, 8, 10, 18), Shader.TileMode.CLAMP
                )
            }
        )
        canvas.restore()

        // Specular rim around photo
        val stroke = (2f * densityScale).coerceIn(2f, 5f)
        canvas.drawRoundRect(
            RectF(rect.left + stroke / 2f, rect.top + stroke / 2f, rect.right - stroke / 2f, rect.bottom - stroke / 2f),
            cornerRadiusPx, cornerRadiusPx,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(palette.rimBright, palette.rimSubtle, palette.rimBottom),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        return out
    }

    private fun loadBlurredBackdrop(
        context: Context,
        config: GlassStyleConfig,
        targetW: Int,
        targetH: Int,
        meshSpec: MeshWallpaperSpec? = null
    ): Bitmap? {
        var ownedRaw: Bitmap? = null
        var small: Bitmap? = null
        var result: Bitmap? = null
        return try {
            val raw = when {
                meshSpec != null ->
                    ProceduralWallpaperGenerator.generateMesh(meshSpec, 540, 1170)
                !config.proceduralWallpaperId.isNullOrBlank() ->
                    ProceduralWallpaperGenerator.generate(config.proceduralWallpaperId, 540, 1170)
                !config.wallpaperUri.isNullOrBlank() ->
                    (SafeImageDecoder.decodeBounded(context, config.wallpaperUri, 1024) ?: return null)
                        .also { ownedRaw = it }
                else -> return null
            }
            val r = config.cropRect.clamped()
            val cropX = (r.left * raw.width).toInt().coerceIn(0, raw.width - 1)
            val cropY = (r.top * raw.height).toInt().coerceIn(0, raw.height - 1)
            val cropW = (r.width * raw.width).toInt().coerceIn(1, raw.width - cropX)
            val cropH = (r.height * raw.height).toInt().coerceIn(1, raw.height - cropY)
            val smallW = (targetW / 3).coerceIn(64, 240)
            val smallH = (targetH / 3).coerceIn(48, 240)
            // Draw the source region directly into the small blur buffer.
            // No full-size intermediate cropped bitmap is allocated.
            val buffer = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
            small = buffer
            Canvas(buffer).drawBitmap(
                raw,
                Rect(cropX, cropY, cropX + cropW, cropY + cropH),
                Rect(0, 0, smallW, smallH),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            val blurRadius = (config.blurRadiusPx / 3f).toInt().coerceIn(2, 20)
            FastStackBlur.blurBitmap(buffer, blurRadius).also { result = it }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } finally {
            // Raw procedural bitmaps belong to their cache. Only recycle private allocations.
            small?.takeIf { it !== result && !it.isRecycled }?.recycle()
            ownedRaw?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    @Synchronized
    private fun getOrCreateGrainTile(): Bitmap {
        cachedGrainTile?.let { if (!it.isRecycled) return it }
        val size = 64
        val rng = Random(42L)
        val tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val v = rng.nextInt(256)
            pixels[i] = Color.argb(255, v, v, v)
        }
        tile.setPixels(pixels, 0, size, 0, 0, size, size)
        cachedGrainTile = tile
        return tile
    }
}
