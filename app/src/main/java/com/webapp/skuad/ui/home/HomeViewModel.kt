package com.webapp.skuad.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.NetworkMonitor
import com.webapp.skuad.data.auth.AuthRepository
import com.webapp.skuad.data.drafts.DraftStore
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val shortageCount: Int,
    val outOfStockCount: Int,
    val recentActivities: List<StockActivity>,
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
    draftStore: DraftStore,
    private val authRepository: AuthRepository,
    private val saleRepository: SaleRepository,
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
    private var arrivalPendingCount: Int? = null
    private var arrivalPendingFailed = false

    init {
        load()
    }

    // 처음 진입, 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        loadJob?.cancel()
        arrivalPendingCount = null
        arrivalPendingFailed = false
        loadJob = viewModelScope.launch {

            // 발주를 등록·취소하면 개수가 바뀌므로 다시 불러옴. 실패해도 홈 전체는 막지 않음
            launch { refreshArrivalPending() }
            launch { saleRepository.orderChanged.collect { refreshArrivalPending() } }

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
        arrivalJob = viewModelScope.launch { loadArrivalPending() }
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

    // 이름과 도착 확인 대기 외에는 API 명세가 나올 때까지 샘플
    private fun summary(userName: String) = HomeSummary(
        userName = userName,
        arrivalPendingCount = arrivalPendingCount,
        arrivalPendingFailed = arrivalPendingFailed,
        shortageCount = 5,
        outOfStockCount = 1,
        recentActivities = listOf(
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
        ),
    )
}
