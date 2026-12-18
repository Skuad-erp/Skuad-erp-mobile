package com.webapp.skuad.ui.scan

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.item.ItemRepository
import com.webapp.skuad.R
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.data.sales.model.toArriveItems
import com.webapp.skuad.data.scan.ArrivalScanStorage
import com.webapp.skuad.data.stock.StockRepository
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.remainingTotals
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.navigation.ScanCamera
import com.webapp.skuad.ui.scan.arrival.ArrivalConfirmInput
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ScanCameraViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val storage: ArrivalScanStorage,
    private val itemRepository: ItemRepository,
    private val saleRepository: SaleRepository,
    private val stockRepository: StockRepository,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    suspend fun skuStock(sku: String) = stockRepository.skuStock(sku)

    suspend fun partName(sku: String): String? = itemRepository.name(sku)

    // 서버의 출고된 발주. 불러오는 동안 · 실패 · 성공을 구분함
    private val shipped = MutableStateFlow<UiState<List<ArrivalOrder>>>(UiState.Loading)

    // 확정한 발주는 서버 목록을 다시 받기 전에도 바로 목록에서 뺌
    private val confirmedOrderNos = MutableStateFlow(emptySet<String>())
    private val orderNo = savedStateHandle.toRoute<ScanCamera>().orderNo

    val orders = combine(shipped, confirmedOrderNos) { state, confirmed ->
        if (state is UiState.Success) UiState.Success(state.data.filter { it.orderNo !in confirmed && (orderNo == null || it.orderNo == orderNo) }) else state
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private var loadJob: Job? = null

    init {
        loadOrders()
    }

    fun loadOrders() {
        loadJob?.cancel()
        shipped.value = UiState.Loading
        loadJob = viewModelScope.launch {
            shipped.value = when (val result = saleRepository.shippedForArrival()) {
                is ApiResult.Success -> UiState.Success(result.data)
                // 연결이 안 되면 마지막으로 받은 목록으로 계속 셈. 확정은 연결된 뒤에만 됨
                is ApiResult.Failure -> result.code.takeIf { it == null }
                    ?.let { saleRepository.cachedShippedForArrival() }
                    ?.let { UiState.Success(it) }
                    ?: UiState.Error(
                        when (result.code) {
                            401 -> AppError.Unauthorized
                            null -> AppError.Network
                            else -> AppError.Unknown(result.message)
                        },
                    )
            }
        }
    }

    val totals = storage.totals
        .stateIn<Map<String, Int>?>(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null
        ) // null = 읽는 중

    // 들어왔을 때 저장해 둔 기록이 있으면 그 시각을 알려줌
    private val _restoredAt = MutableStateFlow<Long?>(null)
    val restoredAt = _restoredAt.asStateFlow()

    init {
        viewModelScope.launch { _restoredAt.value = storage.savedAt() }
    }

    fun record(sku: String, quantity: Int) {
        _restoredAt.value = null
        save { it + (sku to quantity) }
    }

    // 도착 확정. 성공하면 null, 실패하면 시트에 보여줄 안내 문구. 서버 반영은 시트가 닫혀도 끝까지 기다림
    suspend fun confirm(
        order: ArrivalOrder,
        arrived: Map<String, Int>,
        input: ArrivalConfirmInput
    ): String? =
        viewModelScope.async {
            val result = saleRepository.arrive(
                soNumber = order.orderNo,
                receivedDate = input.receivedDate.toString(), // yyyy-MM-dd
                lines = order.toArriveItems(arrived),
                arrivalDifferenceReasonCode = input.reason?.code,
                arrivalDifferenceNote = input.memo,
            )
            when (result) {
                is ApiResult.Success -> {
                    _restoredAt.value = null
                    confirmedOrderNos.update { it + order.orderNo }
                    val pendingSkus = (shipped.value as? UiState.Success)?.data.orEmpty()
                        .filter { it.orderNo !in confirmedOrderNos.value }
                        .flatMap { pending -> pending.lines.map { it.sku } }
                        .toSet()
                    save { remainingTotals(it, arrived, pendingSkus) }
                    null
                }

                is ApiResult.Failure -> {
                    // 없거나 이미 처리된 발주라 목록이 서버와 다름
                    if (result.code == 404 || result.code == 409) loadOrders()
                    when {
                        result.code == null -> context.getString(R.string.scan_in_confirm_network_error)
                        result.message.isNotBlank() -> result.message
                        else -> context.getString(R.string.scan_in_confirm_failed)
                    }
                }
            }
        }.await()

    // 기록하고 바로 화면을 나가도 저장은 끝까지 함
    private fun save(transform: (Map<String, Int>) -> Map<String, Int>) {
        viewModelScope.launch {
            withContext(NonCancellable) { storage.update(transform) }
        }
    }
}
