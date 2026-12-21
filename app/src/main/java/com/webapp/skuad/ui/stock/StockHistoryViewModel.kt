package com.webapp.skuad.ui.stock

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.stock.MovementPageResult
import com.webapp.skuad.data.stock.StockRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.navigation.StockHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

// 이동 구분 = 탭 (전체는 null)
enum class StockMoveType(@param:StringRes val label: Int) {
    In(R.string.stock_history_filter_in), // 입고
    FieldUse(R.string.stock_history_filter_field), // 현장 사용 (정비에 꺼내 씀)
    Adjust(R.string.stock_history_type_adjust), // 재고 조정
}

// 이동 이력 한 건 (Figma M-WORKLOG 8:1019)
data class StockMoveLog(
    val id: String,
    val date: LocalDate, // 날짜별 그룹 (오늘 · 어제 · M/d)
    val time: String, // 14:35
    val type: StockMoveType,
    val reason: String, // 도착 확정, 파손, 실사
    val itemName: String,
    val sku: String,
    val quantity: String, // +8 EA, −1 EA, +2 SET (부품마다 단위가 달라 문자열)
    // 이하 이동 상세 바텀시트 (Figma 8:1042)
    val worker: String, // 처리자
    val warehouse: String,
    val source: String?, // 입고면 발주번호, 조정이면 없음
)

// 조회 기간 프리셋 (기간 선택 바텀시트 Figma 8:1085)
enum class HistoryPeriod(@param:StringRes val label: Int) {
    Today(R.string.stock_history_today),
    Week(R.string.stock_history_period_week),
    Month(R.string.stock_history_period_month),
    Quarter(R.string.stock_history_period_quarter), // 발주 목록의 기본 기간(서버 기본 90일)
    Custom(R.string.stock_history_period_custom),
}

data class PeriodRange(
    val period: HistoryPeriod,
    val from: LocalDate,
    val to: LocalDate,
)

// 프리셋 → 오늘까지의 기간 (Custom은 시트에서 고른 날짜를 그대로 씀)
fun HistoryPeriod.rangeUntil(today: LocalDate): PeriodRange = when (this) {
    HistoryPeriod.Today -> PeriodRange(this, today, today)
    HistoryPeriod.Week -> PeriodRange(this, today.minusDays(6), today)
    HistoryPeriod.Month, HistoryPeriod.Custom -> PeriodRange(this, today.minusDays(29), today)
    HistoryPeriod.Quarter -> PeriodRange(this, today.minusDays(89), today)
}

const val MaxPeriodDays = 365L // 조회 가능 최대 기간

// 탭 순서 = 필터 순서. null = 전체
val StockMoveFilters = listOf<StockMoveType?>(null, StockMoveType.In, StockMoveType.FieldUse, StockMoveType.Adjust)

// 한 탭의 목록. totalCount는 기간 줄의 "총 N건"
data class HistoryTabPage(
    val logs: List<StockMoveLog>, // 최신순
    val totalCount: Int,
    val page: Int = 1,
    val totalPages: Int = 1,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
)

data class StockHistoryData(
    val range: PeriodRange,
    val pages: Map<StockMoveType?, HistoryTabPage>,
) {
    // 이동 상세 시트처럼 탭과 관계없이 찾을 때
    fun findLog(id: String?) = pages.values.firstNotNullOfOrNull { page -> page.logs.firstOrNull { it.id == id } }
}

// 날짜를 오늘 기준으로 만들어서 오늘 · 어제 그룹이 항상 보임
internal fun sampleStockMoveLogs(today: LocalDate = LocalDate.now()) = listOf(
    StockMoveLog("0", today, "15:10", StockMoveType.FieldUse, "수리", "브레이크 패드 (앞)", "BRK-PAD-F-01", "−2 EA", "정민수", "강남지점 창고", null),
    StockMoveLog("1", today, "14:35", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+8 EA", "정민수", "강남지점 창고", "SO-2026-0002"),
    StockMoveLog("2", today, "09:14", StockMoveType.In, "도착 확정", "에어 클리너 카트리지", "FLT-AIR-01", "+60 EA", "정민수", "강남지점 창고", "SO-2026-0003"),
    StockMoveLog("3", today.minusDays(1), "17:22", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+2 SET", "김하늘", "강남지점 창고", "SO-2026-0001"),
    StockMoveLog("4", today.minusDays(1), "14:08", StockMoveType.Adjust, "파손", "점화 플러그", "ELC-PLG-01", "−1 EA", "정민수", "강남지점 창고", null),
    StockMoveLog("5", today.minusDays(1), "10:02", StockMoveType.Adjust, "실사", "와이퍼 블레이드 600mm", "WPR-BLD-600", "+1 EA", "김하늘", "강남지점 창고", null),
    StockMoveLog("6", today.minusDays(4), "16:40", StockMoveType.In, "도착 확정", "오일필터", "FLT-OIL-01", "+20 EA", "정민수", "강남지점 창고", "SO-2026-0004"),
    StockMoveLog("9", today.minusDays(4), "13:20", StockMoveType.FieldUse, "점검", "오일필터", "FLT-OIL-01", "−1 EA", "김하늘", "강남지점 창고", null),
    StockMoveLog("7", today.minusDays(4), "11:05", StockMoveType.In, "도착 확정", "냉각수 2L", "CLT-2L-01", "+12 EA", "정민수", "강남지점 창고", "SO-2026-0004"),
    StockMoveLog("8", today.minusDays(9), "15:30", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+10 EA", "김하늘", "강남지점 창고", "SO-2025-0098"),
)

internal fun sampleStockHistory(
    range: PeriodRange = HistoryPeriod.Month.rangeUntil(LocalDate.now()),
): StockHistoryData {
    val logs = sampleStockMoveLogs().filter { it.date in range.from..range.to }
    return StockHistoryData(
        range = range,
        pages = StockMoveFilters.associateWith { filter ->
            val list = logs.filter { filter == null || it.type == filter }
            HistoryTabPage(list, totalCount = list.size)
        },
    )
}

private fun MovementPageResult.toTabPage() = HistoryTabPage(logs, totalCount, page = 1, totalPages = totalPages)

private fun ApiResult.Failure.toAppError() = when (code) {
    401 -> AppError.Unauthorized
    null -> AppError.Network
    else -> AppError.Unknown(message)
}

@OptIn(FlowPreview::class)
@HiltViewModel
class StockHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val stockRepository: StockRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StockHistoryData>>(UiState.Loading)
    val uiState: StateFlow<UiState<StockHistoryData>> = _uiState.asStateFlow()

    // 재고 상세에서 들어오면 그 부품 코드로 검색된 상태로 시작 (홈 메뉴에서 오면 빈 값 = 전체)
    private val _query = MutableStateFlow(savedStateHandle.toRoute<StockHistory>().sku.orEmpty())
    val query: StateFlow<String> = _query.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // 기본 최근 30일. 기간을 바꾸면 그 기간으로 다시 불러옴 (init의 load()보다 먼저 초기화돼야 해서 위에 둠)
    private var range = HistoryPeriod.Month.rangeUntil(LocalDate.now())
    private var loadJob: Job? = null
    private var generation = 0 // load()마다 올려서, 이전 조건의 늦은 응답을 버림
    private var loadedKeyword = "" // 지금 화면의 목록을 만든 검색어. 추가 조회는 이 조건으로만

    init {
        load()
        // 검색어는 입력이 멈춘 뒤에 서버로 보냄. 화면을 로딩으로 바꾸면 키보드가 닫혀서 목록은 그대로 둠
        viewModelScope.launch { _query.drop(1).debounce(300).collect { load(showLoading = false) } }
    }

    // 처음 진입 · 오류 화면 "다시 시도" · 기간 변경 · 검색어 변경. 탭 4개의 첫 페이지를 함께 불러와 탭을 옮겨도 요청이 없음
    // keepOnError: 당겨서 새로고침이 실패해도 보던 목록은 그대로 둠
    fun load(showLoading: Boolean = true, keepOnError: Boolean = false) {
        loadJob?.cancel()
        generation++
        clearLoadingMore() // 버려질 추가 조회의 진행 표시가 남지 않게
        if (showLoading) _uiState.value = UiState.Loading
        val keyword = _query.value
        val range = range
        loadJob = viewModelScope.launch {
            val results = StockMoveFilters.map { filter ->
                async { filter to stockRepository.movements(keyword, filter, range, page = 1) }
            }.awaitAll()
            val pages = mutableMapOf<StockMoveType?, HistoryTabPage>()
            for ((filter, result) in results) {
                when (result) {
                    is ApiResult.Success -> pages[filter] = result.data.toTabPage()
                    is ApiResult.Failure -> {
                        if (!(keepOnError && _uiState.value is UiState.Success)) {
                            _uiState.value = UiState.Error(result.toAppError())
                        }
                        return@launch
                    }
                }
            }
            generation++ // 이 조회 도중에 시작된 추가 조회(옛 목록 기준)의 응답을 버림
            loadedKeyword = keyword
            _uiState.value = UiState.Success(StockHistoryData(range, pages))
        }
        // 성공 · 실패 어느 쪽이든 새로고침 표시는 끔. 새 조회로 대체된(취소된) 이전 조회는 끄지 않음
        loadJob?.let { job -> job.invokeOnCompletion { if (loadJob === job) _isRefreshing.value = false } }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        load(showLoading = false, keepOnError = true)
    }

    // 화면으로 돌아왔거나 연결이 돌아왔을 때: 처음 불러오는 중이면 그대로, 오류였으면 다시 시도, 아니면 목록은 두고 새로고침
    fun refreshIfNeeded() {
        when (_uiState.value) {
            is UiState.Loading -> Unit
            is UiState.Error -> load()
            else -> refresh()
        }
    }

    // 목록 끝에 가까워지면 호출. retry는 실패 뒤 "다시 시도" 버튼에서만 true
    fun loadMore(filter: StockMoveType?, retry: Boolean = false) {
        val data = (_uiState.value as? UiState.Success)?.data ?: return
        val current = data.pages[filter] ?: return
        if (current.isLoadingMore || current.page >= current.totalPages) return
        if (current.loadMoreFailed && !retry) return
        updatePage(filter) { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        val startedAt = generation
        viewModelScope.launch {
            val result = stockRepository.movements(loadedKeyword, filter, data.range, current.page + 1)
            if (startedAt != generation) return@launch // 그 사이 기간이나 검색어가 바뀜
            when (result) {
                is ApiResult.Success -> updatePage(filter) {
                    it.copy(
                        logs = (it.logs + result.data.logs).distinctBy { log -> log.id },
                        totalCount = result.data.totalCount,
                        page = it.page + 1,
                        totalPages = result.data.totalPages,
                        isLoadingMore = false,
                    )
                }

                is ApiResult.Failure -> updatePage(filter) {
                    it.copy(isLoadingMore = false, loadMoreFailed = true)
                }
            }
        }
    }

    private fun clearLoadingMore() {
        val data = (_uiState.value as? UiState.Success)?.data ?: return
        _uiState.value = UiState.Success(
            data.copy(pages = data.pages.mapValues { it.value.copy(isLoadingMore = false) }),
        )
    }

    private fun updatePage(filter: StockMoveType?, transform: (HistoryTabPage) -> HistoryTabPage) {
        val data = (_uiState.value as? UiState.Success)?.data ?: return
        val page = data.pages[filter] ?: return
        _uiState.value = UiState.Success(data.copy(pages = data.pages + (filter to transform(page))))
    }

    fun onPeriodChange(range: PeriodRange) {
        this.range = range
        load()
    }

    fun onQueryChange(query: String) = _query.update { query }
}
