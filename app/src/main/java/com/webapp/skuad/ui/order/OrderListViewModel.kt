package com.webapp.skuad.ui.order

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

data class OrderSummary(
    val orderNo: String, // SO-2026-0014
    val status: OrderStatus,
    val requestedDate: LocalDate,
    val desiredDate: LocalDate, // 도착 희망일
    val arrivedDate: LocalDate?, // 도착완료일 때만
    val parts: List<OrderPart>,
) {
    val totalQuantity: Int get() = parts.sumOf { it.quantity }
}

internal fun sampleOrderList(today: LocalDate = LocalDate.now()): List<OrderSummary> {
    val brakePad = "BRK-PAD-F-01" to "브레이크 패드 (앞)"
    val airFilter = "FLT-AIR-01" to "에어필터"
    val oilFilter = "FLT-OIL-01" to "오일필터"
    val wiper = "WPR-BLD-600" to "와이퍼 블레이드 600mm"
    fun part(p: Pair<String, String>, qty: Int) = OrderPart(p.first, p.second, qty)

    return listOf(
        OrderSummary("SO-2026-0014", OrderStatus.Requested, today.minusDays(5), today.plusDays(2), null, listOf(part(brakePad, 10), part(airFilter, 20))),
        OrderSummary("SO-2026-0004", OrderStatus.Approved, today.minusDays(7), today, null, listOf(part(brakePad, 4), part(airFilter, 10), part(oilFilter, 10))),
        OrderSummary("SO-2026-0003", OrderStatus.Shipped, today.minusDays(10), today.minusDays(7), null, listOf(part(brakePad, 4), part(airFilter, 10), part(oilFilter, 20), part(wiper, 7))),
        OrderSummary("SO-2026-0002", OrderStatus.Arrived, today.minusDays(13), today.minusDays(6), today.minusDays(6), listOf(part(brakePad, 8), part(oilFilter, 6), part(wiper, 4))),
        OrderSummary("SO-2026-0001", OrderStatus.Arrived, today.minusDays(20), today.minusDays(13), today.minusDays(13), listOf(part(airFilter, 40), part(oilFilter, 40), part(wiper, 20))),
    )
}

@HiltViewModel
class OrderListViewModel @Inject constructor() : ViewModel() {

    // shortcut: 지점 정보 고정값, 로그인 API 연결 시 내 정보에서 가져옴
    val branchLabel = "서울 강남지점 · GN01"

    private val _uiState = MutableStateFlow<UiState<List<OrderSummary>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<OrderSummary>>> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = UiState.Loading
        // TODO : API 연동
        val orders = sampleOrderList()
        _uiState.value = if (orders.isEmpty()) UiState.Empty else UiState.Success(orders)
    }
}
