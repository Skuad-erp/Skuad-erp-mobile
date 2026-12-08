package com.webapp.skuad.ui.stock

import androidx.lifecycle.ViewModel
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.row.StockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class StockData(
    val branchName: String,
    val branchCode: String,
    val stockItem: List<StockItem>
)

data class StockItem(
    val sku: String,
    val itemName: String,
    val amount: Int,
    val amountState: StockStatus, // 정상이면 Normal → 표시 안 함
)

// shortcut: 재고 API 전까지 화면·프리뷰가 같이 쓰는 샘플 (Figma M-INVENTORY 8:827), API 연결 시 load()만 교체
internal val SampleStockData = StockData(
    branchName = "서울 강남지점",
    branchCode = "GN01",
    stockItem = listOf(
        StockItem(sku = "BRK-PAD-F-01", itemName = "브레이크 패드 (앞)", amount = 12, amountState = StockStatus.Low),
        StockItem(sku = "FLT-AIR-01", itemName = "에어필터", amount = 3, amountState = StockStatus.Low),
        StockItem(sku = "WPR-BLD-600", itemName = "와이퍼 블레이드 600mm", amount = 18, amountState = StockStatus.Normal),
        StockItem(sku = "FLT-OIL-01", itemName = "오일필터", amount = 54, amountState = StockStatus.Normal),
        StockItem(sku = "ELC-RLY-12V", itemName = "릴레이 12V", amount = 0, amountState = StockStatus.Out),
        StockItem(sku = "CLT-2L-01", itemName = "냉각수 2L", amount = 9, amountState = StockStatus.Normal),
        StockItem(sku = "CLT-2L-02", itemName = "냉각수 2L", amount = 9, amountState = StockStatus.Normal),
        StockItem(sku = "CLT-2L-03", itemName = "냉각수 2L", amount = 9, amountState = StockStatus.Normal),
        StockItem(sku = "CLT-2L-04", itemName = "냉각수 2L", amount = 9, amountState = StockStatus.Normal),
        StockItem(sku = "CLT-2L-05", itemName = "냉각수 2L", amount = 9, amountState = StockStatus.Normal),
    ),
)

@HiltViewModel
class StockViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StockData>>(UiState.Loading)
    val uiState: StateFlow<UiState<StockData>> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query : StateFlow<String> = _query.asStateFlow()

    init {
        load()
    }

    // 처음 진입 · 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        // TODO : API 연동
        _uiState.value = UiState.Success(SampleStockData)
    }

    fun onQueryChange(query: String) = _query.update { query }
}
