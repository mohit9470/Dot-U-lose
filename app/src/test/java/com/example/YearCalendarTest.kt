package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import com.example.engine.DotRenderer
import com.example.model.CalendarLayout
import com.example.model.DotConfig
import com.example.model.DotShape
import com.example.model.DotStyle
import com.example.model.MemoryClusterStyle
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig
import com.example.model.PresetCatalog
import com.example.model.YearCalendarCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YearCalendarTest {

    @Test
    fun calculator_handlesLeapAndNonLeapYearsAccurately() {
        assertTrue(YearCalendarCalculator.isLeapYear(2024))
        assertFalse(YearCalendarCalculator.isLeapYear(2026))
        assertEquals(366, YearCalendarCalculator.daysPerMonthFor(2024).sum())
        assertEquals(29, YearCalendarCalculator.daysPerMonthFor(2024)[1])
        assertEquals(365, YearCalendarCalculator.daysPerMonthFor(2026).sum())
        assertEquals(28, YearCalendarCalculator.daysPerMonthFor(2026)[1])

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15)
        }
        val info = YearCalendarCalculator.compute(cal)
        assertEquals(2026, info.year)
        assertEquals(74, info.dayOfYear)
        assertEquals(365, info.totalDays)
        assertEquals(291, info.daysRemaining)
        assertEquals("2026 · DAY 74/365 · 20%", YearCalendarCalculator.formatSummary(info))
    }

    @Test
    fun dotConfig_roundTripsCalendarFieldsAndLegacyJson() {
        val legacy = DotConfig.fromJson("""{"style":"STATIC_MATRIX","spacingDp":16.0}""")
        assertEquals(CalendarLayout.GRID, legacy.calendarLayout)
        assertTrue(legacy.calendarHighlightToday)
        assertTrue(legacy.calendarShowLabel)
        assertFalse(legacy.calendarAccentFill)

        val original = DotConfig(
            style = DotStyle.YEAR_CALENDAR,
            calendarLayout = CalendarLayout.MONTHS,
            calendarHighlightToday = false,
            calendarShowLabel = true,
            calendarAccentFill = true,
        )
        val restored = DotConfig.fromJson(original.toJson())
        assertEquals(DotStyle.YEAR_CALENDAR, restored.style)
        assertEquals(CalendarLayout.MONTHS, restored.calendarLayout)
        assertFalse(restored.calendarHighlightToday)
        assertTrue(restored.calendarShowLabel)
        assertTrue(restored.calendarAccentFill)
    }

    @Test
    fun renderer_drawsBothCalendarLayoutsAcrossPalettesAndShapes() {
        val renderer = DotRenderer()
        val bitmap = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cal = Calendar.getInstance().apply { set(2026, Calendar.JUNE, 30) }
        val progress = YearCalendarCalculator.compute(cal)
        val memoryPoints = listOf(
            MemoryPoint(1L, 0.25f, 0.25f, 0xFFD71921.toInt(), 0.8f, 0.6f, 77, MemoryClusterStyle.ORBITAL),
        )

        val palettes = listOf(
            PresetCatalog.paletteById("cyber_crimson"),
            PresetCatalog.paletteById("retro_eink"),
            PresetCatalog.paletteById("pastel_sage"),
        )

        for (layout in CalendarLayout.entries) {
            for (palette in palettes) {
                val cfg = DotConfig(
                    style = DotStyle.YEAR_CALENDAR,
                    shape = DotShape.CIRCLE,
                    calendarLayout = layout,
                    calendarHighlightToday = true,
                    calendarShowLabel = true,
                    calendarAccentFill = layout == CalendarLayout.GRID,
                    backgroundColor = palette.backgroundColor,
                    dotColor = palette.dotColor,
                    accentColor = palette.accentColor,
                    paletteId = palette.id,
                    memoryTrailConfig = MemoryTrailConfig(enabled = true),
                    memoryPoints = memoryPoints,
                )
                renderer.draw(
                    canvas = canvas,
                    width = bitmap.width.toFloat(),
                    height = bitmap.height.toFloat(),
                    density = 1f,
                    config = cfg,
                    yearProgressOverride = progress,
                )
            }
        }
        bitmap.recycle()
    }
}
