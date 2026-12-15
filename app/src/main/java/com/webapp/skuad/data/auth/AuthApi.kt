package com.webapp.skuad.data.auth

import com.webapp.skuad.data.auth.model.AuthResponse
import com.webapp.skuad.data.auth.model.LoginRequest
import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.data.auth.model.TokenRefreshRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("api/auth/app/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>

    @POST("api/auth/app/refresh")
    suspend fun refresh(@Body request: TokenRefreshRequest): ApiResponse<AuthResponse>

}