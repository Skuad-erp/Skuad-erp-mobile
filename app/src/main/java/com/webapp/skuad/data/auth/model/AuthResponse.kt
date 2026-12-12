package com.webapp.skuad.data.auth.model

import kotlinx.serialization.Serializable

/** 로그인(AU-01) · 토큰 재발급(AU-02) · 비밀번호 변경(AU-04) 공통 응답 data */
@Serializable
data class AuthResponse(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String,
    val user: AuthUser,
)

@Serializable
data class AuthUser(
    val employeeNumber: String,
    val name: String,
    val role: String, // 권한 , BRANCH_STAFF 등 5종
    val tenancyType: String, // 본사 -> HQ /  지점 -> BRANCH
    val tenancyCode: String, // 상세 소속 코드
    val status: String,
    val passwordChangeRequired: Boolean,
)
