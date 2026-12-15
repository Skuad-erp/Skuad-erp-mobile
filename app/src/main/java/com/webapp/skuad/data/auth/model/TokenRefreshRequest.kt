package com.webapp.skuad.data.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class TokenRefreshRequest(
    val refreshToken : String
)
