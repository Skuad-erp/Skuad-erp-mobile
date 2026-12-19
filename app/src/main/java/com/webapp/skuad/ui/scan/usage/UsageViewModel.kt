package com.webapp.skuad.ui.scan.usage

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.webapp.skuad.R
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.drafts.DraftStore
import com.webapp.skuad.data.drafts.model.UsageDraft
import com.webapp.skuad.data.stock.StockRepository
import com.webapp.skuad.data.stock.model.toAutoOrder
import com.webapp.skuad.ui.navigation.UsageConfirm
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class UsageUiState(
    val sku: String,
    val name: String,
    val stock: Int,
    val unit: String? = null,
    val alreadyProcessed: Boolean = false, // true면 안내를 닫을 때 홈으로
    val stockKnown: Boolean = false, // 재고를 못 불러오면(오프라인) 수량 상한을 걸지 않음
    val draft: UsageDraft? = null, // 임시 저장에서 열었을 때 그 기록
    val registering: Boolean = false,
    val result: UsageResult? = null,
    val error: String? = null,
    val draftSaved: Boolean = false, // 연결이 안 돼 임시 저장함
)

@HiltViewModel
class UsageViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val stockRepository: StockRepository,
    private val draftStore: DraftStore,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<UsageConfirm>()
    private val sku = route.sku

    // 등록을 누를 때 만들어 응답을 못 받아 다시 보낼 때도 같은 값을 씀. 성공하거나 서버가 거절하면 비움
    private var requestId: String? = null

    // shortcut: 불러오는 동안은 코드 · 0개로 보임, 로딩 표시가 필요하면 상태에 추가
    private val _state = MutableStateFlow(UsageUiState(sku = sku, name = sku, stock = 0))
    val state: StateFlow<UsageUiState> = _state.asStateFlow()

    init {
        loadStock()
        route.draftId?.let { id ->
            viewModelScope.launch {
                draftStore.get(id)?.let { draft ->
                    requestId = draft.requestId
                    _state.update { it.copy(draft = draft, name = if (it.stockKnown) it.name else draft.name) }
                }
            }
        }
    }

    private fun loadStock() {
        viewModelScope.launch {
            (stockRepository.skuStock(sku) as? ApiResult.Success)?.let { r ->
                _state.update {
                    it.copy(name = r.data.name, stock = r.data.quantity, unit = r.data.unit, stockKnown = true)
                }
            }
        }
    }

    fun register(reason: UsageReason, quantity: Int, memo: String) {
        if (_state.value.registering) return
        _state.update { it.copy(registering = true) }
        val id = requestId ?: UUID.randomUUID().toString().also { requestId = it }
        viewModelScope.launch {
            when (val result = stockRepository.registerUsage(id, sku, quantity, reason, memo)) {
                is ApiResult.Success -> {
                    requestId = null
                    route.draftId?.let { draftStore.delete(it) }
                    _state.update {
                        it.copy(
                            registering = false,
                            result = UsageResult(
                                sku = it.sku,
                                name = it.name,
                                quantity = quantity,
                                reason = reason,
                                usageNo = result.data.usageNo,
                                remaining = result.data.currentQuantity,
                                autoOrder = result.data.toAutoOrder(),
                            ),
                        )
                    }
                }

                is ApiResult.Failure -> {
                    // 서버 응답이 없으면 같은 requestId로 임시 저장해 두고 연결된 뒤 다시 보냄
                    if (result.code == null) {
                        saveDraft(id, quantity, reason, memo)
                        return@launch
                    }
                    // 422: 같은 requestId가 다른 내용으로 이미 처리됨. 임시 저장을 남기면 다시 눌러 두 번 빠짐
                    if (result.code == 422) {
                        requestId = null
                        route.draftId?.let { draftStore.delete(it) }
                        _state.update {
                            it.copy(
                                registering = false,
                                alreadyProcessed = true,
                                error = context.getString(R.string.usage_register_already_processed),
                            )
                        }
                        return@launch
                    }
                    if (result.code != 503) requestId = null // 503은 같은 requestId로 다시 시도
                    if (result.code == 409) loadStock() // 재고 부족: 현재고를 다시 보여줌
                    val message = when {
                        result.code == 503 -> context.getString(R.string.usage_register_unavailable)
                        result.message.isNotBlank() -> result.message
                        else -> context.getString(R.string.usage_register_failed)
                    }
                    _state.update { it.copy(registering = false, error = message) }
                }
            }
        }
    }

    private suspend fun saveDraft(id: String, quantity: Int, reason: UsageReason, memo: String) {
        val current = _state.value
        draftStore.save(
            UsageDraft(
                id = route.draftId ?: id, // 같은 기록은 덮어씀
                createdAt = System.currentTimeMillis(),
                requestId = id,
                sku = sku,
                name = current.name,
                quantity = quantity,
                reason = reason,
                memo = memo.trim().ifEmpty { null },
            ),
        )
        _state.update { it.copy(registering = false, draftSaved = true) }
    }

    fun dismissError() = _state.update { it.copy(error = null) }
}
