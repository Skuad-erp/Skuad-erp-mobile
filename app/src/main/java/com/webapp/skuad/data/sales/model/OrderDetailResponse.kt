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
    val requesterName: String? = null, // 없는 서버 응답이면 사번만 보임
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
        requester = requesterName?.takeIf { it.isNotBlank() }?.let { "$it ($requestedBy)" } ?: requestedBy,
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
        rejectReason = reasonText(rejectionReasonCode?.toRejectLabel(), rejectionNote),
        // 사유는 발주 하나에 하나라서 수량이 다른 품목이 있을 때만, 비어 있으면 숨김
        differenceReason = reasonText(arrivalDifferenceReasonCode?.toDifferenceLabel(), arrivalDifferenceNote)
            ?.takeIf { lines.any { line -> (line.differenceQuantity ?: 0) != 0 } },
        memo = note?.takeIf { it.isNotBlank() },
        // 코드로 두고 SaleRepository.detail에서 창고 이름으로 바꿈
        fromWarehouse = fromWarehouseCode,
        toWarehouse = toWarehouseCode,
    )
}

// 사유 이름과 메모를 함께. 둘 다 없으면 숨김
private fun reasonText(label: String?, memo: String?): String? =
    listOfNotNull(label, memo?.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { null }

private fun String.toRejectLabel() = when (this) {
    "OUT_OF_STOCK" -> "재고 부족"
    "POLICY_VIOLATION" -> "정책 위반"
    "DUPLICATE_REQUEST" -> "중복 요청"
    "OTHER" -> "기타"
    else -> this // 모르는 값이 와도 그대로 보여줌
}

private fun String.toDifferenceLabel() = when (this) {
    "MISSING_INBOUND" -> "배송 누락"
    "DAMAGED" -> "파손"
    "OTHER" -> "기타"
    else -> this
}
