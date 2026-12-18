package com.webapp.skuad.data.sales.model

import com.webapp.skuad.ui.order.OrderStatus
import com.webapp.skuad.ui.order.OrderSummary
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class OrderListResponse(
    val soNumber : String,
    val requestedDate : String,
    val requestedDeliveryDate : String ,
    val lineCount : Int,
    val totalQuantity : Int?,
    val totalQuantityUnit : String?,
    val status : String,
    val branchCode : String? = null, // 받는 지점. 도착 확인 대상 강조에만 씀
)

fun OrderListResponse.toOrderSummary(myTenancyCode: String? = null) = OrderSummary(
    orderNo = soNumber,
    status = status.toOrderStatus(),
    requestedDate = LocalDate.parse(requestedDate),
    lineCount = lineCount,
    totalQuantity = totalQuantity,
    totalQuantityUnit = totalQuantityUnit,
    myBranch = myTenancyCode == null || branchCode == null || branchCode == myTenancyCode,
)
// 서버 상태 문자열 → 앱 상태. 목록·상세가 같이 씀
fun String.toOrderStatus() = when (this) {
    "REQUESTED" -> OrderStatus.Requested
    "APPROVED" -> OrderStatus.Approved
    "SHIPPED" -> OrderStatus.Shipped
    "RECEIVED" -> OrderStatus.Arrived
    "REJECTED" -> OrderStatus.Rejected
    else -> OrderStatus.Canceled
}
