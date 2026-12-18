package com.webapp.skuad.data.item

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.core.network.convert
import com.webapp.skuad.data.cache.ResponseCache
import com.webapp.skuad.data.item.model.toPartOption
import com.webapp.skuad.ui.order.OrderPartOption
import javax.inject.Inject
import javax.inject.Singleton

private const val PageSize = 20

data class ItemPageResult(val items: List<OrderPartOption>, val totalCount: Int, val totalPages: Int)

@Singleton
class ItemRepository @Inject constructor(
    private val api: ItemApi,
    private val responseCache: ResponseCache,
) {

    suspend fun items(keyword: String, page: Int): ApiResult<ItemPageResult> =
        apiCall {
            api.items(page = page, size = PageSize, keyword = keyword.trim().take(100).ifEmpty { null })
        }.convert { data ->
            ItemPageResult(
                items = data.items.map { it.toPartOption() },
                totalCount = data.totalCount,
                totalPages = data.totalPages ?: ((data.totalCount + PageSize - 1) / PageSize),
            )
        }

    // 부품 이름. 없는 부품이거나 조회에 실패하면 null
    suspend fun name(sku: String): String? =
        (responseCache.call("item:$sku") { api.item(sku) } as? ApiResult.Success)?.data?.name
}
