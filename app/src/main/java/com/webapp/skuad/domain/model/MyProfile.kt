package com.webapp.skuad.domain.model

// 마이페이지에 보여줄 내 정보 (사용자 상세 + 지점 조회를 합친 결과)
data class MyProfile(
    val name: String,
    val employeeNo: String,
    val branchName: String,
    val branchCode: String,
    val role: String,
    val position: String,
    val joinedAt: String,
    val lastLoginAt: String?,
    val passwordChangedAt: String?,
)
