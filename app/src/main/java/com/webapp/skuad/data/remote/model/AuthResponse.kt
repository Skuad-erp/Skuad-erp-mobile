package com.webapp.skuad.data.remote.model

/** 로그인(AU-01) · 토큰 재발급(AU-02) · 비밀번호 변경(AU-04) 공통 응답 data */
data class AuthResponse(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String,
    val user: AuthUser,
)

data class AuthUser(
    val employeeNumber: String,
    val name: String,
    val role: String, // BRANCH_STAFF 등 5종
    val tenancyType: String,
    val tenancyCode: String,
    val status: String, // PENDING / ACTIVE
    val passwordChangeRequired: Boolean,
)
