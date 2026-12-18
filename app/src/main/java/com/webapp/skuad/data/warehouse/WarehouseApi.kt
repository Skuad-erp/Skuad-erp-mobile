package com.webapp.skuad.data.warehouse

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.data.warehouse.model.Warehouse
import retrofit2.http.GET
import retrofit2.http.Path


interface WarehouseApi {
    @GET("api/warehouses/{code}")
    suspend fun warehouse(@Path("code") code: String): ApiResponse<Warehouse>
}