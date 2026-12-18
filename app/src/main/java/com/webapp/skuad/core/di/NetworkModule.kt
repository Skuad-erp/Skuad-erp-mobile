package com.webapp.skuad.core.di

import com.webapp.skuad.BuildConfig
import com.webapp.skuad.data.auth.AuthApi
import com.webapp.skuad.data.sales.SalesApi
import com.webapp.skuad.data.auth.TokenAuthenticator
import com.webapp.skuad.data.auth.TokenStorage
import com.webapp.skuad.data.item.ItemApi
import com.webapp.skuad.data.stock.StockApi
import com.webapp.skuad.data.warehouse.WarehouseApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
annotation class NoAuth

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideOkHttpClient(    //평상시 API 호출 시 사용
        tokenStorage: TokenStorage,
        tokenAuthenticator: TokenAuthenticator,
    ): OkHttpClient = OkHttpClient.Builder()
        .authenticator(tokenAuthenticator)  //401이 오면 이 객체를 부름
        .addInterceptor { chain ->  // chain : 요청을 가로채서 헤더에 토큰을 붙이려고 함
            val (token, owner) = runBlocking { tokenStorage.tokenWithOwner() }  //runBlocking : 결과 받을 때 까지 대기
            val request = chain.request().newBuilder()
                .tag(String::class.java, owner) // 보낸 사람 표시. 재시도할 때 비교
                .apply { if (token != null) header("Authorization", "Bearer $token") }
                .build()
            chain.proceed(request)
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // 본문에는 비밀번호와 토큰이 있어 헤더까지만 남김
                redactHeader("Authorization")
                level =
                    if (BuildConfig.DEBUG)
                        HttpLoggingInterceptor.Level.HEADERS
                    else
                        HttpLoggingInterceptor.Level.NONE
            })
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    @NoAuth //hilt  구분용
    fun provideNoAuthApi(json: Json): AuthApi = Retrofit.Builder()  // 토큰 재발급 전용
        .baseUrl(BuildConfig.BASE_URL)
        .client(OkHttpClient())
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideSalesApi(retrofit: Retrofit): SalesApi = retrofit.create(SalesApi::class.java)

    @Provides
    @Singleton
    fun provideStockApi(retrofit: Retrofit): StockApi = retrofit.create(StockApi::class.java)

    @Provides
    @Singleton
    fun provideItemApi(retrofit: Retrofit): ItemApi = retrofit.create(ItemApi::class.java)

    @Provides
    @Singleton
    fun provideWarehouseApi(retrofit: Retrofit): WarehouseApi = retrofit.create(WarehouseApi::class.java)
}
