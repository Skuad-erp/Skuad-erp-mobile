package com.webapp.skuad.data.stock

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.data.stock.model.Stock
import com.webapp.skuad.data.stock.model.StockDetailResponse
import com.webapp.skuad.data.stock.model.StockMovement
import com.webapp.skuad.data.stock.model.StockSummaryResponse
import com.webapp.skuad.data.stock.model.StockUsageRequest
import com.webapp.skuad.data.stock.model.StockUsageResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface StockApi {
    // size는 10/20/50만 허용. null인 쿼리는 보내지 않음
    @GET("api/stocks")
    suspend fun stocks(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("keyword") keyword: String? = null,
        @Query("status") status: String? = null, // OUT,SHORTAGE,NORMAL,EXCESS (쉼표)
    ): ApiResponse<PageData<Stock>>

    // size는 20/50/100만 허용(목록과 다름). types는 INBOUND,OUTBOUND,ADJUST,FIELD_USE (쉼표), 날짜는 yyyy-MM-dd
    @GET("api/stock-movements")
    suspend fun movements(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("keyword") keyword: String? = null,
        @Query("types") types: String? = null,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
    ): ApiResponse<PageData<StockMovement>>

    @GET("api/stocks/summary")
    suspend fun summary(): ApiResponse<StockSummaryResponse>

    // 현장 사용 출고. 같은 requestId로 다시 보내면 재고를 다시 줄이지 않음
    @POST("api/stock-usages")
    suspend fun registerUsage(@Body request: StockUsageRequest): ApiResponse<StockUsageResponse>

    @GET("api/stocks/items/{sku}")
    suspend fun stockDetail(@Path("sku") sku: String): ApiResponse<StockDetailResponse>
}
