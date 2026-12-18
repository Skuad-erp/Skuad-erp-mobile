package com.webapp.skuad.data.sales.model

import com.webapp.skuad.domain.arrival.ArrivalOrder
import kotlinx.serialization.Serializable

@Serializable
data class OrderArrivedRequest(
    val receivedDate: String,
    val arrivalDifferenceReasonCode: String?,
    val arrivalDifferenceNote: String?,
    val lines: List<ArriveItem>
)

@Serializable
data class ArriveItem(
    val lineNo: Int,
    val receivedQuantity: Int,
)

// 서버는 주문의 모든 줄을 요구함: 센 적 없는 줄은 0개로 보냄
fun ArrivalOrder.toArriveItems(arrived: Map<String, Int>) =
    lines.map { ArriveItem(it.lineNo, arrived[it.sku] ?: 0) }
