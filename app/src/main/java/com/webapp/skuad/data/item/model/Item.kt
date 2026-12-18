package com.webapp.skuad.data.item.model

import com.webapp.skuad.ui.order.OrderPartOption
import kotlinx.serialization.Serializable

@Serializable
data class Item(
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,                // EA / SET / L / BOX
    val unitPrice: Int,
    val defaultSafetyStock: Int,
    val active: Boolean,
)

// 화면 모델로 변환 (발주 등록 부품 선택 시트가 쓰는 OrderPartOption)
fun Item.toPartOption() = OrderPartOption(sku = sku, name = name, unitPrice = unitPrice)