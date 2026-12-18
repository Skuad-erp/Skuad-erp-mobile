package com.webapp.skuad.data.item

import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.data.item.model.Item
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ItemApi {

    @GET("api/items")
    suspend fun items(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("keyword") keyword: String? = null, // 100자 이내
    ): ApiResponse<PageData<Item>>

    @GET("api/items/{sku}")
    suspend fun item(@Path("sku") sku: String): ApiResponse<Item>
}