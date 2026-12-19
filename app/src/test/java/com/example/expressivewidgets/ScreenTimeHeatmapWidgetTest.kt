package com.example.expressivewidgets

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeHeatmapWidgetTest {
    @Test
    fun createsSevenConsecutiveDaysEndingToday() {
        val today = LocalDate.of(2026, 12, 19)
        val days = lastSevenDays(today)

        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 12, 13), days.first())
        assertEquals(today, days.last())
    }

    @Test
    fun mapsDailyDurationsToHeatLevels() {
        assertEquals(0, screenTimeHeatmapLevel(29 * 60_000L))
        assertEquals(1, screenTimeHeatmapLevel(30 * 60_000L))
        assertEquals(2, screenTimeHeatmapLevel(2 * 60 * 60_000L))
        assertEquals(3, screenTimeHeatmapLevel(4 * 60 * 60_000L))
        assertEquals(4, screenTimeHeatmapLevel(6 * 60 * 60_000L))
    }
}
