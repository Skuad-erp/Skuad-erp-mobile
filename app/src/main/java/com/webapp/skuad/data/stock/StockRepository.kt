package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.stock.model.StockSummaryResponse
import com.webapp.skuad.data.stock.model.toStockDetail
import com.webapp.skuad.data.stock.model.toStockMoveLog
import com.webapp.skuad.data.stock.model.toStockItem
import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.stock.StockDetail
import com.webapp.skuad.ui.stock.PeriodRange
import com.webapp.skuad.ui.stock.StockItem
import com.webapp.skuad.ui.stock.StockMoveLog
import com.webapp.skuad.ui.stock.StockMoveType
import javax.inject.Inject
import javax.inject.Singleton

private const val PageSize = 20

// 한 페이지. totalCount는 탭 건수, totalPages는 다음 페이지가 있는지 판단하는 데 씀
data class StockPageResult(val items: List<StockItem>, val totalCount: Int, val totalPages: Int)

// 이동 이력 한 페이지
data class MovementPageResult(val logs: List<StockMoveLog>, val totalCount: Int, val totalPages: Int)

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

    // type: null = 전체. 현장 사용은 서버 OUTBOUND
    suspend fun movements(
        keyword: String,
        type: StockMoveType?,
        range: PeriodRange,
        page: Int,
    ): ApiResult<MovementPageResult> =
        when (val result = apiCall {
            stockApi.movements(
                page = page,
                size = PageSize,
                keyword = keyword.trim().ifEmpty { null },
                types = when (type) {
                    StockMoveType.In -> "INBOUND"
                    StockMoveType.FieldUse -> "OUTBOUND"
                    StockMoveType.Adjust -> "ADJUST"
                    null -> null
                },
                startDate = range.from.toString(),
                endDate = range.to.toString(),
            )
        }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> ApiResult.Success(
                MovementPageResult(
                    logs = result.data.items.map { it.toStockMoveLog() },
                    totalCount = result.data.totalCount,
                    totalPages = result.data.totalPages
                        ?: ((result.data.totalCount + PageSize - 1) / PageSize),
                ),
            )
        }

    // 홈의 부족 · 품절 개수
    suspend fun summary(): ApiResult<StockSummaryResponse> = apiCall { stockApi.summary() }
}
