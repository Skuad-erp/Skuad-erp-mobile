package com.webapp.skuad.data.sales.model

import kotlinx.serialization.Serializable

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
