package com.webapp.skuad.core.network

import kotlinx.serialization.Serializable

/**응답 공통 규격*/
@Serializable
data class ApiResponse<T>(val success: Boolean, val data: T?, val error: ApiError? = null)

/**실패 정보*/
@Serializable
동data class ApiError(val code: String, val message: String, val details: Map<String, String>? = null) {
    // 화면에 보여 줄 문구: 입력칸별 details가 있으면 그것, 없으면 message
    val displayMessage: String get() = details?.values?.joinToString("\n")?.ifBlank { null } ?: message
}

/**페이지 목록 응답*/
@Serializable
data class PageData<T>(val items: List<T>, val totalCount: Int, val totalPages: Int? = null)
