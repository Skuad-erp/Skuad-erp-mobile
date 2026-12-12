package com.webapp.skuad.data.remote

import com.webapp.skuad.data.remote.model.ApiResponse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val code: String, val message: String) : ApiResult<Nothing>
}

private val errorJson = Json { ignoreUnknownKeys = true }

suspend fun <T> apiCall(block: suspend () -> ApiResponse<T>): ApiResult<T> =
    try {
        val body = block()
        val data = body.data
        if (body.success && data != null) {
            ApiResult.Success(data)
        } else {
            ApiResult.Failure(body.error?.code ?: "UNKNOWN", body.error?.message.orEmpty())
        }
    } catch (e: HttpException) {
        // 4xx/5xx: Retrofit이 예외로 던지고, 서버의 에러 JSON은 errorBody
        val error = e.response()?.errorBody()?.string()?.let {
            runCatching { errorJson.decodeFromString<ApiResponse<JsonElement>>(it).error }.getOrNull()
        }
        ApiResult.Failure(error?.code ?: "HTTP_${e.code()}", error?.message.orEmpty())
    } catch (e: IOException) {
        ApiResult.Failure("NETWORK", "")
    } catch (e: SerializationException) {
        ApiResult.Failure("PARSE", "")
    }