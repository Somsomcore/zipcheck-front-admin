package com.zipcheck.android.ui.network

import retrofit2.http.Body
import retrofit2.http.POST

data class TestTokenRequest(
    val userId: Long,
    val email: String
)

data class TestTokenResponse(
    val isSuccess: Boolean,
    val code: String,
    val message: String,
    val result: TokenResult
)

data class TokenResult(
    val accessToken: String,
    val refreshToken: String
)

interface AuthService {
    @POST("/api/auth/test-token")
    suspend fun getTestToken(@Body body: TestTokenRequest): TestTokenResponse
}