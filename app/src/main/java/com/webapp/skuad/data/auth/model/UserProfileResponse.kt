package com.webapp.skuad.data.auth.model

import com.webapp.skuad.domain.model.MyProfile
import kotlinx.serialization.Serializable

@Serializable
data class UserProfileResponse(
    val employeeNumber: String,
    val name: String,
    val position: String? = null,   //직급, 없을 수 있음
    val role: String,   //  BRANCH_STAFF
    val tenancyType: String,    //BRANCH
    val tenancyCode: String,    //WH-FR-001
    val status: String,
    val createdAt: String,
    val lastLoginAt: String? = null,
    val passwordChangedAt: String? = null,
    val passwordChangeRequired: Boolean
)

fun UserProfileResponse.toMyProfile(branchName : String) = MyProfile(
    name = name,
    employeeNo = employeeNumber,
    branchName = branchName,
    branchCode = tenancyCode,
    role = role,
    position = position ?: "-",
    joinedAt = createdAt.take(10),
    lastLoginAt = lastLoginAt?.take(16)?.replace('T', ' '),
    passwordChangedAt = passwordChangedAt?.take(10)
)