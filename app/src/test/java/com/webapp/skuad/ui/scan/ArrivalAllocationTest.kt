package com.webapp.skuad.ui.scan

import com.webapp.skuad.ui.scan.Arrival.ArrivalLine
import com.webapp.skuad.ui.scan.Arrival.ArrivalOrder
import com.webapp.skuad.ui.scan.Arrival.allocate
import com.webapp.skuad.ui.scan.Arrival.isConfirmable
import com.webapp.skuad.ui.scan.Arrival.remainingTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

class ArrivalAllocationTest {

    private val old = ArrivalOrder("A", LocalDate.of(2026, 12, 1), listOf(ArrivalLine("oil", "오일", 20)))
    private val new = ArrivalOrder(
        "B",
        LocalDate.of(2026, 12, 5),
        listOf(ArrivalLine("oil", "오일", 10), ArrivalLine("plug", "플러그", 8)),
    )
    private val orders = listOf(new, old)

    @Test
    fun fillsOldestFirst_shortageGoesToLater() {
        val result = allocate(orders, mapOf("oil" to 25))

        assertEquals(mapOf("oil" to 20), result["A"])
        assertEquals(mapOf("oil" to 5), result["B"])
    }

    @Test
    fun orderWithItsOwnPartIsFilledFirst() {
        val result = allocate(orders, mapOf("oil" to 10, "plug" to 8))

        assertEquals(mapOf("oil" to 10, "plug" to 8), result["B"])
        assertEquals(mapOf("oil" to 0), result["A"])
        assertFalse(old.isConfirmable(result.getValue("A")))
    }

    @Test
    fun confirmingRemovesOnlyThatShare() {
        assertEquals(mapOf("oil" to 5), remainingTotals(mapOf("oil" to 25), mapOf("oil" to 20), setOf("oil")))
        assertEquals(
            mapOf("plug" to 8),
            remainingTotals(mapOf("oil" to 20, "plug" to 8), mapOf("oil" to 20), setOf("plug")),
        )
    }

    @Test
    fun zeroStaysWhilePendingOrderUsesThePart() {
        assertEquals(mapOf("oil" to 0), remainingTotals(mapOf("oil" to 20), mapOf("oil" to 20), setOf("oil")))
    }
}
