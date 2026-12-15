package com.webapp.skuad.data.auth

import com.webapp.skuad.data.auth.model.AuthResponse
import com.webapp.skuad.data.auth.model.LoginRequest
import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.PageData
import com.webapp.skuad.data.auth.model.PasswordRequest
import com.webapp.skuad.data.auth.model.Tenancy
import com.webapp.skuad.data.auth.model.TokenRefreshRequest
import com.webapp.skuad.data.auth.model.UserProfileResponse
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface AuthApi {

    @POST("api/auth/app/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>

    @POST("api/auth/app/refresh")
    suspend fun refresh(@Body request: TokenRefreshRequest): ApiResponse<AuthResponse>

    @POST("api/auth/app/logout")
    suspend fun logout() : ApiResponse<JsonElement>

    @GET("api/users/me")
    suspend fun userMe(): ApiResponse<UserProfileResponse>

    @GET("api/tenancies")
    suspend fun tenancies(@Query("includeInactive") includeInactive: Boolean = true): ApiResponse<PageData<Tenancy>>

    @PATCH("api/auth/app/password")
    suspend fun updatePassword(@Body request : PasswordRequest) : ApiResponse<AuthResponse>
}