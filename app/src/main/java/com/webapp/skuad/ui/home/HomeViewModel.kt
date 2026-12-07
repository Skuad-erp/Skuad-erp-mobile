package com.webapp.skuad.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.network.NetworkMonitor
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// 홈 화면 전용 묶음 → ui/home (HomeViewModel 파일 안이나 옆)
data class HomeSummary(
    val userName: String,
    val branchName: String,
    val branchCode: String,
    val arrivalPendingCount: Int,
    val shortageCount: Int,
    val outOfStockCount: Int,
    val recentActivities: List<StockActivity>,
    // 오프라인에서 기기에 저장해 둔 도착 기록의 발주번호. 있고 온라인이면 홈 맨 위에 "이어서 확정" 표시
    // TODO: 오프라인 작업 때 Room에 저장된 기록에서 채우기
    val savedArrivalOrderNo: String? = null,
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
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    // 확정은 연결된 뒤에만 가능해서 오프라인이면 "이어서 확정" 배너를 숨김 (Figma 8:434)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = true)

    private val _uiState = MutableStateFlow<UiState<HomeSummary>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeSummary>> = _uiState.asStateFlow()

    init {
        load()
    }

    // 처음 진입, 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        // TODO : API 연동
        _uiState.value = UiState.Success(
            HomeSummary(
                userName = "정민수",
                branchName = "서울 강남지점",
                branchCode = "GN01",
                arrivalPendingCount = 2,
                shortageCount = 5,
                outOfStockCount = 1,
                recentActivities = listOf<StockActivity>(
                    StockActivity(
                        time = "10:24",
                        type = "입고",
                        partName = "브레이크 패드(앞)",
                        partCode = "BRK-PAD-F-01",
                        quantity = "+30 EA"
                    ),
                    StockActivity(
                        time = "10:34",
                        type = "입고",
                        partName = "브레이크 패드(뒤)",
                        partCode = "BRK-PAD-B-01",
                        quantity = "+20 EA"
                    ),
                )
            )
        )
    }
}