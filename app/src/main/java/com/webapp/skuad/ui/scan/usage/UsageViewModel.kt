package com.webapp.skuad.ui.scan.usage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.webapp.skuad.ui.navigation.UsageConfirm
import com.webapp.skuad.ui.stock.SampleStockData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UsageUiState(
    val sku: String,
    val name: String,
    val stock: Int,
    val registering: Boolean = false,
    val result: UsageResult? = null,
)

// shortcut: 재고·안전재고·번호가 모두 샘플 값, 사용 등록 API 연결 시 서버 응답으로 교체
private const val SampleSafetyStock = 15

@HiltViewModel
class UsageViewModel @Inject constructor(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val sku = savedStateHandle.toRoute<UsageConfirm>().sku
    
    // 스캔 화면의 재고 확인과 같은 샘플을 씀
    private val stockItem = SampleStockData.stockItem.firstOrNull { it.sku == sku }

    private val _state = MutableStateFlow(
        UsageUiState(
            sku = sku,
            name = stockItem?.itemName ?: sku,
            stock = stockItem?.amount ?: 0,
        ),
    )
    val state: StateFlow<UsageUiState> = _state.asStateFlow()

    fun register(reason: UsageReason, quantity: Int, memo: String) {
        if (_state.value.registering) return
        _state.update { it.copy(registering = true) }
        viewModelScope.launch {
            delay(500) // TODO: 사용 등록 API 호출, memo도 함께 보냄
            _state.update {
                val remaining = it.stock - quantity
                it.copy(
                    registering = false,
                    result = UsageResult(
                        sku = it.sku,
                        name = it.name,
                        quantity = quantity,
                        reason = reason,
                        usageNo = "USE-2026-0012",
                        remaining = remaining,
                        autoOrder = if (remaining < SampleSafetyStock) {
                            AutoOrder.Created("SO-2026-0021", SampleSafetyStock)
                        } else {
                            AutoOrder.None
                        },
                    ),
                )
            }
        }
    }
}
