package com.webapp.skuad.data.cache

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.ApiResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ResponseCacheTest {

    private class FakeDao : CacheDao {
        val map = mutableMapOf<String, CacheEntry>()
        override fun observe(key: String): Flow<CacheEntry?> = flowOf(map[key])
        override suspend fun get(key: String) = map[key]
        override suspend fun upsert(entry: CacheEntry) {
            map[entry.cacheKey] = entry
        }

        override suspend fun delete(key: String) {
            map.remove(key)
        }

        override suspend fun deleteAll() = map.clear()
    }

    private val cache = ResponseCache(FakeDao())

    private fun ok(value: String) = ApiResponse(success = true, data = value)

    @Test
    fun 서버에_닿으면_저장본_표시가_없음() = runBlocking {
        val result = cache.call("k") { ok("새 값") } as ApiResult.Success
        assertEquals("새 값", result.data)
        assertNull(result.cachedAt)
    }

    @Test
    fun 서버에_못_닿으면_마지막으로_받은_값을_줌() = runBlocking {
        cache.call("k") { ok("저장된 값") }
        val result = cache.call<String>("k") { throw IOException() } as ApiResult.Success
        assertEquals("저장된 값", result.data)
        assertNotNull(result.cachedAt)
    }

    @Test
    fun 저장본이_없으면_실패_그대로() = runBlocking {
        assertTrue(cache.call<String>("없는 키") { throw IOException() } is ApiResult.Failure)
    }

    @Test
    fun 서버가_거절하면_저장본을_쓰지_않음() = runBlocking {
        cache.call("k") { ok("저장된 값") }
        val body = "{}".toResponseBody("application/json".toMediaType())
        val result = cache.call<String>("k") { throw HttpException(Response.error<String>(401, body)) }
        assertEquals(401, (result as ApiResult.Failure).code)
    }
}
