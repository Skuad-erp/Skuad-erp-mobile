package com.webapp.skuad.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.stock.StockRepository
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.row.StockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StockData(
    val stockItem: List<StockItem>
)

data class StockItem(
    val sku: String,
    val itemName: String,
    val amount: Int,
    val amountState: StockStatus, // 정상이면 Normal → 표시 안 함
)

@HiltViewModel
class StockViewModel @Inject constructor(
    private val stockRepository: StockRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StockData>>(UiState.Loading)
    val uiState: StateFlow<UiState<StockData>> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    init {
        load()
    }

    // 처음 진입 · 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = stockRepository.stocks()){
                is ApiResult.Failure -> {
                    UiState.Error(
                        when (result.code) {
                            401 -> AppError.Unauthorized
                            null -> AppError.Network
                            else -> AppError.Unknown(result.message)
                        }
                    )
                }
                is ApiResult.Success -> {
                    UiState.Success(StockData(
                        stockItem = result.data
                    ))
                }
            }
        }
    }

    fun onQueryChange(query: String) = _query.update { query }
}
