package com.webapp.skuad.data.sales

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.data.sales.model.OrderArrivedRequest
import com.webapp.skuad.data.sales.model.OrderDetailResponse
import com.webapp.skuad.data.sales.model.OrderListResponse
import com.webapp.skuad.data.sales.model.OrdersSummaryResponse
import com.webapp.skuad.data.sales.model.SubmitOrderRequest
import com.webapp.skuad.data.sales.model.SubmitOrderResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SalesApi {

    @POST("api/sales-orders")
    suspend fun submitOrders(@Body request: SubmitOrderRequest): ApiResponse<SubmitOrderResponse>

    @GET("api/sales-orders")
    suspend fun ordersList(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("statuses") statuses: String? = null,
        @Query("startDate") startDate: String? = null, // yyyy-MM-dd, 둘 다 없으면 서버 기본(최근 90일). 최대 365일
        @Query("endDate") endDate: String? = null,
    ): ApiResponse<PageData<OrderListResponse>>

    @GET("api/sales-orders/summary")
    suspend fun ordersSummary(): ApiResponse<OrdersSummaryResponse>

    @GET("api/sales-orders/{soNumber}")
    suspend fun orderDetail(@Path("soNumber") soNumber: String): ApiResponse<OrderDetailResponse>

    @POST("api/sales-orders/{soNumber}/cancel")
    suspend fun cancel(@Path("soNumber") soNumber: String): ApiResponse<SubmitOrderResponse>

    @POST("api/sales-orders/{soNumber}/arrive")
    suspend fun arrive(
        @Path("soNumber") soNumber: String,
        @Body request: OrderArrivedRequest
    ): ApiResponse<SubmitOrderResponse>
}