package com.example.expressivewidgets

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeWidgetTest {
    @Test
    fun countsOnlyInteractiveIntervalsWithinToday() {
        val events = listOf(
            ScreenInteractivityEvent(1_000L, true),
            ScreenInteractivityEvent(5_000L, false),
            ScreenInteractivityEvent(7_000L, true),
            ScreenInteractivityEvent(9_000L, false)
        )

        assertEquals(5_000L, screenInteractiveDurationMillis(events, 2_000L, 10_000L))
    }

    @Test
    fun closesCurrentInteractiveSessionAtNow() {
        val events = listOf(ScreenInteractivityEvent(3_000L, true))

        assertEquals(7_000L, screenInteractiveDurationMillis(events, 2_000L, 10_000L))
    }
}
