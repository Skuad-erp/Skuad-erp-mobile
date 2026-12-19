package com.webapp.skuad.data.sales

import com.webapp.skuad.data.sales.model.Line
import com.webapp.skuad.data.sales.model.OrderDetailResponse
import com.webapp.skuad.data.sales.model.toOrderDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderDetailReasonTest {

    private fun response() = OrderDetailResponse(
        soNumber = "SO-1", fromWarehouseCode = "WH-HQ", toWarehouseCode = "WH-BR-001",
        status = "SHIPPED", urgency = "NORMAL", requestedBy = "BR002",
        requestedDate = "2026-12-01", requestedAt = "2026-12-01T09:00:00",
        requestedDeliveryDate = "2026-12-10", note = null,
        approvedBy = null, approvedDate = null, approvedAt = null,
        rejectionReasonCode = null, rejectionNote = null, canceledBy = null, canceledAt = null,
        shippedBy = null, shippedDate = null, shippedAt = null,
        receivedBy = null, receivedDate = null, receivedAt = null,
        arrivalDifferenceReasonCode = null, arrivalDifferenceNote = null,
        totalAmount = 0.0,
        lines = listOf(Line(1, "A", "부품", "EA", 1.0, 1, null, null, null, 1.0)),
    )

    @Test
    fun 반려_사유는_한글과_메모() {
        val response = response().copy(rejectionReasonCode = "OUT_OF_STOCK", rejectionNote = "다음 주 입고")
        assertEquals("재고 부족 · 다음 주 입고", response.toOrderDetail("BR002").rejectReason)
        assertNull(response().toOrderDetail("BR002").rejectReason)
    }

    @Test
    fun 차이_사유는_수량이_다를_때만() {
        val short = response().copy(
            arrivalDifferenceReasonCode = "DAMAGED",
            lines = listOf(Line(1, "A", "부품", "EA", 1.0, 1, 0, -1, null, 1.0)),
        )
        assertEquals("파손", short.toOrderDetail("BR002").differenceReason)
        assertNull(response().copy(arrivalDifferenceReasonCode = "DAMAGED").toOrderDetail("BR002").differenceReason)
    }
}
