package com.webapp.skuad.data.stock.model

import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.stock.StockItem
import kotlinx.serialization.Serializable

@Serializable
data class Stock(
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    val warehouseCode: String,
    val quantity: Int,
    val safetyStock: Int,
    val stockStatus: String,
)

fun Stock.toStockItem() = StockItem(
    sku = sku,
    itemName = name,
    amount = quantity,
    amountState = when (stockStatus) {
        "LOW" -> StockStatus.Low
        "OUT" -> StockStatus.Out
        else -> StockStatus.Normal // 모르는 값이 와도 앱은 계속 동작
    },
)