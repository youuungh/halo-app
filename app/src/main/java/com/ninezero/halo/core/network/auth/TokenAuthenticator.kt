package com.ninezero.halo.core.network.auth

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

/** 401 시 토큰 재발급 후 재시도 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenRefresher: TokenRefresher
) : Authenticator {

    private companion object {
        // 토큰 없이 부르는 주소, 401이어도 재발급하지 않음
        val PUBLIC_AUTH_PATHS = listOf(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/verify-email-code",
            "/api/v1/auth/resend-verification",
            "/api/v1/auth/social/login",
            "/api/v1/auth/social/complete",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/verify-reset-code",
            "/api/v1/auth/reset-password",
        )
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (PUBLIC_AUTH_PATHS.any { path.endsWith(it) }) return null

        // 같은 요청의 무한 재시도 방지
        if (responseCount(response) >= 2) return null

        val originalAccessToken = response.request.header("Authorization")
            ?.removePrefix("Bearer ")?.trim()

        // OkHttp가 동기라 runBlocking
        val newToken = runBlocking { tokenRefresher.refresh(originalAccessToken) } ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
