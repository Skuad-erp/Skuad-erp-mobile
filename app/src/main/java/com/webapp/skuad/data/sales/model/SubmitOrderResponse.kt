package com.webapp.skuad.data.sales.model

import kotlinx.serialization.Serializable

@Serializable
data class SubmitOrderResponse(
    val soNumber: String,
    val status: String,
)
