package com.webapp.skuad.data.stock

import com.webapp.skuad.data.stock.model.AutoReplenish
import com.webapp.skuad.data.stock.model.StockUsageResponse
import com.webapp.skuad.data.stock.model.toAutoOrder
import com.webapp.skuad.ui.scan.usage.AutoOrder
import com.webapp.skuad.ui.scan.usage.UsageReason
import org.junit.Assert.assertEquals
import org.junit.Test

class StockUsageTest {

    private fun response(status: String, so: String? = null, error: String? = null) = StockUsageResponse(
        usageNo = "USE-2026-0001", sku = "BRK", warehouseCode = "WH-BR-001",
        quantity = 2, currentQuantity = 6, safetyStock = 10,
        autoReplenish = AutoReplenish(status, so, error),
    )

    @Test
    fun 자동_발주_상태를_화면_상태로_바꿈() {
        assertEquals(AutoOrder.None, response("NOT_NEEDED").toAutoOrder())
        assertEquals(AutoOrder.Created("SO-1", 10), response("CREATED", "SO-1").toAutoOrder())
        assertEquals(AutoOrder.Existing("SO-1", 10), response("EXISTING", "SO-1").toAutoOrder())
        assertEquals(AutoOrder.Pending(10), response("PENDING").toAutoOrder())
        assertEquals(AutoOrder.Failed(10, "ITEM_INACTIVE"), response("FAILED", error = "ITEM_INACTIVE").toAutoOrder())
        assertEquals(AutoOrder.None, response("모르는 값").toAutoOrder())
    }

    @Test
    fun 사유_코드는_서버_값과_같음() {
        assertEquals(
            listOf("REPAIR", "EXCHANGE", "INSPECTION", "OTHER"),
            UsageReason.entries.map { it.code },
        )
    }
}
