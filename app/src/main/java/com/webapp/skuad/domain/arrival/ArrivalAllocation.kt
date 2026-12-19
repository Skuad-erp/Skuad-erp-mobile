package com.webapp.skuad.domain.arrival

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.LocalDate

// 캐시에 저장하려고 날짜를 yyyy-MM-dd 문자열로 바꿈
object LocalDateAsString : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

@Serializable
data class ArrivalLine(val lineNo: Int, val sku: String, val name: String, val quantity: Int) // lineNo = 서버 줄 번호, quantity = 출고 수량

@Serializable
data class ArrivalOrder(
    val orderNo: String,
    @Serializable(with = LocalDateAsString::class) val shippedDate: LocalDate,
    val lines: List<ArrivalLine>,
)

// 부품별로 센 합계를 발주에 나눔: 발주번호 → (SKU → 수량). 센 적 없는 부품은 결과에 없음
// 그 발주에만 있는 부품이 확인된 발주를 먼저 채우고, 그다음은 출고일이 빠른 순
fun allocate(orders: List<ArrivalOrder>, totals: Map<String, Int>): Map<String, Map<String, Int>> {
    val orderCount = orders.flatMap { it.lines }.groupingBy { it.sku }.eachCount()
    val sorted = orders.sortedWith(
        compareBy<ArrivalOrder> { order ->
            order.lines.none { orderCount[it.sku] == 1 && (totals[it.sku] ?: 0) > 0 }
        }.thenBy { it.shippedDate }.thenBy { it.orderNo },
    )
    val left = totals.toMutableMap()
    return sorted.associate { order ->
        order.orderNo to order.lines.mapNotNull { line ->
            val rest = left[line.sku] ?: return@mapNotNull null
            val take = minOf(rest, line.quantity)
            left[line.sku] = rest - take
            line.sku to take
        }.toMap()
    }
}

// 확정 대상: 모든 품목을 셌고, 하나라도 도착했거나 직접 전부 0개로 기록한 발주
// 다른 발주가 수량을 다 가져가서 0이 된 발주는 제외 (totals가 0이 아님)
fun ArrivalOrder.isConfirmable(arrived: Map<String, Int>, totals: Map<String, Int>): Boolean =
    lines.all { it.sku in arrived } && (arrived.values.sum() > 0 || lines.all { totals[it.sku] == 0 })

// 확정한 발주 몫(화면에 보여준 배분 그대로)을 빼고 남길 합계
// 남은 발주가 쓰는 부품은 0이어도 남김: 지우면 "0개 확인"이 "미확인"이 됨
fun remainingTotals(
    totals: Map<String, Int>,
    used: Map<String, Int>,
    pendingSkus: Set<String>,
): Map<String, Int> =
    totals
        .mapValues { (sku, total) -> total - (used[sku] ?: 0) }
        .filter { (sku, rest) -> sku !in used || rest > 0 || sku in pendingSkus }
