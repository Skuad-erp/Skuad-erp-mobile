package com.webapp.skuad.ui.stock

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class HistoryPeriodTest {

    @Test
    fun 최근_90일은_오늘_포함_90일() {
        val today = LocalDate.of(2026, 12, 21)
        val range = HistoryPeriod.Quarter.rangeUntil(today)

        assertEquals(today, range.to)
        assertEquals(90L, ChronoUnit.DAYS.between(range.from, range.to) + 1)
    }
}
