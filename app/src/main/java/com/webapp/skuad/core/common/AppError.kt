package com.webapp.skuad.core.common

/**
 * 에러 종류
 * */
sealed interface AppError {
    data class Validation(val fieldErrors: Map<String, String>) : AppError // 400 VALIDATION_ERROR
    data object Unauthorized : AppError //401
    data class Forbidden(val code : String?) : AppError //403
    data class Conflict(val message : String) : AppError //409
    data object Server : AppError             // 5xx
    data object Network : AppError            // 연결 없음
    data class Unknown(val message: String?) : AppError
}