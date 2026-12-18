package com.webapp.skuad.data.cache

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import javax.inject.Inject
import javax.inject.Singleton

private val json = Json { ignoreUnknownKeys = true }

@Singleton
class ResponseCache @Inject constructor(private val dao: CacheDao) {

    suspend inline fun <reified T> call(
        key: String,
        noinline block: suspend () -> ApiResponse<T>,
    ): ApiResult<T> = call(key, serializer<T>(), block)

    suspend fun <T> call(
        key: String,
        serializer: KSerializer<T>,
        block: suspend () -> ApiResponse<T>,
    ): ApiResult<T> {
        val result = apiCall(block)
        return when {
            result is ApiResult.Success -> {
                dao.upsert(CacheEntry(key, json.encodeToString(serializer, result.data), System.currentTimeMillis()))
                result
            }
            result is ApiResult.Failure && result.code == null -> load(key, serializer) ?: result
            else -> result
        }
    }

    private suspend fun <T> load(key: String, serializer: KSerializer<T>): ApiResult<T>? {
        val entry = dao.get(key) ?: return null
        val data = runCatching { json.decodeFromString(serializer, entry.json) }.getOrNull() ?: return null
        return ApiResult.Success(data, entry.savedAt)
    }
}
