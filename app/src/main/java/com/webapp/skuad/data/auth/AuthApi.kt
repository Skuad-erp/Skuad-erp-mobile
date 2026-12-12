package com.webapp.skuad.data.auth

import com.webapp.skuad.data.auth.model.AuthResponse
import com.webapp.skuad.data.auth.model.LoginRequest
import com.webapp.skuad.data.remote.model.ApiResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("api/auth/app/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>
}