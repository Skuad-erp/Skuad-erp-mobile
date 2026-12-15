package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.data.stock.model.Stock
import retrofit2.http.GET

interface StockApi {
    @GET("api/stocks")
    suspend fun stocks(): ApiResponse<PageData<Stock>>
}