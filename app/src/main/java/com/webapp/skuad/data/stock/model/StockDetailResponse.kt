package com.webapp.skuad.data.stock.model

import com.webapp.skuad.ui.stock.StockDetail
import com.webapp.skuad.ui.stock.StockMove
import com.webapp.skuad.ui.stock.WarehouseStock
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Serializable
data class StockDetailResponse(
    val sku: String,
    val itemName: String,
    val category: String,
    val unit: String,
    val itemActive: Boolean = true,
    val warehouses: List<WarehouseStockResponse>,
    val recentMovements: List<RecentMovementResponse>,
)

@Serializable
data class WarehouseStockResponse(
    val warehouseCode: String,
    val warehouseName: String,
    val currentQuantity: Int,
    val safetyStock: Int,
)

@Serializable
data class RecentMovementResponse(
    val movedAt: String,
    val type: String,
    val quantity: Int,
)

private val Seoul = ZoneId.of("Asia/Seoul")
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val DayFormat = DateTimeFormatter.ofPattern("M/d")

fun StockDetailResponse.toStockDetail(warehouseCode: String) = StockDetail(
    sku = sku,
    itemName = itemName,
    category = category,
    active = itemActive,
    // 목록에서 고른 행의 창고만 보여줌. 응답에 그 창고가 없으면(본사 계정 등) null
    warehouses = warehouses.firstOrNull { it.warehouseCode == warehouseCode }
        ?.let { WarehouseStock(name = it.warehouseName, current = it.currentQuantity, safety = it.safetyStock, unit = unit) },
    recentMoves = recentMovements.map { it.toStockMove(unit) },
)

private fun RecentMovementResponse.toStockMove(unit: String) = StockMove(
    time = movedAt.toMoveTime(),
    type = when (type) {
        "INBOUND" -> "입고"
        "OUTBOUND" -> "출고"
        "FIELD_USE" -> "현장 사용"
        "ADJUST" -> "재고 조정"
        else -> type // 모르는 값이 와도 앱은 계속 동작
    },
    quantity = when {
        quantity > 0 -> "+$quantity $unit"
        quantity < 0 -> "−${abs(quantity)} $unit"
        else -> "0 $unit"
    },
)

// 오늘이면 시각, 어제면 "어제", 그 밖에는 월/일 (서울 기준)
private fun String.toMoveTime(): String = runCatching {
    val at = OffsetDateTime.parse(this).atZoneSameInstant(Seoul)
    val today = LocalDate.now(Seoul)
    when (at.toLocalDate()) {
        today -> at.format(TimeFormat)
        today.minusDays(1) -> "어제"
        else -> at.format(DayFormat)
    }
}.getOrDefault(take(10))
