package com.webapp.skuad.ui.order

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.R
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.sales.SaleRepository
import com.webapp.skuad.data.sales.model.Lines
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class OrderNewItem(
    val sku: String,
    val name: String,
    val unitPrice: Int,
    val quantity: Int = 1,
)

private const val MemoMaxLength = 500

@HiltViewModel
class OrderRegisterViewModel @Inject constructor(
    private val saleRepository: SaleRepository,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting = _isSubmitting.asStateFlow()

    // 제출 실패 안내 문구. 화면이 보여준 뒤 clearSubmitError로 지움
    private val _submitError = MutableStateFlow<String?>(null)
    val submitError = _submitError.asStateFlow()

    // 제출 성공 한 번만 알림 (화면을 닫는 용도)
    private val _submitted = Channel<Unit>(Channel.BUFFERED)
    val submitted = _submitted.receiveAsFlow()

    fun clearSubmitError() = _submitError.update { null }

    fun submit() {
        if (_isSubmitting.value) return
        _isSubmitting.value = true
        viewModelScope.launch {
            val result = saleRepository.submit(
                desiredArrivalDate = _desiredDate.value,
                urgent = _urgent.value,
                memo = _memo.value,
                lines = _items.value.map { Lines(it.sku, it.quantity) },
            )
            _isSubmitting.value = false
            when (result) {
                is ApiResult.Success -> _submitted.send(Unit)
                is ApiResult.Failure -> _submitError.value =
                    if (result.code == null) context.getString(R.string.order_new_submit_network_error) else result.message
            }
        }
    }


    private val _items = MutableStateFlow<List<OrderNewItem>>(emptyList())
    val items = _items.asStateFlow()

    private val _desiredDate = MutableStateFlow(LocalDate.now().plusDays(3))
    val desiredDate = _desiredDate.asStateFlow()

    fun onDesiredDateChange(date: LocalDate) = _desiredDate.update { date }

    private val _urgent = MutableStateFlow(false)
    val urgent = _urgent.asStateFlow()

    private val _memo = MutableStateFlow("")
    val memo = _memo.asStateFlow()

    fun onUrgentChange(urgent: Boolean) = _urgent.update { urgent }

    // 붙여넣기로 넘쳐도 500자까지만 받음
    fun onMemoChange(memo: String) = _memo.update { memo.take(MemoMaxLength) }

    fun addItem(part: OrderPartOption) = _items.update { list ->
        if (list.any { it.sku == part.sku })
            list
        else
            list + OrderNewItem(part.sku, part.name, part.unitPrice)
    }

    fun changeQuantity(sku: String, quantity: Int) = _items.update { list ->
        list.map { if (it.sku == sku) it.copy(quantity = quantity) else it }
    }

    fun removeItem(sku: String) = _items.update { list -> list.filterNot { it.sku == sku } }
}