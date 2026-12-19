package com.webapp.skuad.core.di

import android.util.Log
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
import kotlinx.serialization.json.JsonElement
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
annotation class NoAuth

private val prettyJson = Json { prettyPrint = true }

// JSON 본문만 들여쓰기. 긴 로그가 잘리지 않게 줄 단위로 남김
private val prettyLogger = HttpLoggingInterceptor.Logger { message ->
    val text =
        if (message.startsWith("{") || message.startsWith("["))
            runCatching {
                prettyJson.encodeToString(JsonElement.serializer(), Json.parseToJsonElement(message))
            }.getOrDefault(message)
        else message
    text.lines().forEach { Log.d("OkHttp", it) }
}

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
            HttpLoggingInterceptor(prettyLogger).apply {
                // 디버그에서는 본문까지 남김(비밀번호·토큰 포함), 릴리스는 안 남김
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
