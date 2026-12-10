package com.webapp.skuad.ui.order

import androidx.lifecycle.ViewModel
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
class OrderRegisterViewModel @Inject constructor() : ViewModel() {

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