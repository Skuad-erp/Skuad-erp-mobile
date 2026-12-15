package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.stock.model.toStockItem
import com.webapp.skuad.ui.stock.StockItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockRepository @Inject constructor(
    private val stockApi: StockApi
) {

    suspend fun stocks(): ApiResult<List<StockItem>> {
        return when (val result = apiCall {
            stockApi.stocks()
        }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> {
                ApiResult.Success(result.data.items.map { it.toStockItem() })
            }
        }

    }
}