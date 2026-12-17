package com.webapp.skuad.ui.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.navigation.OrderDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OrderDetailItem(
    val sku: String,
    val name: String,
    val unitPrice: Int,
    val quantity: Int, // 요청(= 보낸) 수량
    val received: Int? = null, // 도착완료일 때만
)

data class OrderDetailData(
    val orderNo: String,
    val status: OrderStatus,
    val requester: String,
    val requestedByMe: Boolean, // 내가 요청한 발주만 취소 가능
    val urgent: Boolean,
    val requestedDate: LocalDate,
    val desiredDate: LocalDate,
    val items: List<OrderDetailItem>,
    val shippedDate: LocalDate? = null,
    val arrivedDate: LocalDate? = null,
    val canceledDate: LocalDate? = null,
    val canceledBeforeApproval: Boolean = false,
    val rejectReason: String? = null,
    val fromWarehouse: String? = null,
    val toWarehouse: String? = null,
    val differenceReason: String? = null, // 수량이 다르게 도착한 이유. 발주 하나에 하나
) {
    val totalQuantity: Int get() = items.sumOf { it.quantity }
    val totalReceived: Int get() = items.sumOf { it.received ?: it.quantity }
    val totalPrice: Long get() = items.sumOf { it.unitPrice.toLong() * it.quantity }

    // 출고 전까지만 취소
    val cancelable: Boolean
        get() = requestedByMe && (status == OrderStatus.Requested || status == OrderStatus.Approved)
}

private val SampleUnitPrices = mapOf(
    "BRK-PAD-F-01" to 12_000,
    "FLT-AIR-01" to 15_000,
    "FLT-OIL-01" to 8_500,
    "WPR-BLD-600" to 9_000,
)

// shortcut: 발주 API 전까지 목록 샘플로 만드는 상세, API 연결 시 load()만 교체
internal fun sampleOrderDetail(orderNo: String): OrderDetailData? {
    val order = sampleOrders().firstOrNull { it.orderNo == orderNo } ?: return null
    val shipped = order.status == OrderStatus.Shipped || order.status == OrderStatus.Arrived
    return OrderDetailData(
        orderNo = order.orderNo,
        status = order.status,
        requester = "정민수",
        requestedByMe = true,
        urgent = order.status == OrderStatus.Approved,
        requestedDate = order.requestedDate,
        desiredDate = order.desiredDate,
        items = order.parts.mapIndexed { index, part ->
            val short = order.orderNo == "SO-2026-0002" && index == 1
            OrderDetailItem(
                sku = part.sku,
                name = part.name,
                unitPrice = SampleUnitPrices.getValue(part.sku),
                quantity = part.quantity,
                received = if (order.status == OrderStatus.Arrived) part.quantity - (if (short) 2 else 0) else null,
            )
        },
        shippedDate = if (shipped) order.requestedDate.plusDays(2) else null,
        arrivedDate = order.arrivedDate,
        fromWarehouse = "서울 중앙창고",
        toWarehouse = "강남지점 창고",
        differenceReason = if (order.orderNo == "SO-2026-0002") "배송 누락" else null,
    )
}

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val saleRepository: SaleRepository,
) : ViewModel() {

    private val orderNo = savedStateHandle.toRoute<OrderDetail>().orderNo

    private val _uiState = MutableStateFlow<UiState<OrderDetailData>>(UiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = saleRepository.detail(orderNo)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Failure -> UiState.Error(
                    when (result.code) {
                        401 -> AppError.Unauthorized
                        null -> AppError.Network
                        else -> AppError.Unknown(result.message)
                    },
                )
            }
        }
    }
    
    fun cancel() = _uiState.update { state ->
        if (state is UiState.Success && state.data.cancelable) {
            UiState.Success(
                state.data.copy(
                    status = OrderStatus.Canceled,
                    canceledDate = LocalDate.now(),
                    canceledBeforeApproval = state.data.status == OrderStatus.Requested,
                ),
            )
        } else {
            state
        }
    }
}
