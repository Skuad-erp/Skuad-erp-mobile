package com.webapp.skuad.ui.order

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.webapp.skuad.R
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.navigation.OrderDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OrderDetailItem(
    val lineNo: Int, // 서버 줄 번호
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
    val myBranch: Boolean = true, // 내 지점이 받는 발주만 도착 확인 가능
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
    val memo: String? = null, // 발주 메모. 자동 발주 표시도 여기에 옴
) {
    val totalQuantity: Int get() = items.sumOf { it.quantity }
    val totalReceived: Int get() = items.sumOf { it.received ?: it.quantity }
    val totalPrice: Long get() = items.sumOf { it.unitPrice.toLong() * it.quantity }

    // 서버 명세: 승인된 발주만 취소, 직원은 본인이 요청한 건만
    val cancelable: Boolean
        get() = requestedByMe && status == OrderStatus.Approved
}

private val SampleUnitPrices = mapOf(
    "BRK-PAD-F-01" to 12_000,
    "FLT-AIR-01" to 15_000,
    "FLT-OIL-01" to 8_500,
    "WPR-BLD-600" to 9_000,
)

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
                lineNo = index + 1,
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
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    private val orderNo = savedStateHandle.toRoute<OrderDetail>().orderNo

    private val _uiState = MutableStateFlow<UiState<OrderDetailData>>(UiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null // 복귀 · 취소 뒤 불러오기가 겹치면 이전 요청은 버림

    fun load() {
        loadJob?.cancel()
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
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

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    // 당겨서 새로고침: 보던 내용은 두고, 실패해도 그대로 둠
    fun refresh() {
        if (_isRefreshing.value || _uiState.value !is UiState.Success) return
        loadJob?.cancel()
        _isRefreshing.value = true
        loadJob = viewModelScope.launch {
            try {
                val result = saleRepository.detail(orderNo)
                if (result is ApiResult.Success) _uiState.value = UiState.Success(result.data)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    // 취소 중복 요청 막기
    private var isCanceling = false

    // 취소 실패 안내 문구. 화면이 보여준 뒤 clearCancelError로 지움
    private val _cancelError = MutableStateFlow<String?>(null)
    val cancelError = _cancelError.asStateFlow()

    fun clearCancelError() = _cancelError.update { null }

    fun cancel() {
        if (isCanceling) return
        isCanceling = true
        viewModelScope.launch {
            val result = saleRepository.cancel(orderNo)
            isCanceling = false
            when (result) {
                // 서버가 정한 취소 시각·상태를 그대로 보여주려고 다시 불러옴
                is ApiResult.Success -> load()
                is ApiResult.Failure -> _cancelError.value =
                    if (result.code == null) context.getString(R.string.order_new_submit_network_error) else result.message
            }
        }
    }
}
