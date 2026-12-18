package com.webapp.skuad.data.sales.model

import com.webapp.skuad.ui.order.OrderDetailData
import com.webapp.skuad.ui.order.OrderDetailItem
import com.webapp.skuad.ui.order.OrderStatus
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import java.time.LocalDate

@Serializable
data class OrderDetailResponse(
    val soNumber: String,
    val fromWarehouseCode: String,
    val toWarehouseCode: String,
    val status: String,
    val urgency: String,
    val requestedBy: String,
    val requestedDate: String,
    val requestedAt: String,
    val requestedDeliveryDate: String,
    val note: String?,
    val approvedBy: String?,
    val approvedDate: String?,
    val approvedAt: String?,
    val rejectionReasonCode: String?,
    val rejectionNote: String?,
    val canceledBy: String?,
    val canceledAt: String?,
    val shippedBy: String?,
    val shippedDate: String?,
    val shippedAt: String?,
    val receivedBy: String?,
    val receivedDate: String?,
    val receivedAt: String?,
    val arrivalDifferenceReasonCode: String?,
    val arrivalDifferenceNote: String?,
    val totalAmount: Double,
    val lines: List<Line>
)

@Serializable
data class Line(
    val lineNo: Int,
    val sku: String,
    val itemName: String,
    val unit: String,
    val unitPrice: Double,
    val orderedQuantity: Int,
    val receivedQuantity: Int?,
    val differenceQuantity: Int?,
    val availableQuantity: Int?,
    val lineAmount: Double,
)

// 날짜 시각 문자열("2026-12-17T09:00..." 또는 "2026-12-17 09:00")에서 날짜만
private fun String.toDate() = LocalDate.parse(take(10))

fun OrderDetailResponse.toOrderDetail(myEmployeeNumber: String?, myTenancyCode: String? = null): OrderDetailData {
    val orderStatus = status.toOrderStatus()
    return OrderDetailData(
        orderNo = soNumber,
        status = orderStatus,
        requester = requestedBy,
        requestedByMe = myEmployeeNumber != null && requestedBy == myEmployeeNumber,
        myBranch = myTenancyCode == null || toWarehouseCode == myTenancyCode, // 내 지점 코드를 모르면 서버 판단에 맡김
        urgent = urgency == "URGENT",
        requestedDate = LocalDate.parse(requestedDate),
        desiredDate = LocalDate.parse(requestedDeliveryDate),
        items = lines.map {
            OrderDetailItem(
                lineNo = it.lineNo,
                sku = it.sku,
                name = it.itemName,
                unitPrice = it.unitPrice.roundToInt(),
                quantity = it.orderedQuantity,
                received = it.receivedQuantity,
            )
        },
        shippedDate = shippedDate?.let(LocalDate::parse),
        arrivedDate = receivedDate?.let(LocalDate::parse),
        canceledDate = canceledAt?.toDate(),
        canceledBeforeApproval = orderStatus == OrderStatus.Canceled && approvedBy == null,
        rejectReason = rejectionNote ?: rejectionReasonCode,
        // 사유는 발주 하나에 하나라서 수량이 다른 품목이 있을 때만, 비어 있으면 숨김
        differenceReason = arrivalDifferenceNote?.takeIf {
            it.isNotBlank() && lines.any { line -> (line.differenceQuantity ?: 0) != 0 }
        },
        // 코드로 두고 SaleRepository.detail에서 창고 이름으로 바꿈
        fromWarehouse = fromWarehouseCode,
        toWarehouse = toWarehouseCode,
    )
}
