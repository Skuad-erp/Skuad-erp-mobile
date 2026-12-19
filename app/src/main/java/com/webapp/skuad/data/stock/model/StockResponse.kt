package com.webapp.skuad.data.stock.model

import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.stock.StockItem
import kotlinx.serialization.Serializable

@Serializable
data class Stock(
    val sku: String,
    val itemName: String,
    val category: String,
    val warehouseCode: String,
    val currentQuantity: Int,
    val safetyStock: Int,
    val status: String, // OUT / SHORTAGE / NORMAL / EXCESS
    val itemActive: Boolean = true,
)

fun Stock.toStockItem() = StockItem(
    sku = sku,
    warehouseCode = warehouseCode,
    itemName = itemName,
    amount = currentQuantity,
    active = itemActive,
    amountState = when (status) {
        "SHORTAGE" -> StockStatus.Low
        "OUT" -> StockStatus.Out
        else -> StockStatus.Normal // 모르는 값이 와도 앱은 계속 동작
    },
)