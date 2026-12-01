package com.webapp.skuad.data.remote.model

/**응답 공통 규격*/
data class ApiResponse<T>(val success: Boolean, val data: T?, val error: ApiError?)
/**실패 정보*/
data class ApiError(val code: String, val message: String, val details: Map<String, String>?)
/**페이지 목록 응답*/
data class PageData<T>(val items: List<T>, val totalCount: Int, val totalPages: Int? = null)
