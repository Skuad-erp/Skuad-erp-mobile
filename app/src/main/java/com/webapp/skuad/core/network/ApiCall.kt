package com.webapp.skuad.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val cachedAt: Long? = null) : ApiResult<T>
    // code: HTTP 번호. 서버 응답을 못 받았거나 못 읽었으면 null
    data class Failure(val code: Int?, val message: String) : ApiResult<Nothing>
}

private val errorJson = Json { ignoreUnknownKeys = true }

suspend fun <T> apiCall(block: suspend () -> ApiResponse<T>): ApiResult<T> =
    try {
        val body = block()
        val data = body.data
        if (body.success && data != null) {
            ApiResult.Success(data)
        } else {
            ApiResult.Failure(null, body.error?.displayMessage.orEmpty())
        }
    } catch (e: HttpException) {
        // 4xx/5xx: Retrofit이 예외로 던지고, 서버의 에러 JSON은 errorBody
        val error = e.response()?.errorBody()?.string()?.let {
            runCatching { errorJson.decodeFromString<ApiResponse<JsonElement>>(it).error }.getOrNull()
        }
        ApiResult.Failure(e.code(), error?.displayMessage.orEmpty())
    } catch (e: IOException) {
        ApiResult.Failure(null, "")
    } catch (e: SerializationException) {
        ApiResult.Failure(null, "")
    }

// 응답 변환에서 예외가 나도(해석할 수 없는 시각) 호출한 쪽을 죽이지 않고 실패로 돌려줌
inline fun <T, R> ApiResult<T>.convert(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Failure -> this
    is ApiResult.Success -> try {
        ApiResult.Success(transform(data),cachedAt)
    } catch (e: Exception) {
        ApiResult.Failure(null, "")
    }
}
