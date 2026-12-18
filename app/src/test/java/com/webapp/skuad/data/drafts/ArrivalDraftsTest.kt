package com.webapp.skuad.data.drafts

import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ArrivalDraftsTest {

    private val orders = listOf(
        ArrivalOrder("SO-1", LocalDate.of(2026, 12, 1), listOf(ArrivalLine(1, "A", "가", 5), ArrivalLine(2, "B", "나", 3))),
        ArrivalOrder("SO-2", LocalDate.of(2026, 12, 2), listOf(ArrivalLine(1, "C", "다", 2))),
    )

    @Test
    fun 센_수량이_있는_발주만_임시_저장이_됨() {
        val drafts = arrivalDrafts(orders, mapOf("A" to 5), savedAt = 100L)
        assertEquals(1, drafts.size)
        assertEquals("SO-1", drafts[0].orderNo)
        assertEquals(2, drafts[0].total)
        assertEquals(1, drafts[0].recorded)
        assertEquals(100L, drafts[0].createdAt)
    }

    @Test
    fun 센_수량이_없으면_없음() {
        assertEquals(emptyList<Any>(), arrivalDrafts(orders, emptyMap(), savedAt = 0L))
    }

    @Test
    fun 발주_목록을_저장했다_읽어도_같음() {
        assertEquals(orders, Json.decodeFromString<List<ArrivalOrder>>(Json.encodeToString(orders)))
    }
}
