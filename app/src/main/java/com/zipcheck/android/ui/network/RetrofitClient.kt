package com.zipcheck.android.ui.network

import com.zipcheck.android.ui.Fraud.AuthInterceptor
import com.zipcheck.android.ui.Fraud.ReportApi
import com.zipcheck.android.ui.Fraud.TokenAuthenticator
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    const val BASE_URL =
        "http://default-zipcheck-service-e1cc1-111600641-5f88f4b7229b.kr.lb.naverncp.com/"

    private val logger = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // 먼저 AuthService 전용 Retrofit (인증자에서 동기 호출용)
    private val authRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(
                OkHttpClient.Builder()
                    .addInterceptor(logger)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authService: AuthService by lazy {
        authRetrofit.create(AuthService::class.java)
    }

    // 실제 API 클라이언트: 헤더 자동 부착 + 401 자동 재발급
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(logger)
            .addInterceptor(AuthInterceptor())
            .authenticator(TokenAuthenticator(authService))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val reportApi: ReportApi by lazy {
        retrofit.create(ReportApi::class.java)
    }
}
