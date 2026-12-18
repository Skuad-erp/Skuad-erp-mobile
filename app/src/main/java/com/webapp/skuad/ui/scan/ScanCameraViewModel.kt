package com.webapp.skuad.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.data.item.ItemRepository
import com.webapp.skuad.data.scan.ArrivalScanStorage
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.remainingTotals
import com.webapp.skuad.ui.order.OrderStatus
import com.webapp.skuad.ui.order.sampleOrderDetail
import com.webapp.skuad.ui.order.sampleOrderList
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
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
    private val storage: ArrivalScanStorage,
    private val itemRepository: ItemRepository,
) : ViewModel() {

    suspend fun partName(sku: String): String? = itemRepository.name(sku)


    // shortcut: 샘플 발주를 씀, 발주 API 연결 시 출고된 발주 상세 조회로 교체
    private val shippedOrders: List<ArrivalOrder> = sampleOrderList()
        .filter { it.status == OrderStatus.Shipped }
        .mapNotNull { sampleOrderDetail(it.orderNo) }
        .map { detail ->
            ArrivalOrder(
                orderNo = detail.orderNo,
                shippedDate = detail.shippedDate ?: detail.requestedDate,
                lines = detail.items.map { ArrivalLine(it.sku, it.name, it.quantity) },
            )
        }
        .sortedBy { it.shippedDate }

    // TODO: 도착 확정 API가 없어 확정한 발주는 이 화면에 있는 동안만 목록에서 뺌
    private val confirmedOrderNos = MutableStateFlow(emptySet<String>())
    val orders = confirmedOrderNos
        .map { confirmed -> shippedOrders.filter { it.orderNo !in confirmed } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, shippedOrders)

    val totals = storage.totals
        .stateIn<Map<String, Int>?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null) // null = 읽는 중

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

    // TODO: 도착 확정 API 호출(도착일 · 차이 사유 · 메모), 지금은 확정한 몫의 기록만 지움
    fun confirm(orderNo: String, arrived: Map<String, Int>) {
        _restoredAt.value = null
        confirmedOrderNos.update { it + orderNo }
        val pendingSkus = shippedOrders
            .filter { it.orderNo !in confirmedOrderNos.value }
            .flatMap { order -> order.lines.map { it.sku } }
            .toSet()
        save { remainingTotals(it, arrived, pendingSkus) }
    }

    // 기록하고 바로 화면을 나가도 저장은 끝까지 함
    private fun save(transform: (Map<String, Int>) -> Map<String, Int>) {
        viewModelScope.launch {
            withContext(NonCancellable) { storage.update(transform) }
        }
    }
}
