package com.webapp.skuad.data.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class Tenancy(
    val code: String,
    val type: String,
    val name: String,
    val active: Boolean
)