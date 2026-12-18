package com.webapp.skuad.data.sales

import com.webapp.skuad.data.sales.model.ArriveItem
import com.webapp.skuad.data.sales.model.toArriveItems
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ArriveItemsTest {

    private val order = ArrivalOrder(
        "SO-1",
        LocalDate.of(2026, 12, 1),
        listOf(ArrivalLine(1, "oil", "오일", 10), ArrivalLine(3, "plug", "플러그", 8)),
    )

    @Test
    fun 모든_줄을_서버_줄_번호로_보낸다() {
        assertEquals(
            listOf(ArriveItem(1, 10), ArriveItem(3, 6)),
            order.toArriveItems(mapOf("oil" to 10, "plug" to 6)),
        )
    }

    @Test
    fun 센_적_없는_줄은_0으로_보낸다() {
        assertEquals(
            listOf(ArriveItem(1, 10), ArriveItem(3, 0)),
            order.toArriveItems(mapOf("oil" to 10)),
        )
    }
}
