package com.webapp.skuad.ui.stock

// 부품 상세 바텀시트 (Figma 8:840). 목록에 없는 창고별 재고 · 최근 이동은 상세 API로 따로 받음
data class StockDetail(
    val sku: String,
    val itemName: String,
    val category: String, // 제동
    val warehouses: WarehouseStock?, // null = 창고별 재고가 없음 (0과 구분)
    val recentMoves: List<StockMove>,
    val active: Boolean = true,
)

data class WarehouseStock(
    val name: String, // 강남지점 창고
    val current: Int, // 현재고
    val safety: Int, // 안전재고
    val unit: String? = null, // 서버가 안 주면 숫자만 보여줌
)

// 홈 StockActivity와 달리 부품명 · 코드가 없음 (시트 헤더에 이미 있음)
// 단위가 없으면 숫자만 "12", 있으면 "12 EA"
internal fun amountText(amount: Int, unit: String?) =
    if (unit.isNullOrBlank()) "$amount" else "$amount $unit"

data class StockMove(
    val time: String, // 10:24, 어제, 5/20
    val type: String, // 입고
    val quantity: String, // +8 EA
)

internal val SampleStockDetail = StockDetail(
    sku = "BRK-PAD-F-01",
    itemName = "브레이크 패드 (앞)",
    category = "제동",
    warehouses =  WarehouseStock(name = "강남지점 창고", current = 12, safety = 15),
    recentMoves = listOf(
        StockMove(time = "10:24", type = "입고", quantity = "+8 EA"),
        StockMove(time = "어제", type = "재고 조정", quantity = "−1 EA"),
        StockMove(time = "5/20", type = "입고", quantity = "+20 EA"),
        StockMove(time = "5/18", type = "재고 조정", quantity = "−1 EA"),
        StockMove(time = "5/16", type = "입고", quantity = "+10 EA"),
    ),
)
