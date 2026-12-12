package com.webapp.skuad.data.remote.model

import kotlinx.serialization.Serializable

/**응답 공통 규격*/
@Serializable
data class ApiResponse<T>(val success: Boolean, val data: T?, val error: ApiError? = null)

/**실패 정보*/
@Serializable
data class ApiError(val code: String, val message: String, val details: Map<String, String>? = null)

/**페이지 목록 응답*/
@Serializable
data class PageData<T>(val items: List<T>, val totalCount: Int, val totalPages: Int? = null)
