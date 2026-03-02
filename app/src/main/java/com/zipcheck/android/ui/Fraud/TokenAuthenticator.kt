package com.zipcheck.android.ui.Fraud

import com.zipcheck.android.data.api.AuthService
import com.zipcheck.android.data.api.TestTokenRequest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/** 401 이면 동기 재발급 후 재시도 */
class TokenAuthenticator(
    private val authService: AuthService
) : Authenticator {

    companion object {
        // 항상 이 테스트 계정으로
        const val USER_ID = 2
        const val EMAIL = "hs@naver.com"
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        // 무한루프 방지: 같은 요청 2번 이상 재시도하지 않기
        if (responseCount(response) >= 2) return null

        // 이미 Authorization이 있었는데 같은 토큰으로 또 시도 중이면 중단
        val priorAuth = response.request.header("Authorization")
        if (!priorAuth.isNullOrBlank() && priorAuth == TokenStore.bearer()) {
            return null
        }

        return try {
//            // suspend 호출을 동기 블록으로 감싸기 (OkHttp 백그라운드 스레드에서 실행됨)
//            val token = runBlocking {
//                withTimeout(5_000) {  // 타임아웃 5초
//                    val res = authService.getTestToken(
//                        TestTokenRequest(USER_ID)
//                    )
//                    if (!res.isSuccess) null else res.result.accessToken
//                }
//            } ?: return null
//
//            // 새 토큰 저장
//            TokenStore.accessToken = token
//
//            // 새 토큰으로 동일 요청 재시도
//            response.request.newBuilder()
//                .header("Authorization", "Bearer $token")
//                .build()
            val call = authService.getTestToken(TestTokenRequest(USER_ID))
            val authResponse = call.execute()

            if (authResponse.isSuccessful) {
                // response.body()가 TestTokenResponse입니다.
                // 클래스 구조에 따라 .result 혹은 .accessToken을 직접 참조하세요.
                val loginResult = authResponse.body()?.result
                val newHeaderToken = loginResult?.accessToken

                if (newHeaderToken != null) {
                    TokenStore.accessToken = newHeaderToken

                    return response.request.newBuilder()
                        .header("Authorization", "Bearer $newHeaderToken")
                        .build()
                }
            }
            null

        } catch (_: Exception) {
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var r: Response? = response.priorResponse
        while (r != null) {
            count++
            r = r.priorResponse
        }
        return count
    }
}
