package com.webapp.skuad.data.stock.model

import com.webapp.skuad.ui.scan.usage.AutoOrder
import kotlinx.serialization.Serializable

// US-API-01 POST /api/stock-usages 요청. 출고 창고는 토큰의 지점으로 정해져서 넣지 않음
@Serializable
data class StockUsageRequest(
    val requestId: String, // 등록을 누를 때 1개. 응답을 못 받아 다시 보낼 때는 같은 값
    val sku: String,
    val quantity: Int,
    val reason: String, // REPAIR / EXCHANGE / INSPECTION / OTHER
    val memo: String?,
)

@Serializable
data class StockUsageResponse(
    val usageNo: String,
    val sku: String,
    val warehouseCode: String,
    val quantity: Int,
    val currentQuantity: Int,
    val safetyStock: Int,
    val autoReplenish: AutoReplenish,
)

@Serializable
data class AutoReplenish(
    val status: String, // NOT_NEEDED / CREATED / EXISTING / PENDING / FAILED
    val soNumber: String? = null,
    val errorCode: String? = null,
)

fun StockUsageResponse.toAutoOrder(): AutoOrder = when (autoReplenish.status) {
    "CREATED" -> AutoOrder.Created(autoReplenish.soNumber.orEmpty(), safetyStock)
    "EXISTING" -> AutoOrder.Existing(autoReplenish.soNumber.orEmpty(), safetyStock)
    "PENDING" -> AutoOrder.Pending(safetyStock)
    "FAILED" -> AutoOrder.Failed(safetyStock, autoReplenish.errorCode)
    else -> AutoOrder.None // NOT_NEEDED, 모르는 값이 와도 출고는 끝난 상태
}
