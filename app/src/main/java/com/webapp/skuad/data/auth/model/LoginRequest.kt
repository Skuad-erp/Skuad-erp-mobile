package com.webapp.skuad.data.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val employeeNumber: String,
    val password: String
)
