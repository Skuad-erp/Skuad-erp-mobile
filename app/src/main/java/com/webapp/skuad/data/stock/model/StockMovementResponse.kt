package com.webapp.skuad.data.stock.model

import com.webapp.skuad.ui.stock.StockMoveLog
import com.webapp.skuad.ui.stock.StockMoveType
import kotlinx.serialization.Serializable
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

// MV-01 GET /api/stock-movements 의 한 건
@Serializable
data class StockMovement(
    val movementId: Long,
    val occurredAt: String, // 2026-12-16T09:05:21+09:00
    val sku: String,
    val itemName: String,
    val warehouseName: String,
    val type: String, // INBOUND / OUTBOUND / ADJUST / FIELD_USE
    val quantity: Int, // 부호 있는 변동량
    val reason: String,
    val sourceNo: String? = null, // 초기 재고는 null
    val actorName: String,
    val unit: String? = null, // 명세에는 없지만 서버가 주면 수량 뒤에 붙임 (EA, SET …)
)

private val Seoul = ZoneId.of("Asia/Seoul")
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

fun StockMovement.toStockMoveLog(): StockMoveLog {
    val at = OffsetDateTime.parse(occurredAt).atZoneSameInstant(Seoul)
    return StockMoveLog(
        id = movementId.toString(),
        date = at.toLocalDate(),
        time = at.format(TimeFormat),
        type = when (type) {
            "INBOUND" -> StockMoveType.In
            "ADJUST" -> StockMoveType.Adjust
            else -> StockMoveType.FieldUse // FIELD_USE, 이전 기록의 OUTBOUND
        },
        reason = reason.toReasonLabel(),
        itemName = itemName,
        sku = sku,
        quantity = when {
            quantity > 0 -> "+$quantity"
            quantity < 0 -> "−${abs(quantity)}"
            else -> "0"
        } + unit?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty(), // 단위가 없으면 숫자만
        worker = actorName,
        warehouse = warehouseName,
        source = sourceNo,
    )
}

private fun String.toReasonLabel() = when (this) {
    "PO_RECEIPT" -> "입고 확인"
    "SO_SHIPMENT" -> "출고"
    "SO_ARRIVAL" -> "도착 확정"
    "MISSING_INBOUND" -> "입고 누락"
    "DAMAGED" -> "파손"
    "STOCKTAKE" -> "실사"
    "RETURNED" -> "반품"
    "REPAIR" -> "수리"
    "EXCHANGE" -> "교체"
    "INSPECTION" -> "점검"
    "OTHER" -> "기타"
    "INITIAL_STOCK" -> "초기 재고"
    else -> this // 모르는 값이 와도 앱은 계속 동작
}
