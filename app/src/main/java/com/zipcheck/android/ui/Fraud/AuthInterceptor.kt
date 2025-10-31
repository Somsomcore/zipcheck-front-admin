package com.zipcheck.android.ui.Fraud

import okhttp3.Response
import okhttp3.Interceptor

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val bearer = TokenStore.bearer()

        val req = if (!bearer.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", bearer)
                .build()
        } else original

        return chain.proceed(req)
    }
}