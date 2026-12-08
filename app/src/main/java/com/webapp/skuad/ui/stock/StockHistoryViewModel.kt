package com.webapp.skuad.ui.stock

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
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
    val memo: String?, // 사유 상세 (출고 10 · 도착 8 — 배송 누락)
)

// 조회 기간 프리셋 (기간 선택 바텀시트 Figma 8:1085)
enum class HistoryPeriod(@param:StringRes val label: Int) {
    Today(R.string.stock_history_today),
    Week(R.string.stock_history_period_week),
    Month(R.string.stock_history_period_month),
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
}

const val MaxPeriodDays = 365L // 조회 가능 최대 기간

data class StockHistoryData(
    val range: PeriodRange,
    val logs: List<StockMoveLog>, // 최신순
)

// shortcut: 이력 API 전까지 화면·프리뷰가 같이 쓰는 샘플 (Figma 8:1019), API 연결 시 load()만 교체
// 날짜를 오늘 기준으로 만들어서 오늘 · 어제 그룹이 항상 보임
internal fun sampleStockMoveLogs(today: LocalDate = LocalDate.now()) = listOf(
    StockMoveLog("0", today, "15:10", StockMoveType.FieldUse, "수리", "브레이크 패드 (앞)", "BRK-PAD-F-01", "−2 EA", "정민수", "강남지점 창고", null, null),
    StockMoveLog("1", today, "14:35", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+8 EA", "정민수", "강남지점 창고", "SO-2026-0002", "출고 10 · 도착 8 — 배송 누락"),
    StockMoveLog("2", today, "09:14", StockMoveType.In, "도착 확정", "에어 클리너 카트리지", "FLT-AIR-01", "+60 EA", "정민수", "강남지점 창고", "SO-2026-0003", null),
    StockMoveLog("3", today.minusDays(1), "17:22", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+2 SET", "김하늘", "강남지점 창고", "SO-2026-0001", null),
    StockMoveLog("4", today.minusDays(1), "14:08", StockMoveType.Adjust, "파손", "점화 플러그", "ELC-PLG-01", "−1 EA", "정민수", "강남지점 창고", null, "박스 개봉 중 파손"),
    StockMoveLog("5", today.minusDays(1), "10:02", StockMoveType.Adjust, "실사", "와이퍼 블레이드 600mm", "WPR-BLD-600", "+1 EA", "김하늘", "강남지점 창고", null, "월말 실사 수량 차이"),
    StockMoveLog("6", today.minusDays(4), "16:40", StockMoveType.In, "도착 확정", "오일필터", "FLT-OIL-01", "+20 EA", "정민수", "강남지점 창고", "SO-2026-0004", null),
    StockMoveLog("9", today.minusDays(4), "13:20", StockMoveType.FieldUse, "점검", "오일필터", "FLT-OIL-01", "−1 EA", "김하늘", "강남지점 창고", null, null),
    StockMoveLog("7", today.minusDays(4), "11:05", StockMoveType.In, "도착 확정", "냉각수 2L", "CLT-2L-01", "+12 EA", "정민수", "강남지점 창고", "SO-2026-0004", null),
    StockMoveLog("8", today.minusDays(9), "15:30", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+10 EA", "김하늘", "강남지점 창고", "SO-2025-0098", null),
)

internal fun sampleStockHistory(
    range: PeriodRange = HistoryPeriod.Month.rangeUntil(LocalDate.now()),
) = StockHistoryData(
    range = range,
    logs = sampleStockMoveLogs().filter { it.date in range.from..range.to },
)

@HiltViewModel
class StockHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StockHistoryData>>(UiState.Loading)
    val uiState: StateFlow<UiState<StockHistoryData>> = _uiState.asStateFlow()

    // 재고 상세에서 들어오면 그 부품 코드로 검색된 상태로 시작 (홈 메뉴에서 오면 빈 값 = 전체)
    private val _query = MutableStateFlow(savedStateHandle.toRoute<StockHistory>().sku.orEmpty())
    val query: StateFlow<String> = _query.asStateFlow()

    // 기본 최근 30일. 기간을 바꾸면 그 기간으로 다시 불러옴 (init의 load()보다 먼저 초기화돼야 해서 위에 둠)
    private var range = HistoryPeriod.Month.rangeUntil(LocalDate.now())

    init {
        load()
    }

    // 처음 진입 · 오류 화면 "다시 시도" · 기간 변경에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        // TODO : API 연동 (range.from ~ range.to)
        _uiState.value = UiState.Success(sampleStockHistory(range))
    }

    fun onPeriodChange(range: PeriodRange) {
        this.range = range
        load()
    }

    fun onQueryChange(query: String) = _query.update { query }
}
