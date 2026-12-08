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
)

data class StockHistoryData(
    val from: LocalDate, // 조회 기간
    val to: LocalDate,
    val logs: List<StockMoveLog>, // 최신순
)

// shortcut: 이력 API 전까지 화면·프리뷰가 같이 쓰는 샘플 (Figma 8:1019), API 연결 시 load()만 교체
// 날짜를 오늘 기준으로 만들어서 오늘 · 어제 그룹이 항상 보임
internal fun sampleStockHistory(today: LocalDate = LocalDate.now()) = StockHistoryData(
    from = today.minusDays(29), // 최근 30일
    to = today,
    logs = listOf(
        StockMoveLog("1", today, "14:35", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+8 EA"),
        StockMoveLog("2", today, "09:14", StockMoveType.In, "도착 확정", "에어 클리너 카트리지", "FLT-AIR-01", "+60 EA"),
        StockMoveLog("3", today.minusDays(1), "17:22", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+2 SET"),
        StockMoveLog("4", today.minusDays(1), "14:08", StockMoveType.Adjust, "파손", "점화 플러그", "ELC-PLG-01", "−1 EA"),
        StockMoveLog("5", today.minusDays(1), "10:02", StockMoveType.Adjust, "실사", "와이퍼 블레이드 600mm", "WPR-BLD-600", "+1 EA"),
        StockMoveLog("6", today.minusDays(4), "16:40", StockMoveType.In, "도착 확정", "오일필터", "FLT-OIL-01", "+20 EA"),
        StockMoveLog("7", today.minusDays(4), "11:05", StockMoveType.In, "도착 확정", "냉각수 2L", "CLT-2L-01", "+12 EA"),
        StockMoveLog("8", today.minusDays(9), "15:30", StockMoveType.In, "도착 확정", "브레이크 패드 (앞)", "BRK-PAD-F-01", "+10 EA"),
    ),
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

    init {
        load()
    }

    // 처음 진입 · 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        // TODO : API 연동
        _uiState.value = UiState.Success(sampleStockHistory())
    }

    fun onQueryChange(query: String) = _query.update { query }
}
