package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DotDatabase
import com.example.data.DotRepository
import com.example.data.MemoryTrailStore
import com.example.data.SavePresetOutcome
import com.example.engine.DotRenderer
import com.example.model.DotConfig
import com.example.model.DotStyle
import com.example.model.MemoryClusterStyle
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig
import com.example.model.MemoryTrailGenerator
import com.example.model.PresetCatalog
import com.example.model.TelemetryCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoryTrailTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(MemoryTrailStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun generator_producesBoundedOrganicClustersForAllStyles() {
        val dx = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
        val dy = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
        val rad = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
        val alpha = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
        val ring = BooleanArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)

        for (style in MemoryClusterStyle.entries) {
            val point = MemoryPoint(
                id = 1L,
                xFraction = 0.4f,
                yFraction = 0.6f,
                colorInt = 0xFFD71921.toInt(),
                intensity = 0.85f,
                clusterSize = 0.7f,
                seed = 42,
                clusterStyle = style,
            )
            val count = MemoryTrailGenerator.generateOffsets(point, 48f, dx, dy, rad, alpha, ring)
            assertTrue("Expected >= 6 particles for $style", count >= 6)
            assertTrue("Expected <= max particles for $style", count <= MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)

            // Determinism check for identical seed
            val dx2 = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
            val dy2 = FloatArray(MemoryTrailGenerator.MAX_PARTICLES_PER_CLUSTER)
            val count2 = MemoryTrailGenerator.generateOffsets(point, 48f, dx2, dy2, rad, alpha, ring)
            assertEquals(count, count2)
            assertEquals(dx[0], dx2[0], 0.0001f)
            assertEquals(dy[0], dy2[0], 0.0001f)

            // Organic variation check across different seed
            val alt = point.copy(seed = 999)
            MemoryTrailGenerator.generateOffsets(alt, 48f, dx2, dy2, rad, alpha, ring)
            assertNotEquals("Different seeds should vary offsets for $style", dx[1], dx2[1])
        }
    }

    @Test
    fun store_persistsRestoresEnforcesCapAndDeletesPatterns() {
        val cfg = MemoryTrailConfig(
            enabled = true,
            intensity = 0.8f,
            clusterSize = 0.6f,
            opacity = 0.75f,
            maxPatterns = 5,
            glowEnabled = true,
            useAccentColor = true,
            clusterStyle = MemoryClusterStyle.CONSTELLATION,
        )
        MemoryTrailStore.saveConfig(context, cfg)
        assertEquals(cfg, MemoryTrailStore.loadConfig(context))

        val baseDot = DotConfig(memoryTrailConfig = cfg)
        var saved = emptyList<MemoryPoint>()
        for (i in 1..8) {
            val pt = MemoryTrailGenerator.createPoint(
                xFraction = i * 0.1f,
                yFraction = 0.5f,
                config = baseDot,
                nowMs = 1000L + i,
                uniqueId = i.toLong(),
            )
            saved = MemoryTrailStore.appendPoint(context, pt, maxPatterns = cfg.maxPatterns)
        }
        assertEquals("FIFO cap must retain max 5 points", 5, saved.size)
        assertEquals(4L, saved.first().id)
        assertEquals(8L, saved.last().id)

        // Remove single pattern
        val afterRemove = MemoryTrailStore.removePoint(context, 6L)
        assertEquals(4, afterRemove.size)
        assertFalse(afterRemove.any { it.id == 6L })

        // Verify persistence reload
        val reloaded = MemoryTrailStore.loadPoints(context)
        assertEquals(4, reloaded.size)

        // Clear all
        MemoryTrailStore.clearPoints(context)
        assertTrue(MemoryTrailStore.loadPoints(context).isEmpty())
    }

    @Test
    fun dotConfigJson_roundTripsMemoryTrailAndSupportsLegacyJson() {
        // Legacy JSON with no Memory Trail keys
        val legacyJson = """{"style":"STATIC_MATRIX","spacingDp":18.0,"dotSizeRatio":0.25,"backgroundColor":-16777216}"""
        val fromLegacy = DotConfig.fromJson(legacyJson)
        assertEquals(DotStyle.STATIC_MATRIX, fromLegacy.style)
        assertFalse(fromLegacy.memoryTrailConfig.enabled)
        assertTrue(fromLegacy.memoryPoints.isEmpty())

        // Full config with Memory Trail points
        val trailCfg = MemoryTrailConfig(
            enabled = true,
            intensity = 0.68f,
            clusterSize = 0.72f,
            opacity = 0.9f,
            maxPatterns = 16,
            glowEnabled = false,
            useAccentColor = false,
            clusterStyle = MemoryClusterStyle.BLOOM,
        )
        val pt = MemoryTrailGenerator.createPoint(
            xFraction = 0.25f,
            yFraction = 0.75f,
            config = DotConfig(memoryTrailConfig = trailCfg),
            nowMs = 55555L,
            uniqueId = 77L,
        )
        val original = DotConfig(
            style = DotStyle.HALFTONE_WAVE,
            spacingDp = 16f,
            memoryTrailConfig = trailCfg,
            memoryPoints = listOf(pt),
        )
        val restored = DotConfig.fromJson(original.toJson())
        assertEquals(original.style, restored.style)
        assertEquals(original.memoryTrailConfig, restored.memoryTrailConfig)
        assertEquals(1, restored.memoryPoints.size)
        assertEquals(77L, restored.memoryPoints.first().id)
        assertEquals(0.25f, restored.memoryPoints.first().xFraction, 0.001f)
    }

    @Test
    fun renderer_drawsMemoryTrailAcrossAllStylesAndPalettes() {
        val renderer = DotRenderer()
        val bitmap = Bitmap.createBitmap(240, 420, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val trailCfg = MemoryTrailConfig(enabled = true, intensity = 0.85f, clusterSize = 0.65f, opacity = 0.9f)
        val samplePoints = listOf(
            MemoryPoint(1L, 0.3f, 0.35f, 0xFFD71921.toInt(), 0.8f, 0.6f, 11, MemoryClusterStyle.ORBITAL),
            MemoryPoint(2L, 0.7f, 0.65f, 0xFF2C3238.toInt(), 0.9f, 0.5f, 22, MemoryClusterStyle.CONSTELLATION),
        )

        val samplePalettes = listOf(
            PresetCatalog.paletteById("cyber_crimson"),
            PresetCatalog.paletteById("retro_eink"),
            PresetCatalog.paletteById("pastel_sage"),
        )

        for (style in DotStyle.entries) {
            for (palette in samplePalettes) {
                val cfg = DotConfig(
                    style = style,
                    backgroundColor = palette.backgroundColor,
                    dotColor = palette.dotColor,
                    accentColor = palette.accentColor,
                    paletteId = palette.id,
                    memoryTrailConfig = trailCfg,
                    memoryPoints = samplePoints,
                )
                renderer.draw(
                    canvas = canvas,
                    width = bitmap.width.toFloat(),
                    height = bitmap.height.toFloat(),
                    density = 1f,
                    config = cfg,
                    memoryTrailPoints = samplePoints,
                )
            }
        }

        // Verify AMOLED telemetry responds honestly to active Memory Trail
        val baseTelemetry = TelemetryCalculator.compute(DotConfig())
        val trailTelemetry = TelemetryCalculator.compute(
            DotConfig(memoryTrailConfig = trailCfg, memoryPoints = samplePoints),
        )
        assertTrue(trailTelemetry.amoledOffPercent <= baseTelemetry.amoledOffPercent)
        bitmap.recycle()
    }

    @Test
    fun repository_preventsDuplicateVaultEntries() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, DotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = DotRepository(context, db.presetDao())
            val pt = MemoryPoint(1L, 0.5f, 0.5f, 0xFFD71921.toInt(), 0.8f, 0.6f, 101)
            val cfg = DotConfig(
                style = DotStyle.STATIC_MATRIX,
                memoryTrailConfig = MemoryTrailConfig(enabled = true),
                memoryPoints = listOf(pt),
            )

            val first = repo.savePreset("Trail One", cfg)
            val second = repo.savePreset("Trail One Duplicate", cfg)

            assertTrue("First save should succeed", first is SavePresetOutcome.Saved)
            assertTrue("Duplicate save should be detected", second is SavePresetOutcome.AlreadyExists)
            assertEquals(1, repo.savedPresets.first().size)
        } finally {
            db.close()
        }
    }
}
