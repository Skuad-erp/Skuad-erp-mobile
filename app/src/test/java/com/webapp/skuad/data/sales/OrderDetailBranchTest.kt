package com.webapp.skuad.data.sales

import com.webapp.skuad.data.sales.model.Line
import com.webapp.skuad.data.sales.model.OrderDetailResponse
import com.webapp.skuad.data.sales.model.toOrderDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderDetailBranchTest {

    private fun response(requesterName: String? = null) = OrderDetailResponse(
        soNumber = "SO-1", fromWarehouseCode = "WH-HQ", toWarehouseCode = "WH-BR-001",
        status = "SHIPPED", urgency = "NORMAL", requestedBy = "BR002", requesterName = requesterName,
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
    fun 내_지점_발주만_true() {
        assertTrue(response().toOrderDetail("BR002", "WH-BR-001").myBranch)
        assertFalse(response().toOrderDetail("BR002", "WH-BR-002").myBranch)
    }

    @Test
    fun 요청자는_이름과_사번을_같이_보여주고_이름이_없으면_사번만() {
        assertEquals("정민수 (BR002)", response("정민수").toOrderDetail("BR002").requester)
        assertEquals("BR002", response(null).toOrderDetail("BR002").requester)
        assertEquals("BR002", response(" ").toOrderDetail("BR002").requester)
    }

    @Test
    fun 내_지점_코드를_모르면_true() {
        assertTrue(response().toOrderDetail("BR002", null).myBranch)
    }
}
