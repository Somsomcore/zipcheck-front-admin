package com.zipcheck.android.ui.Fraud

object TokenStore {
    @Volatile
    var accessToken: String? = null

    fun bearer(): String? = accessToken?.let { "Bearer $it" }
}