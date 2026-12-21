package com.webapp.skuad.ui.order

import kotlinx.coroutines.Job
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.R
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.stock.HistoryPeriod
import com.webapp.skuad.ui.stock.PeriodRange
import com.webapp.skuad.ui.stock.rangeUntil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class OrderStatus(@param:StringRes val label: Int) {
    Requested(R.string.order_status_requested),
    Approved(R.string.order_status_approved),
    Shipped(R.string.order_status_shipped),
    Arrived(R.string.order_status_arrived),
    Rejected(R.string.order_status_rejected),
    Canceled(R.string.order_status_canceled),
}

data class OrderPart(
    val sku: String,
    val name: String,
    val quantity: Int,
)

// 목록 한 줄. 서버 목록 응답이 주는 값만 가짐
data class OrderSummary(
    val orderNo: String, // SO-2026-0014
    val status: OrderStatus,
    val requestedDate: LocalDate,
    val lineCount: Int, // 품목 종류 수
    val totalQuantity: Int?, // 단위가 섞이면 null
    val totalQuantityUnit: String?, // EA 등, totalQuantity와 함께 null
    val myBranch: Boolean = true, // 내 지점이 받는 발주만 도착 확인 필요로 강조
)

data class SampleOrder(
    val orderNo: String,
    val status: OrderStatus,
    val requestedDate: LocalDate,
    val desiredDate: LocalDate, // 도착 희망일
    val arrivedDate: LocalDate?, // 도착완료일 때만
    val parts: List<OrderPart>,
)

internal fun sampleOrderList(today: LocalDate = LocalDate.now()): List<OrderSummary> =
    sampleOrders(today).map {
        OrderSummary(
            it.orderNo,
            it.status,
            it.requestedDate,
            it.parts.size,
            it.parts.sumOf { part -> part.quantity },
            "EA"
        )
    }

internal fun sampleOrders(today: LocalDate = LocalDate.now()): List<SampleOrder> {
    val brakePad = "BRK-PAD-F-01" to "브레이크 패드 (앞)"
    val airFilter = "FLT-AIR-01" to "에어필터"
    val oilFilter = "FLT-OIL-01" to "오일필터"
    val wiper = "WPR-BLD-600" to "와이퍼 블레이드 600mm"
    fun part(p: Pair<String, String>, qty: Int) = OrderPart(p.first, p.second, qty)

    return listOf(
        SampleOrder(
            "SO-2026-0014",
            OrderStatus.Requested,
            today.minusDays(5),
            today.plusDays(2),
            null,
            listOf(part(brakePad, 10), part(airFilter, 20))
        ),
        SampleOrder(
            "SO-2026-0004",
            OrderStatus.Approved,
            today.minusDays(7),
            today,
            null,
            listOf(part(brakePad, 4), part(airFilter, 10), part(oilFilter, 10))
        ),
        SampleOrder(
            "SO-2026-0003",
            OrderStatus.Shipped,
            today.minusDays(10),
            today.minusDays(7),
            null,
            listOf(part(brakePad, 4), part(airFilter, 10), part(oilFilter, 20), part(wiper, 7))
        ),
        SampleOrder(
            "SO-2026-0002",
            OrderStatus.Arrived,
            today.minusDays(13),
            today.minusDays(6),
            today.minusDays(6),
            listOf(part(brakePad, 8), part(oilFilter, 6), part(wiper, 4))
        ),
        SampleOrder(
            "SO-2026-0001",
            OrderStatus.Arrived,
            today.minusDays(20),
            today.minusDays(13),
            today.minusDays(13),
            listOf(part(airFilter, 40), part(oilFilter, 40), part(wiper, 20))
        ),
    )
}

// 목록 화면 상태. 아래로 스크롤해 다음 페이지를 불러오는 중인지, 실패했는지를 같이 가짐
// 서버 목록은 기본으로 반려 · 취소를 빼서 따로 조회
enum class OrderFilter(val statuses: String?) {
    All("REQUESTED,APPROVED,SHIPPED,RECEIVED,REJECTED,CANCELED"),
    Closed("REJECTED,CANCELED"),
}
private const val PageSize = 20

// 보이는 줄(0부터)이 속한 서버 페이지. 불러온 페이지를 넘지 않음
internal fun pagesToRefresh(visible: IntRange, loadedPages: Int): IntRange =
    (visible.first / PageSize + 1).coerceAtMost(loadedPages)..(visible.last / PageSize + 1).coerceAtMost(loadedPages)

// 다시 받은 페이지를 목록에 합침. 길이를 줄이지 않아야 보던 위치가 유지됨
// 1페이지만 새 발주를 위에 넣고, 그 뒤 페이지는 있던 줄의 값만 바꿈
internal fun mergeOrders(old: List<OrderSummary>, fresh: List<OrderSummary>, isFirstPage: Boolean): List<OrderSummary> {
    if (isFirstPage) return (fresh + old).distinctBy { it.orderNo }
    val byNo = fresh.associateBy { it.orderNo }
    return old.map { byNo[it.orderNo] ?: it }
}

data class OrderListState(
    val orders: List<OrderSummary>,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
)

@HiltViewModel
class OrderListViewModel @Inject constructor(
    private val saleRepository: SaleRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<OrderListState>>(UiState.Loading)
    val uiState: StateFlow<UiState<OrderListState>> = _uiState.asStateFlow()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _filter = MutableStateFlow(OrderFilter.All)
    val filter: StateFlow<OrderFilter> = _filter.asStateFlow()

    fun onFilterChange(filter: OrderFilter) {
        if (_filter.value == filter) return
        _filter.value = filter
        load()
    }

    private val _range = MutableStateFlow(HistoryPeriod.Quarter.rangeUntil(LocalDate.now()))
    val range: StateFlow<PeriodRange> = _range.asStateFlow()

    fun onPeriodChange(range: PeriodRange) {
        _range.value = range
        load()
    }

    // 프리셋은 요청할 때마다 오늘 기준으로 다시 계산: 앱을 켜 둔 채 날이 바뀌어도 새 발주가 빠지지 않게
    private fun requestRange(): PeriodRange =
        _range.value.let { if (it.period == HistoryPeriod.Custom) it else it.period.rangeUntil(LocalDate.now()) }

    private var page = 1 // 마지막으로 불러온 페이지
    private var totalPages = 1
    private var refreshPending = false // 새로고침 중에 변경 알림이 온 경우
    private var loadJob: Job? = null // load()와 loadMore()는 동시에 하나만 실행
    private var visibleJob: Job? = null // 보이는 페이지만 갱신. 처음부터 다시 받으면 버림
    private var visibleRange = 0..0 // 화면에 보이는 줄

    init {
        load()
        viewModelScope.launch {
            saleRepository.orderChanged.collect { created ->
                // 새 발주는 맨 위에 보여야 해서 처음부터, 취소 · 도착은 보던 위치를 지키며 갱신
                if (created || _uiState.value !is UiState.Success) refresh() else refreshVisible()
            }
        }
    }

    // 처음 진입, 오류 화면 "다시 시도"에서 호출. 항상 1페이지부터
    fun load() {
        loadJob?.cancel()
        visibleJob?.cancel()
        visibleRange = 0..0
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = when (val result = saleRepository.orderList(page = 1, statuses = _filter.value.statuses, range = requestRange())) {
                is ApiResult.Success -> {
                    page = 1
                    totalPages = result.data.totalPages
                    if (result.data.orders.isEmpty()) UiState.Empty else UiState.Success(
                        OrderListState(result.data.orders)
                    )
                }

                is ApiResult.Failure -> UiState.Error(result.toAppError())
            }
        }
    }

    private fun ApiResult.Failure.toAppError() = when (code) {
        401 -> AppError.Unauthorized
        null -> AppError.Network
        else -> AppError.Unknown(message)
    }

    // 목록 끝에 가까워지면 호출. retry는 실패 뒤 "다시 시도" 버튼에서만 true
    fun loadMore(retry: Boolean = false) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (current.isLoadingMore || _isRefreshing.value || page >= totalPages) return
        if (current.loadMoreFailed && !retry) return // 실패 뒤에는 버튼으로만 다시 시도
        _uiState.value = UiState.Success(current.copy(isLoadingMore = true, loadMoreFailed = false))
        loadJob = viewModelScope.launch {
            val result = saleRepository.orderList(page = page + 1, statuses = _filter.value.statuses, range = requestRange())
            // 요청하는 사이 보이는 페이지가 갱신됐을 수 있어 지금 목록에 붙임
            val latest = (_uiState.value as? UiState.Success)?.data ?: current
            when (result) {
                is ApiResult.Success -> {
                    page += 1
                    totalPages = result.data.totalPages
                    // 그 사이 새 발주가 생기면 페이지가 밀려 같은 발주가 또 올 수 있어 중복을 뺌
                    val merged = (latest.orders + result.data.orders).distinctBy { it.orderNo }
                    _uiState.value = UiState.Success(OrderListState(merged))
                }

                // 기존 목록은 두고 맨 아래에서만 다시 시도하게 함
                is ApiResult.Failure -> _uiState.value =
                    UiState.Success(latest.copy(isLoadingMore = false, loadMoreFailed = true))
            }
        }
    }

    // 화면으로 돌아왔거나 연결이 돌아왔을 때: 처음 불러오는 중이면 그대로, 오류였으면 다시 시도, 아니면 목록은 두고 새로고침
    fun refreshIfNeeded() {
        when (_uiState.value) {
            is UiState.Loading -> Unit
            is UiState.Error -> load()
            is UiState.Empty -> refresh()
            is UiState.Success -> refreshVisible()
        }
    }

    fun onVisibleRangeChange(range: IntRange) {
        visibleRange = range
    }

    // 몇 페이지를 불러왔든 보고 있는 페이지(1~2개)만 다시 받음. 실패하면 보던 값을 둠
    private fun refreshVisible() {
        if (_isRefreshing.value) return
        visibleJob?.cancel()
        val statuses = _filter.value.statuses
        val range = requestRange()
        visibleJob = viewModelScope.launch {
            for (target in pagesToRefresh(visibleRange, page)) {
                val result = saleRepository.orderList(page = target, statuses = statuses, range = range)
                        as? ApiResult.Success ?: continue
                val current = (_uiState.value as? UiState.Success)?.data ?: return@launch
                totalPages = result.data.totalPages
                val merged = mergeOrders(current.orders, result.data.orders, isFirstPage = target == 1)
                _uiState.value = UiState.Success(current.copy(orders = merged))
            }
        }
    }

    fun refresh() {

        if (_isRefreshing.value) {
            refreshPending = true // 진행 중인 조회가 옛 상태일 수 있어 끝난 뒤 한 번 더
            return
        }

        loadJob?.cancel()
        visibleJob?.cancel()
        _isRefreshing.value = true

        loadJob = viewModelScope.launch {
            try {
                val result = saleRepository.orderList(page = 1, statuses = _filter.value.statuses, range = requestRange())
                when (result) {
                    is ApiResult.Failure -> {
                        val s = _uiState.value
                        if (s is UiState.Success) {
                            // 목록은 두고 맴도는 스피너만 끈다
                            _uiState.value = UiState.Success(s.data.copy(isLoadingMore = false))
                        } else if (s is UiState.Loading) {
                            // 첫 조회가 취소된 채 멈추지 않게 오류 화면으로 보낸다
                            _uiState.value = UiState.Error(result.toAppError())
                        }
                    }

                    is ApiResult.Success -> {
                        page = 1
                        totalPages = result.data.totalPages
                        _uiState.value =
                            if (result.data.orders.isEmpty()) UiState.Empty else UiState.Success(
                                OrderListState(result.data.orders)
                            )
                    }
                }

            } finally {
                _isRefreshing.value = false
                // load() 등으로 취소된 경우에는 다시 하지 않음
                val again = refreshPending && isActive
                refreshPending = false
                if (again) refresh()
            }
        }

    }
}
