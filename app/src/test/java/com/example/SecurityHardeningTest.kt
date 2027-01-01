package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DotDatabase
import com.example.data.DotRepository
import com.example.data.MemoryTrailStore
import com.example.data.SavePresetOutcome
import com.example.engine.AtmosphereProcessor
import com.example.engine.WallpaperExporter
import com.example.model.DotConfig
import com.example.model.DotStyle
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig
import com.example.model.MemoryTrailGenerator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityHardeningTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(MemoryTrailStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun atmosphereProcessor_rejectsNonContentSchemesAndBadMimeTypes() = runTest {
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("file:///etc/passwd"))
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("http://example.com/img.png"))
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("https://example.com/img.jpg"))
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("android.resource://com.example/drawable/x"))
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("content://media/bad\u0000uri"))
        assertFalse(AtmosphereProcessor.isValidContentUriSyntax("content://" + "a".repeat(2100)))
        assertTrue(AtmosphereProcessor.isValidContentUriSyntax("content://media/picker/0/123"))

        assertFalse(AtmosphereProcessor.isAllowedMimeType(null))
        assertFalse(AtmosphereProcessor.isAllowedMimeType(""))
        assertFalse(AtmosphereProcessor.isAllowedMimeType("image/svg+xml"))
        assertFalse(AtmosphereProcessor.isAllowedMimeType("text/html"))
        assertFalse(AtmosphereProcessor.isAllowedMimeType("application/pdf"))
        assertTrue(AtmosphereProcessor.isAllowedMimeType("image/jpeg"))
        assertTrue(AtmosphereProcessor.isAllowedMimeType("IMAGE/PNG"))
        assertTrue(AtmosphereProcessor.isAllowedMimeType("image/webp"))

        assertFalse(AtmosphereProcessor.isAllowedImageUri(context, Uri.parse("file:///sdcard/test.jpg")))
        assertNull(AtmosphereProcessor.load(context, "arch", "file:///etc/passwd"))
        assertNull(AtmosphereProcessor.load(context, "arch", "https://example.com/x.png"))
    }

    @Test
    fun atmosphereProcessor_rejectsExtremeOrZeroDimensions() {
        assertFalse(AtmosphereProcessor.isSafeDimensions(0, 100))
        assertFalse(AtmosphereProcessor.isSafeDimensions(-10, 100))
        assertFalse(AtmosphereProcessor.isSafeDimensions(20_000, 100))
        assertFalse(AtmosphereProcessor.isSafeDimensions(12_000, 12_000)) // > 100M pixels
        assertTrue(AtmosphereProcessor.isSafeDimensions(4032, 3024))
        assertTrue(AtmosphereProcessor.calculateInSampleSize(0, 0, 360) == 1)
        assertTrue(AtmosphereProcessor.calculateInSampleSize(16_384, 16_384, 360) >= 16)
    }

    @Test
    fun dotConfigFromJson_neutralizesMalformedValuesOversizedPayloadsAndBadUris() {
        val malformedJson = """
            {
              "style": "INVALID_STYLE",
              "spacingDp": "NaN",
              "dotSizeRatio": -999,
              "wavePhase": 999,
              "contrast": "Infinity",
              "accentDensity": 5.0,
              "atmosphereSourceId": "../etc/passwd",
              "atmosphereCustomUri": "file:///sdcard/secret.png",
              "paletteId": "bad;drop table"
            }
        """.trimIndent()
        val cfg = DotConfig.fromJson(malformedJson)
        assertEquals(DotStyle.STATIC_MATRIX, cfg.style)
        assertTrue(cfg.spacingDp.isFinite())
        assertTrue(cfg.dotSizeRatio in 0.12f..0.92f)
        assertTrue(cfg.wavePhase in 0f..1f)
        assertTrue(cfg.contrast.isFinite())
        assertTrue(cfg.accentDensity in 0f..0.12f)
        assertEquals("arch", cfg.atmosphereSourceId)
        assertEquals("cyber_crimson", cfg.paletteId)
        assertNull(cfg.atmosphereCustomUri)

        // JSON null literal must become Kotlin null, not string "null"
        val nullUriCfg = DotConfig.fromJson("""{"atmosphereCustomUri": null}""")
        assertNull(nullUriCfg.atmosphereCustomUri)

        // Valid content:// URI stays intact
        val validUri = "content://media/picker/0/42"
        val validCfg = DotConfig.fromJson("""{"atmosphereCustomUri": "$validUri"}""")
        assertEquals(validUri, validCfg.atmosphereCustomUri)

        // Oversized payload safely returns default DotConfig
        val hugePayload = "{" + " ".repeat(DotConfig.MAX_CONFIG_JSON_LENGTH + 16) + "}"
        assertEquals(DotConfig(), DotConfig.fromJson(hugePayload))
    }

    @Test
    fun memoryPoint_sanitizesNonFiniteValuesAndCapsArrayLength() {
        val point = MemoryTrailGenerator.createPoint(
            xFraction = Float.NaN,
            yFraction = Float.POSITIVE_INFINITY,
            config = DotConfig(
                memoryTrailConfig = MemoryTrailConfig(
                    enabled = true,
                    intensity = Float.NaN,
                    clusterSize = Float.NEGATIVE_INFINITY,
                ),
            ),
            nowMs = 1000L,
        )
        assertTrue(point.xFraction in 0f..1f)
        assertTrue(point.yFraction in 0f..1f)
        assertTrue(point.intensity in 0.1f..1f)
        assertTrue(point.clusterSize in 0.15f..1f)

        val many = (1..120).map { i ->
            MemoryPoint(
                id = i.toLong(),
                xFraction = 0.5f,
                yFraction = 0.5f,
                colorInt = 0xFFD71921.toInt(),
                intensity = 0.7f,
                clusterSize = 0.5f,
                seed = i,
            )
        }
        val json = MemoryPoint.listToJson(many)
        val parsed = MemoryPoint.listFromJson(json)
        assertEquals(MemoryPoint.MAX_RETAINED_POINTS, parsed.size)
        assertEquals(120L, parsed.last().id)

        val oversized = "[" + "{}".repeat(MemoryPoint.MAX_POINTS_JSON_LENGTH) + "]"
        assertTrue(MemoryPoint.listFromJson(oversized).isEmpty())
    }

    @Test
    fun memoryTrailStore_enforcesRetentionCapEvenWithoutExplicitMax() {
        val many = (1..90).map { i ->
            MemoryPoint(
                id = i.toLong(),
                xFraction = 0.25f,
                yFraction = 0.75f,
                colorInt = 0xFFD71921.toInt(),
                intensity = 0.8f,
                clusterSize = 0.5f,
                seed = i,
            )
        }
        MemoryTrailStore.savePoints(context, many)
        val loaded = MemoryTrailStore.loadPoints(context)
        assertEquals(MemoryPoint.MAX_RETAINED_POINTS, loaded.size)
        assertEquals(90L, loaded.last().id)
    }

    @Test
    fun repository_sanitizesPresetNamesAndChecksUriReferences() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, DotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = DotRepository(context, db.presetDao())
            val customUri = "content://media/picker/0/99"
            val cfg = DotConfig(
                style = DotStyle.ATMOSPHERE_PHOTO,
                atmosphereCustomUri = customUri,
            )
            val outcome = repo.savePreset("Line1\nLine2\u0000" + "X".repeat(80), cfg)
            assertTrue(outcome is SavePresetOutcome.Saved)
            assertTrue(repo.isCustomUriReferenced(customUri))
            assertFalse(repo.isCustomUriReferenced("content://media/picker/0/other"))

            val dupOutcome = repo.savePreset("Another Name", cfg)
            assertTrue(dupOutcome is SavePresetOutcome.AlreadyExists)
            val savedName = (dupOutcome as SavePresetOutcome.AlreadyExists).existing.name
            assertTrue(savedName.length <= DotRepository.MAX_PRESET_NAME_LENGTH)
            assertFalse(savedName.contains('\n'))
            assertFalse(savedName.contains('\u0000'))
        } finally {
            db.close()
        }
    }

    @Test
    fun wallpaperExporter_sanitizesTraversalAndLongFilenames() {
        assertEquals("etc_passwd", WallpaperExporter.sanitizeExportLabel("../../etc/passwd"))
        assertEquals("matrix", WallpaperExporter.sanitizeExportLabel("///...\\"))
        val longSanitized = WallpaperExporter.sanitizeExportLabel("A".repeat(120))
        assertTrue(longSanitized.length <= 40)
        assertTrue(longSanitized.all { it in 'a'..'z' || it in '0'..'9' || it == '_' })
    }

    @Test
    fun manifest_enforcesBindWallpaperBackupOffAndLeastPrivilegePermissions() {
        val pm = context.packageManager
        val pkgName = context.packageName
        val appInfo = pm.getApplicationInfo(pkgName, 0)
        // Auto Backup must be disabled for strict local-only privacy
        assertEquals(0, appInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)

        val pkgInfo = pm.getPackageInfo(
            pkgName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES,
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(perms.contains("android.permission.INTERNET"))
        assertFalse(perms.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(perms.contains("android.permission.MANAGE_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.CAMERA"))
        assertFalse(perms.contains("android.permission.RECORD_AUDIO"))
        assertFalse(perms.contains("android.permission.ACCESS_FINE_LOCATION"))
        assertTrue(perms.contains("android.permission.SET_WALLPAPER"))

        val wallpaperService = pkgInfo.services?.firstOrNull {
            it.name == "com.example.wallpaper.DotMatrixWallpaperService"
        }
        assertNotNull(wallpaperService)
        assertTrue(wallpaperService!!.exported)
        assertEquals("android.permission.BIND_WALLPAPER", wallpaperService.permission)
    }
}
