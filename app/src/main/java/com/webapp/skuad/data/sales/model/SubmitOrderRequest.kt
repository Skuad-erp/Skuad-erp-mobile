package com.webapp.skuad.data.sales.model

import kotlinx.serialization.Serializable

@Serializable
data class SubmitOrderRequest(
    val desiredArrivalDate: String,
    val urgency: String,
    val memo: String? = null,
    val lines: List<Lines>
)

@Serializable
data class Lines(
    val sku: String,
    val quantity: Int,
)