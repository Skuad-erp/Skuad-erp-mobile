package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.stock.model.toStockDetail
import com.webapp.skuad.data.stock.model.toStockItem
import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.stock.StockDetail
import com.webapp.skuad.ui.stock.StockItem
import javax.inject.Inject
import javax.inject.Singleton

private const val PageSize = 20

// 한 페이지. totalCount는 탭 건수, totalPages는 다음 페이지가 있는지 판단하는 데 씀
data class StockPageResult(val items: List<StockItem>, val totalCount: Int, val totalPages: Int)

@Singleton
class StockRepository @Inject constructor(
    private val stockApi: StockApi
) {

    // status: null = 전체, Low = 부족, Out = 품절
    suspend fun stocks(
        keyword: String,
        status: StockStatus?,
        page: Int
    ): ApiResult<StockPageResult> =
        when (val result = apiCall {
            stockApi.stocks(
                page = page,
                size = PageSize,
                keyword = keyword.trim().ifEmpty { null },
                status = when (status) {
                    StockStatus.Low -> "SHORTAGE"
                    StockStatus.Out -> "OUT"
                    else -> null
                },
            )
        }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> ApiResult.Success(
                StockPageResult(
                    items = result.data.items.map { it.toStockItem() },
                    totalCount = result.data.totalCount,
                    totalPages = result.data.totalPages
                        ?: ((result.data.totalCount + PageSize - 1) / PageSize),
                ),
            )
        }

    suspend fun stockDetail(sku: String): ApiResult<StockDetail> =
        when (val result = apiCall { stockApi.stockDetail(sku) }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> ApiResult.Success(result.data.toStockDetail())
        }
}
