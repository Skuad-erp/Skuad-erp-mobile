package com.webapp.skuad.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**응답 공통 규격*/
@Serializable
data class ApiResponse<T>(val success: Boolean, val data: T?, val error: ApiError? = null)

/**실패 정보*/
@Serializable
data class ApiError(val code: String, val message: String, val details: JsonElement? = null) {
    // 화면에 보여 줄 문구: 입력 오류면 입력칸별 details, 그 밖에는 message
    // details 모양은 code마다 달라서(중첩 목록, 서비스 이름 …) 입력 오류일 때만 읽음
    val displayMessage: String
        get() = (details as? JsonObject)?.takeIf { code == "VALIDATION_ERROR" }
            ?.values?.mapNotNull { (it as? JsonPrimitive)?.content }
            ?.joinToString("\n")?.ifBlank { null } ?: message
}

/**페이지 목록 응답*/
@Serializable
data class PageData<T>(val items: List<T>, val totalCount: Int, val totalPages: Int? = null)
