package com.webapp.skuad.data.stock.model

import kotlinx.serialization.Serializable

// ST-02 GET /api/stocks/summary. 개수는 부품×창고 행 수
@Serializable
data class StockSummaryResponse(
    val shortageCount: Int,
    val outOfStockCount: Int,
)
