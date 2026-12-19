package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.core.network.convert
import com.webapp.skuad.data.cache.ResponseCache
import com.webapp.skuad.data.stock.model.Stock
import com.webapp.skuad.data.stock.model.StockMovement
import com.webapp.skuad.data.stock.model.StockSummaryResponse
import com.webapp.skuad.data.stock.model.StockUsageRequest
import com.webapp.skuad.data.stock.model.StockUsageResponse
import com.webapp.skuad.data.stock.model.toStockDetail
import com.webapp.skuad.data.stock.model.toStockMoveLog
import com.webapp.skuad.data.stock.model.toStockItem
import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.stock.HistoryPeriod
import com.webapp.skuad.ui.stock.PeriodRange
import com.webapp.skuad.ui.stock.StockDetail
import com.webapp.skuad.ui.stock.StockItem
import com.webapp.skuad.ui.stock.StockMoveLog
import com.webapp.skuad.ui.scan.usage.UsageReason
import com.webapp.skuad.ui.stock.StockMoveType
import javax.inject.Inject
import javax.inject.Singleton

private const val PageSize = 20

// 한 페이지. totalCount는 탭 건수, totalPages는 다음 페이지가 있는지 판단하는 데 씀
data class StockPageResult(val items: List<StockItem>, val totalCount: Int, val totalPages: Int)

// 이동 이력 한 페이지
data class MovementPageResult(val logs: List<StockMoveLog>, val totalCount: Int, val totalPages: Int)

// 스캔·사용 확인용: SKU 하나의 이름과 재고. 지점 계정은 자기 창고만 오므로 창고 합계 = 내 재고
data class SkuStock(val name: String, val quantity: Int, val unit: String, val active: Boolean = true)

@Singleton
class StockRepository @Inject constructor(
    private val stockApi: StockApi,
    private val responseCache: ResponseCache,
) {

    // status: null = 전체, Low = 부족, Out = 품절
    suspend fun stocks(
        keyword: String,
        status: StockStatus?,
        page: Int
    ): ApiResult<StockPageResult> {
        val statusParam = when (status) {
            StockStatus.Low -> "SHORTAGE"
            StockStatus.Out -> "OUT"
            else -> null
        }
        val keywordParam = keyword.trim().ifEmpty { null }
        val request: suspend () -> ApiResponse<PageData<Stock>> = {
            stockApi.stocks(page = page, size = PageSize, keyword = keywordParam, status = statusParam)
        }
        // 검색어와 페이지마다 저장하면 키가 끝없이 늘어서 처음 화면(검색어 없는 1페이지)만 저장
        return if (page == 1 && keywordParam == null) {
            responseCache.call("stocks:${statusParam ?: "ALL"}", request)
        } else {
            apiCall(request)
        }.convert { data ->
            StockPageResult(
                items = data.items.map { it.toStockItem() },
                totalCount = data.totalCount,
                totalPages = data.totalPages ?: ((data.totalCount + PageSize - 1) / PageSize),
            )
        }
    }

    // warehouseCode: 목록에서 고른 행의 창고. 응답에 그 창고가 있으면 그것을 보여줌
    suspend fun stockDetail(sku: String, warehouseCode: String): ApiResult<StockDetail> =
        responseCache.call("stock:$sku") { stockApi.stockDetail(sku) }.convert { it.toStockDetail(warehouseCode) }

    suspend fun skuStock(sku: String): ApiResult<SkuStock> =
        responseCache.call("stock:$sku") { stockApi.stockDetail(sku) }.convert { SkuStock(it.itemName, it.warehouses.sumOf { w -> w.currentQuantity }, it.unit, it.itemActive) }

    // 현장 사용 출고. 실패해도 재고는 그대로. 응답을 못 받았으면(code null) 같은 requestId로 다시 보내야 함
    suspend fun registerUsage(
        requestId: String,
        sku: String,
        quantity: Int,
        reason: UsageReason,
        memo: String,
    ): ApiResult<StockUsageResponse> = apiCall {
        stockApi.registerUsage(
            StockUsageRequest(requestId, sku, quantity, reason.code, memo.trim().ifEmpty { null }),
        )
    }

    // type: null = 전체
    suspend fun movements(
        keyword: String,
        type: StockMoveType?,
        range: PeriodRange,
        page: Int,
    ): ApiResult<MovementPageResult> {
        val typesParam = when (type) {
            StockMoveType.In -> "INBOUND"
            StockMoveType.FieldUse -> "FIELD_USE"
            StockMoveType.Adjust -> "ADJUST"
            null -> null
        }
        val keywordParam = keyword.trim().ifEmpty { null }
        val request: suspend () -> ApiResponse<PageData<StockMovement>> = {
            stockApi.movements(
                page = page,
                size = PageSize,
                keyword = keywordParam,
                types = typesParam,
                startDate = range.from.toString(),
                endDate = range.to.toString(),
            )
        }
        // 검색어 · 직접 고른 기간 · 2페이지부터는 조합이 끝없어서 저장하지 않음
        return if (page == 1 && keywordParam == null && range.period != HistoryPeriod.Custom) {
            responseCache.call("movements:${typesParam ?: "ALL"}:${range.period.name}", request)
        } else {
            apiCall(request)
        }.convert { data ->
            MovementPageResult(
                logs = data.items.map { it.toStockMoveLog() },
                totalCount = data.totalCount,
                totalPages = data.totalPages ?: ((data.totalCount + PageSize - 1) / PageSize),
            )
        }
    }

    // 홈의 부족 · 품절 개수
    suspend fun summary(): ApiResult<StockSummaryResponse> = responseCache.call("stock-summary") { stockApi.summary() }
}
