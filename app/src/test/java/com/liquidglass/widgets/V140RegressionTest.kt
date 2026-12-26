package com.liquidglass.widgets

import android.graphics.Bitmap
import com.liquidglass.widgets.core.data.PendingProfileDraftStore
import com.liquidglass.widgets.core.data.PortableGlassAppearance
import com.liquidglass.widgets.core.data.PortableWidgetContent
import com.liquidglass.widgets.core.data.PortableWidgetProfile
import com.liquidglass.widgets.core.data.PortableWidgetProfileCodec
import com.liquidglass.widgets.core.data.TaskItem
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.glass.BitmapBudget
import com.liquidglass.widgets.core.glass.BitmapCacheTrimPolicy
import com.liquidglass.widgets.core.glass.FastStackBlur
import com.liquidglass.widgets.core.glass.GlassBitmapCache
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class V140RegressionTest {
    private fun profile(type: String = "tasks", content: PortableWidgetContent? = null) =
        PortableWidgetProfile(PortableWidgetProfileCodec.SCHEMA, PortableWidgetProfileCodec.VERSION,
            type, PortableGlassAppearance.fromStyle(GlassStyleConfig()), 110, content)

    @Test
    fun profileRoundTripAndPersonalContentOptIn() {
        val original = profile(content = PortableWidgetContent("Work", tasks = listOf(TaskItem("One", true))))
        val restored = PortableWidgetProfileCodec.decode(PortableWidgetProfileCodec.encode(original))
        assertEquals(original, restored)
        val target = WidgetConfigOverride(customLabel = "Local", instanceCityName = "Local city",
            photoUris = listOf("content://local/photo"), customTemplateId = "local",
            lastRenderSuccessMs = 123L, opacityPct = 20)
        val onlyStyle = restored.applyTo(target, false)
        assertEquals("Local", onlyStyle.customLabel)
        assertEquals(110, onlyStyle.textScalePct)
        assertNull(onlyStyle.opacityPct)
        assertEquals(target.instanceCityName, onlyStyle.instanceCityName)
        assertEquals(target.photoUris, onlyStyle.photoUris)
        assertEquals(target.customTemplateId, onlyStyle.customTemplateId)
        assertEquals(123L, onlyStyle.lastRenderSuccessMs)
        assertEquals("Work", restored.applyTo(target, true).customLabel)
    }

    @Test
    fun profileNeverCarriesLocalBackdrops() {
        val appearance = PortableGlassAppearance.fromStyle(GlassStyleConfig(wallpaperUri = "content://secret/photo",
            wallpaperBlurEnabled = true, customMeshSpecId = "private-mesh", customMeshSignature = "private-signature"))
        val raw = PortableWidgetProfileCodec.encode(profile().copy(appearance = appearance))
        assertFalse(raw.contains("content://"))
        assertFalse(raw.contains("private-mesh"))
        assertFalse(raw.contains("private-signature"))
        assertNull(appearance.toStyle().wallpaperUri)
        assertNull(appearance.toStyle().customMeshSpecId)
        assertFalse(appearance.toStyle().wallpaperBlurEnabled)
    }

    @Test
    fun rejectsMalformedProfilesAndWrongTypeContent() {
        val raw = PortableWidgetProfileCodec.encode(profile())
        assertTrue(runCatching { PortableWidgetProfileCodec.decode(raw.dropLast(1) + ",\"appWidgetId\":5}") }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.decode(raw.dropLast(1) + ",\"unknown\":" + "[".repeat(40) + "0" + "]".repeat(40) + "}") }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.decode(" ".repeat(256_001)) }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.encode(profile("unknown")) }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.encode(profile("notes", PortableWidgetContent(tasks = listOf(TaskItem("wrong"))))) }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.encode(profile().copy(version = 2)) }.isFailure)
        assertTrue(runCatching { PortableWidgetProfileCodec.encode(profile().copy(textScalePct = 500)) }.isFailure)
    }

    @Test
    fun exactCacheKeysAndTrimNeverRecycleBorrowedBitmap() {
        val cfg = GlassStyleConfig()
        val key = GlassBitmapCache.cardKey(200, 100, 20f, cfg, true, false, 0xff123456.toInt())
        GlassBitmapCache.clear()
        try {
            assertNotEquals(key, key.copy(config = cfg.copy(opacity = cfg.opacity + 0.00001f)))
            assertNotEquals(key, key.copy(densityScale = 2.001f))
            var renders = 0
            val first = GlassBitmapCache.getOrRender(key) {
                renders++
                Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
            }
            assertSame(first, GlassBitmapCache.getOrRender(key) { error("Unexpected cache miss") })
            assertEquals(1, renders)
            GlassBitmapCache.trim(15)
            assertNull(GlassBitmapCache.get(key))
            assertFalse(first.isRecycled)
            // A render that finishes after a clear is returned but not inserted.
            val returned = GlassBitmapCache.getOrRender(key) {
                GlassBitmapCache.clear()
                Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
            }
            assertFalse(returned.isRecycled)
            assertNull(GlassBitmapCache.get(key))
        } finally { GlassBitmapCache.clear() }
    }

    @Test
    fun cacheTrimPolicyAndInvalidBitmapDimensions() {
        assertEquals(1000, BitmapCacheTrimPolicy.targetBytes(5, 1000))
        assertEquals(250, BitmapCacheTrimPolicy.targetBytes(10, 1000))
        assertEquals(0, BitmapCacheTrimPolicy.targetBytes(15, 1000))
        assertEquals(500, BitmapCacheTrimPolicy.targetBytes(20, 1000))
        val dims = BitmapBudget.computeSafeSize(Float.NaN, Float.POSITIVE_INFINITY, Float.NaN)
        assertTrue(dims.width > 0 && dims.height > 0)
        assertTrue(dims.width.toLong() * dims.height <= BitmapBudget.MAX_WIDGET_PIXELS)
        assertTrue(runCatching { FastStackBlur.blurPixels(intArrayOf(1), 2, 2, 5) }.isFailure)
    }

    @Test
    fun packedBlurMatchesReferenceAcrossLookupAndDivisionPaths() {
        val width = 7
        val height = 5
        val pixels = IntArray(width * height) { i -> ((i * 37 and 255) shl 24) or (i * 7919 and 0xffffff) }
        for (radius in listOf(1, 2, 5, 20, 21, 64)) {
            val divisor = (radius + 1) * (radius + 1)
            fun pass(input: IntArray, horizontal: Boolean): IntArray = IntArray(input.size) { i ->
                var rgb = 0
                val x = i % width
                val y = i / width
                for (shift in listOf(0, 8, 16)) {
                    var sum = 0
                    for (d in -radius..radius) {
                        val sx = if (horizontal) (x + d).coerceIn(0, width - 1) else x
                        val sy = if (horizontal) y else (y + d).coerceIn(0, height - 1)
                        sum += ((input[sy * width + sx] ushr shift) and 255) * (radius + 1 - kotlin.math.abs(d))
                    }
                    rgb = rgb or ((sum / divisor) shl shift)
                }
                (input[i] and 0xff000000.toInt()) or rgb
            }
            assertArrayEquals("radius $radius", pass(pass(pixels, true), false),
                FastStackBlur.blurPixels(pixels, width, height, radius))
        }
    }

    @Test
    fun importAndExportRejectDeletedOrUnownedTargetAndPreserveState() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.liquidglass.widgets.core.data.GlassPreferencesRepository(ctx)
        kotlinx.coroutines.test.runTest {
            val initialGlobal = GlassStyleConfig(opacity = 0.42f, cornerRadiusDp = 28f)
            prefs.saveGlassConfig(initialGlobal)
            prefs.saveWidgetOverride(999, WidgetConfigOverride(customLabel = "KeepLocal", opacityPct = 55))

            // Unbound / deleted ID 999 is not owned by any provider in AppWidgetManager
            val p = profile("tasks", PortableWidgetContent("Imported", tasks = listOf(TaskItem("New"))))
            assertTrue(runCatching { prefs.importWidgetProfile(999, p, includeContent = true) }.isFailure)
            assertTrue(runCatching { prefs.exportWidgetProfile(999, "tasks", includeContent = true) }.isFailure)

            // Neither global settings nor existing unrelated override were modified
            assertEquals(initialGlobal, prefs.getGlassConfig())
            assertEquals("KeepLocal", prefs.getWidgetOverride(999).customLabel)
            assertEquals(55, prefs.getWidgetOverride(999).opacityPct)
        }
    }

    @Test
    fun portableProfileRejectsInvalidCropNaNMultibyteAndDuplicateStackSlides() {
        val base = profile("smart_stack")
        // NaN opacity rejected
        assertTrue(runCatching {
            PortableWidgetProfileCodec.encode(
                base.copy(appearance = base.appearance.copy(opacity = Float.NaN))
            )
        }.isFailure)
        // Out-of-bounds crop rejected
        assertTrue(runCatching {
            PortableWidgetProfileCodec.encode(
                base.copy(appearance = base.appearance.copy(crop = com.liquidglass.widgets.core.glass.NormalizedRect(0.8f, 0f, 0.5f, 1f)))
            )
        }.isFailure)
        // Duplicate stack slides rejected
        assertTrue(runCatching {
            val s = com.liquidglass.widgets.core.data.SmartStackConfig.ALL_SLIDES.first()
            PortableWidgetProfileCodec.encode(
                base.copy(content = PortableWidgetContent(stackSlides = listOf(s, s)))
            )
        }.isFailure)
        // Unknown stack slide rejected
        assertTrue(runCatching {
            PortableWidgetProfileCodec.encode(
                base.copy(content = PortableWidgetContent(stackSlides = listOf("not_a_slide")))
            )
        }.isFailure)
        // Multibyte UTF-8 exceeding 256 KB bytes even when char count < 256 KB
        val emoji = "\uD83D\uDE00" // 4 UTF-8 bytes, 2 UTF-16 chars
        val oversizedUtf8 = emoji.repeat(65_000) // 130,000 chars, 260,000 bytes
        assertTrue(oversizedUtf8.length < com.liquidglass.widgets.core.data.BackupValidator.MAX_BACKUP_CHARS)
        assertTrue(oversizedUtf8.toByteArray(Charsets.UTF_8).size > com.liquidglass.widgets.core.data.BackupValidator.MAX_BACKUP_BYTES)
        assertTrue(runCatching { PortableWidgetProfileCodec.decode(oversizedUtf8) }.isFailure)
    }

    @Test
    fun pendingProfileDraftStorePersistsValidatesAndClearsSafely() {
        val tempDir = java.nio.file.Files.createTempDirectory("glasora-draft-test").toFile()
        try {
            // Missing draft returns null cleanly
            assertNull(PendingProfileDraftStore.load(tempDir, "tasks"))

            // Save & reload matching widget type
            val saved = profile("tasks", PortableWidgetContent("Draft", tasks = listOf(TaskItem("Keep"))))
            PendingProfileDraftStore.save(tempDir, saved)
            assertTrue(PendingProfileDraftStore.draftFile(tempDir).isFile)
            assertEquals(saved, PendingProfileDraftStore.load(tempDir, "tasks"))

            // Wrong widget type rejects and removes draft file
            assertNull(PendingProfileDraftStore.load(tempDir, "notes"))
            assertFalse(PendingProfileDraftStore.draftFile(tempDir).exists())

            // Corrupt draft file rejects and deletes itself
            PendingProfileDraftStore.draftFile(tempDir).writeText("{not valid json")
            assertNull(PendingProfileDraftStore.load(tempDir, "tasks"))
            assertFalse(PendingProfileDraftStore.draftFile(tempDir).exists())

            // Explicit clear removes saved draft
            PendingProfileDraftStore.save(tempDir, saved)
            PendingProfileDraftStore.clear(tempDir)
            assertFalse(PendingProfileDraftStore.draftFile(tempDir).exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
