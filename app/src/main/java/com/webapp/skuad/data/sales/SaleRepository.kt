package com.webapp.skuad.data.sales

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.auth.TokenStorage
import com.webapp.skuad.data.cache.ArrivalOrderCache
import com.webapp.skuad.data.cache.ResponseCache
import com.webapp.skuad.data.sales.model.ArriveItem
import com.webapp.skuad.data.sales.model.Lines
import com.webapp.skuad.data.sales.model.OrderArrivedRequest
import com.webapp.skuad.data.sales.model.OrderDetailResponse
import com.webapp.skuad.data.sales.model.OrderListResponse
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.ui.order.OrderStatus
import com.webapp.skuad.data.warehouse.WarehouseRepository
import com.webapp.skuad.data.sales.model.OrdersSummaryResponse
import com.webapp.skuad.data.sales.model.SubmitOrderRequest
import com.webapp.skuad.data.sales.model.SubmitOrderResponse
import com.webapp.skuad.data.sales.model.toOrderDetail
import com.webapp.skuad.data.sales.model.toOrderSummary
import com.webapp.skuad.ui.order.OrderDetailData
import com.webapp.skuad.ui.order.OrderSummary
import com.webapp.skuad.ui.stock.HistoryPeriod
import com.webapp.skuad.ui.stock.PeriodRange
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// 목록 한 페이지. totalPages는 다음 페이지가 있는지 판단하는 데 씀
private const val ShippedPageSize = 50

data class OrderPage(val orders: List<OrderSummary>, val totalPages: Int)

@Singleton
class SaleRepository @Inject constructor(
    private val api: SalesApi,
    private val tokenStorage: TokenStorage,
    private val warehouseRepository: WarehouseRepository,
    private val arrivalOrderCache: ArrivalOrderCache,
    private val responseCache: ResponseCache,
) {

    // 발주가 바뀌면 알림. 목록 화면이 이걸 받아 새로 불러옴. true = 새 발주가 생김
    private val _orderChanged = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val orderChanged = _orderChanged.asSharedFlow()

    // 홈 요약용 상태별 발주 개수. 변환 없이 서버 응답 그대로
    suspend fun ordersSummary(): ApiResult<OrdersSummaryResponse> =
        responseCache.call("orders-summary") { api.ordersSummary() }

    suspend fun orderList(
        page: Int = 1,
        size: Int = 20,
        statuses: String? = null,
        range: PeriodRange? = null, // null = 서버 기본(최근 90일)
    ): ApiResult<OrderPage> {
        val request: suspend () -> ApiResponse<PageData<OrderListResponse>> = {
            api.ordersList(page, size, statuses, range?.from?.toString(), range?.to?.toString())
        }
        // 처음 화면(1페이지)만 저장: 상태와 크기까지만 키에 넣어서 키가 늘지 않게. 기본 기간이 아니면 저장하지 않음
        val cacheable = page == 1 && (range == null || range.period == HistoryPeriod.Quarter)
        return when (val result = if (cacheable) {
            responseCache.call("orders:${statuses ?: "ALL"}:$size", request)
        } else {
            apiCall(request)
        }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> ApiResult.Success(
                OrderPage(
                    orders = tokenStorage.tenancyCode().let { tenancy ->
                        result.data.items.map { it.toOrderSummary(tenancy) }
                    },
                    totalPages = result.data.totalPages
                        ?: ((result.data.totalCount + size - 1) / size),
                ),
                result.cachedAt,
            )
        }
    }

    // 도착 확인용: 출고된 발주와 그 품목. 지점에 출고 발주가 이만큼 쌓일 일은 없다고 보고 한 페이지만 불러옴
    // 하나라도 못 불러오면 빠진 발주가 있는 목록을 보여주지 않도록 전체를 실패로 돌려줌
    suspend fun shippedForArrival(): ApiResult<List<ArrivalOrder>> {
        val shipped = when (val result = orderList(size = ShippedPageSize, statuses = "SHIPPED")) {
            is ApiResult.Failure -> return result
            // 서버가 필터를 무시해도 틀리지 않게 한 번 더 거름
            is ApiResult.Success -> result.data.orders.filter { it.status == OrderStatus.Shipped }
        }
        val owner = tokenStorage.tokenWithOwner().second
        val tenancy = tokenStorage.tenancyCode()
        val details = coroutineScope {
            shipped.map { order -> async { apiCall { api.orderDetail(order.orderNo) } } }.awaitAll()
        }
        details.firstNotNullOfOrNull { it as? ApiResult.Failure }?.let { return it }
        return try {
            val orders =
                // 번호는 목록 기준으로 고정 (상세 응답이 달라도 키가 겹치지 않게)
                shipped.zip(details.filterIsInstance<ApiResult.Success<OrderDetailResponse>>())
                    .map { (order, ok) -> order.orderNo to ok.data.toOrderDetail(owner, tenancy) }
                    .filter { (_, detail) -> detail.myBranch }
                    .map { (orderNo, detail) ->
                        ArrivalOrder(
                            orderNo = orderNo,
                            shippedDate = detail.shippedDate ?: detail.requestedDate,
                            lines = detail.items.map {
                                ArrivalLine(it.lineNo, it.sku, it.name, it.quantity)
                            },
                        )
                    }
                    .distinctBy { it.orderNo }
                    .sortedBy { it.shippedDate }
            arrivalOrderCache.save(orders) // 연결이 안 될 때 마지막 목록을 쓰려고
            ApiResult.Success(orders)
        } catch (e: Exception) {
            ApiResult.Failure(null, "")
        }
    }

    // 연결이 안 될 때 쓰는 마지막 출고 발주 목록. 저장한 적이 없으면 null
    suspend fun cachedShippedForArrival(): List<ArrivalOrder>? = arrivalOrderCache.load()

    // 발주 요청. 성공하면 서버가 만든 발주번호와 상태를 돌려줌
    suspend fun submit(
        desiredArrivalDate: LocalDate,
        urgent: Boolean,
        memo: String,
        lines: List<Lines>,
    ): ApiResult<SubmitOrderResponse> = apiCall {
        api.submitOrders(
            SubmitOrderRequest(
                desiredArrivalDate = desiredArrivalDate.toString(), // yyyy-MM-dd
                urgency = if (urgent) "URGENT" else "NORMAL",
                memo = memo.trim().ifEmpty { null },
                lines = lines,
            ),
        )
    }.also { if (it is ApiResult.Success) _orderChanged.tryEmit(true) }

    suspend fun detail(soNumber: String): ApiResult<OrderDetailData> =
        when (val result = responseCache.call("order:$soNumber") { api.orderDetail(soNumber) }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> {
                val detail = result.data.toOrderDetail(tokenStorage.tokenWithOwner().second, tokenStorage.tenancyCode())
                // 창고 코드를 이름으로. 조회에 실패하면 코드 그대로 보여줌
                val (from, to) = coroutineScope {
                    val from = async { detail.fromWarehouse?.let { warehouseRepository.name(it) } }
                    val to = async { detail.toWarehouse?.let { warehouseRepository.name(it) } }
                    from.await() to to.await()
                }
                ApiResult.Success(detail.copy(fromWarehouse = from, toWarehouse = to))
            }
        }

    suspend fun cancel(soNumber: String): ApiResult<SubmitOrderResponse> =
        apiCall { api.cancel(soNumber) }
            .also { if (it is ApiResult.Success) _orderChanged.tryEmit(false) }

    suspend fun arrive(
        soNumber: String,
        receivedDate: String,
        lines: List<ArriveItem>,
        arrivalDifferenceReasonCode: String? = null,
        arrivalDifferenceNote: String? = null,
    ): ApiResult<SubmitOrderResponse> = apiCall {
        api.arrive(
            soNumber = soNumber,
            request = OrderArrivedRequest(
                receivedDate = receivedDate,
                arrivalDifferenceReasonCode = arrivalDifferenceReasonCode,
                arrivalDifferenceNote = arrivalDifferenceNote?.trim()?.ifEmpty { null },
                lines = lines
            )
        )
    }.also {
        if (it is ApiResult.Success) {
            arrivalOrderCache.remove(soNumber)
            _orderChanged.tryEmit(false)
        }
    }
}