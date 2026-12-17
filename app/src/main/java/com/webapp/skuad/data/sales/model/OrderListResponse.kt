package com.webapp.skuad.data.sales.model

import kotlinx.serialization.Serializable

@Serializable
data class OrderListResponse(
    val soNumber : String,
    val requestedDate : String,
    val requestedDeliveryDate : String ,
    val lineCount : Int,
    val totalQuantity : Int?,
    val totalQuantityUnit : String?,
    val status : String
)
