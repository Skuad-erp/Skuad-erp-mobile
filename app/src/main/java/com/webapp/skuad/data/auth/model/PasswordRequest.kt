package com.webapp.skuad.data.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class PasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val newPasswordConfirm: String,
)
