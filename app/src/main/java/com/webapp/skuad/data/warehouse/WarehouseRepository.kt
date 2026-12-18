package com.webapp.skuad.data.warehouse

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.cache.ResponseCache
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WarehouseRepository @Inject constructor(
    private val api: WarehouseApi,
    private val responseCache: ResponseCache,
) {
    private val names = ConcurrentHashMap<String, String>()

    suspend fun name(code: String): String {
        names[code]?.let { return it }
        return when (val result = responseCache.call("warehouse:$code") { api.warehouse(code) }) {
            is ApiResult.Success -> result.data.name.also { names[code] = it }
            is ApiResult.Failure -> code
        }
    }
}
