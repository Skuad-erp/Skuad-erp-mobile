package com.webapp.skuad.data.sales.model

import kotlinx.serialization.Serializable

@Serializable
data class OrdersSummaryResponse(
    val totalCount: Int,
    val requestedCount: Int,
    val approvedCount: Int,
    val shippedCount: Int,
    val delayedCount: Int,
)
