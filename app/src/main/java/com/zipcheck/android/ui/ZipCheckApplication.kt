package com.zipcheck.android.ui

import android.app.Application
import android.util.Log
import com.kakao.sdk.common.KakaoSdk
import com.kakao.vectormap.KakaoMapSdk
import com.zipcheck.android.R
import com.zipcheck.android.ui.Fraud.TokenStore
import com.zipcheck.android.ui.network.RetrofitClient
import com.zipcheck.android.data.api.TestTokenRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ZipCheckApplication : Application() {
//    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onCreate() {
        super.onCreate()
//        appScope.launch {
//            runCatching {
//                val res = RetrofitClient.authService.getTestToken(
//                    TestTokenRequest(userId = 6L, email = "admin@gmail.com")
//                )
//                if (res.isSuccess) {
//                    TokenStore.accessToken = res.result.accessToken
//                    Log.d("ZipcheckApp", "AccessToken set.")
//                } else {
//                    Log.e("ZipcheckApp", "Token fail: ${res.message}")
//                }
//            }.onFailure { e ->
//                Log.e("ZipcheckApp", "Token exception", e)
//            }
//        }
        val nativeKey = getString(R.string.NATIVE_APP_KEY)
        KakaoSdk.init(this, nativeKey)
        KakaoMapSdk.init(this, nativeKey)
    }
}