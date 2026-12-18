package com.webapp.skuad.data.warehouse.model

import kotlinx.serialization.Serializable

@Serializable
data class Warehouse(
    val code: String,
    val name: String,
)
