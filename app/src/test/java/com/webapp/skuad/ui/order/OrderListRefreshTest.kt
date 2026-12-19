package com.webapp.skuad.ui.order

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class OrderListRefreshTest {

    private fun order(no: String, status: OrderStatus = OrderStatus.Requested) =
        OrderSummary(no, status, LocalDate.of(2026, 12, 19), 1, 1, "EA")

    @Test
    fun refreshesOnlyVisiblePages() {
        assertEquals(1..1, pagesToRefresh(0..5, loadedPages = 5))
        assertEquals(2..3, pagesToRefresh(36..44, loadedPages = 5))
        assertEquals(2..2, pagesToRefresh(36..44, loadedPages = 2))
    }

    @Test
    fun mergeKeepsLengthAndUpdatesValues() {
        val old = listOf(order("A"), order("B"), order("C"))
        val approved = order("B", OrderStatus.Approved)

        assertEquals(listOf(order("A"), approved, order("C")), mergeOrders(old, listOf(approved), false))
        // 1페이지는 새 발주가 위에 생김
        assertEquals(listOf("N", "A", "B", "C"), mergeOrders(old, listOf(order("N"), order("A")), true).map { it.orderNo })
    }
}
