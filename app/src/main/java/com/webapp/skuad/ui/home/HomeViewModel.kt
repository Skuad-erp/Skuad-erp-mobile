package com.webapp.skuad.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.NetworkMonitor
import com.webapp.skuad.data.auth.AuthRepository
import com.webapp.skuad.data.drafts.DraftStore
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.data.stock.StockRepository
import com.webapp.skuad.ui.stock.HistoryPeriod
import com.webapp.skuad.ui.stock.StockMoveLog
import com.webapp.skuad.ui.stock.StockMoveType
import com.webapp.skuad.ui.stock.rangeUntil
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// 홈 화면 전용 묶음 → ui/home (HomeViewModel 파일 안이나 옆)
data class HomeSummary(
    val userName: String,
    val arrivalPendingCount: Int?, // null이고 실패도 아니면 불러오는 중
    val arrivalPendingFailed: Boolean = false,
    val shortageCount: Int?, // null이고 실패도 아니면 불러오는 중
    val outOfStockCount: Int?,
    val stockSummaryFailed: Boolean = false,
    val recentActivities: List<StockActivity>?, // null이고 실패도 아니면 불러오는 중
    val recentActivitiesFailed: Boolean = false,
)

// 재고 이동 이력 화면에서도 쓸 한 줄 → domain/model
data class StockActivity(
    val time: String,      // 10:24
    val type: String,      // 입고
    val partName: String,  // 브레이크 패드 (앞)
    val partCode: String,  // BRK-PAD-F-01
    val quantity: String,  // +8 EA
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val networkMonitor: NetworkMonitor,
    draftStore: DraftStore,
    private val authRepository: AuthRepository,
    private val saleRepository: SaleRepository,
    private val stockRepository: StockRepository,
) : ViewModel() {

    // 임시 저장한 항목 수. 0이면 홈의 "임시 저장" 줄을 숨김
    val draftCount: StateFlow<Int> = draftStore.drafts
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = 0)

    // 확정은 연결된 뒤에만 가능해서 오프라인이면 "임시 저장" 줄을 숨김 (Figma 8:434)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = true)

    private val _uiState = MutableStateFlow<UiState<HomeSummary>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeSummary>> = _uiState.asStateFlow()

    private var loadJob: Job? = null // init보다 먼저 선언해야 load()가 넣은 값이 안 덮임
    private var arrivalJob: Job? = null
    private var reconnects = 0 // 연결이 복구된 횟수. 요청 도중 복구됐는지 비교하는 데 씀
    private var arrivalPendingCount: Int? = null
    private var arrivalPendingFailed = false
    private var shortageCount: Int? = null
    private var outOfStockCount: Int? = null
    private var stockSummaryFailed = false
    private var recentActivities: List<StockActivity>? = null
    private var recentActivitiesFailed = false

    init {
        load()
    }

    // 처음 진입, 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        loadJob?.cancel()
        arrivalJob?.cancel()
        arrivalPendingCount = null
        arrivalPendingFailed = false
        shortageCount = null
        outOfStockCount = null
        stockSummaryFailed = false
        recentActivities = null
        recentActivitiesFailed = false
        loadJob = viewModelScope.launch {

            // 발주를 등록·취소하면 개수가 바뀌므로 다시 불러옴. 실패해도 홈 전체는 막지 않음
            launch { refreshArrivalPending() }
            launch { saleRepository.orderChanged.collect { refreshArrivalPending() } }
            // 최근 재고 이력은 이동 이력 API(MV-01)의 최근 7일 중 최신 몇 건. 실패해도 홈 전체는 막지 않음
            launch { retrying({ recentActivitiesFailed }) { loadRecentActivities() } }
            // 부족 · 품절 개수. 실패해도 홈 전체는 막지 않음
            launch { retrying({ stockSummaryFailed }) { loadStockSummary() } }
            // 오프라인에서 실패한 영역은 연결이 돌아오면 다시 불러옴 (홈에는 영역별 재시도 버튼이 없음)
            launch {
                networkMonitor.isOnline.distinctUntilChanged().drop(1).filter { it }.collect {
                    reconnects++
                    retryFailedParts()
                }
            }

            // 저장소에 이름이 생기면 어디서 가져왔든 화면에 반영
            launch {
                authRepository.userName.filterNotNull().collect {
                    //여기서 대기
                    _uiState.value = UiState.Success(summary(it))
                }
                _uiState.value = UiState.Error(AppError.Unknown(""))    // 위에서 끝나면 저장소 읽기에 실패했을 때
            }

            // 저장된 이름이 없을 때만 서버에서 가져옴 (가져오면 저장소에 남음)
            if (authRepository.userName.first() == null) {
                val result = authRepository.userMe()
                if (result is ApiResult.Failure && authRepository.userName.first() == null) {
                    _uiState.value = UiState.Error(
                        when (result.code) {
                            401 -> AppError.Unauthorized
                            null -> AppError.Network
                            else -> AppError.Unknown(result.message)
                        }
                    )
                }
            }

        }
    }

    // 조회가 겹치면 이전 것을 취소해 늦게 온 옛 응답이 최신 개수를 덮지 않게 함
    private fun refreshArrivalPending() {
        arrivalJob?.cancel()
        arrivalJob = viewModelScope.launch { retrying({ arrivalPendingFailed }) { loadArrivalPending() } }
    }

    // 도착 확인 대기 = 출고된(SHIPPED) 발주 개수. 이미 보이는 값이 있으면 실패해도 그대로 둠
    private suspend fun loadArrivalPending() {
        when (val result = saleRepository.ordersSummary()) {
            is ApiResult.Success -> {
                arrivalPendingCount = result.data.shippedCount
                arrivalPendingFailed = false
            }

            is ApiResult.Failure -> arrivalPendingFailed = arrivalPendingCount == null
        }
        (_uiState.value as? UiState.Success)?.let {
            _uiState.value = UiState.Success(
                it.data.copy(
                    arrivalPendingCount = arrivalPendingCount,
                    arrivalPendingFailed = arrivalPendingFailed,
                ),
            )
        }
    }

    // 연결이 복구되기 전에 이미 실패한 영역을 다시 불러옴. 현재 load()의 자식이라 load()가 다시 불러오면 같이 취소됨
    private suspend fun retryFailedParts() = coroutineScope {
        if (arrivalPendingFailed) refreshArrivalPending()
        if (stockSummaryFailed) launch { loadStockSummary() }
        if (recentActivitiesFailed) launch { loadRecentActivities() }
    }

    // 요청 도중 연결이 복구됐는데 그 요청이 실패하면 한 번 더 시도 (복구 시점엔 실패 표시가 아직 없어 위 재시도가 건너뜀)
    private suspend fun retrying(failed: () -> Boolean, block: suspend () -> Unit) {
        val seen = reconnects
        block()
        if (failed() && reconnects != seen) block()
    }

    private suspend fun loadStockSummary() {
        when (val result = stockRepository.summary()) {
            is ApiResult.Success -> {
                shortageCount = result.data.shortageCount
                outOfStockCount = result.data.outOfStockCount
                stockSummaryFailed = false
            }

            is ApiResult.Failure -> stockSummaryFailed = true
        }
        (_uiState.value as? UiState.Success)?.let {
            _uiState.value = UiState.Success(
                it.data.copy(
                    shortageCount = shortageCount,
                    outOfStockCount = outOfStockCount,
                    stockSummaryFailed = stockSummaryFailed,
                ),
            )
        }
    }

    private suspend fun loadRecentActivities() {
        val today = LocalDate.now()
        when (val result = stockRepository.movements("", null, HistoryPeriod.Week.rangeUntil(today), page = 1)) {
            is ApiResult.Success -> {
                recentActivities = result.data.logs.take(RecentActivityCount).map { it.toActivity(today) }
                recentActivitiesFailed = false
            }

            is ApiResult.Failure -> recentActivitiesFailed = true
        }
        (_uiState.value as? UiState.Success)?.let {
            _uiState.value = UiState.Success(
                it.data.copy(
                    recentActivities = recentActivities,
                    recentActivitiesFailed = recentActivitiesFailed,
                ),
            )
        }
    }

    // 이름 · 도착 확인 대기 · 부족 · 품절 · 최근 이력
    private fun summary(userName: String) = HomeSummary(
        userName = userName,
        arrivalPendingCount = arrivalPendingCount,
        arrivalPendingFailed = arrivalPendingFailed,
        shortageCount = shortageCount,
        outOfStockCount = outOfStockCount,
        stockSummaryFailed = stockSummaryFailed,
        recentActivities = recentActivities,
        recentActivitiesFailed = recentActivitiesFailed,
    )
}

private const val RecentActivityCount = 5
private val DayFormat = DateTimeFormatter.ofPattern("M/d")

// 오늘이면 시각, 어제면 "어제", 그 밖에는 월/일. 수량은 응답에 단위가 없어 숫자만
private fun StockMoveLog.toActivity(today: LocalDate) = StockActivity(
    time = when (date) {
        today -> time
        today.minusDays(1) -> "어제"
        else -> date.format(DayFormat)
    },
    type = when (type) {
        StockMoveType.In -> "입고"
        StockMoveType.FieldUse -> "현장 사용"
        StockMoveType.Adjust -> "재고 조정"
    },
    partName = itemName,
    partCode = sku,
    quantity = quantity,
)
