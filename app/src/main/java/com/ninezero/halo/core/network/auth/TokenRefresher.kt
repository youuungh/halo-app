package com.ninezero.halo.core.network.auth

import com.ninezero.halo.core.database.LocalAccountData
import com.ninezero.halo.core.di.RefreshAuth
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/** 토큰 재발급을 한 번에 하나씩 처리 */
@Singleton
class TokenRefresher @Inject constructor(
    private val tokenProvider: TokenProvider,
    private val sessionEventBus: SessionEventBus,
    private val localAccountData: LocalAccountData,
    @param:RefreshAuth private val refreshApi: TokenRefreshApi
) {
    private val mutex = Mutex()

    suspend fun refresh(tokenBeforeRefresh: String?): String? = mutex.withLock {  // 실패하면 null, 서버가 거부할 때만 로그아웃
        // 이미 갱신됐으면 그 토큰 사용
        val current = tokenProvider.getAccessToken()
        if (current != null && current != tokenBeforeRefresh) {
            return@withLock current
        }

        val refreshToken = tokenProvider.getRefreshToken()
        if (refreshToken.isNullOrBlank()) {
            handleSessionExpired()
            return@withLock null
        }

        val response = try {
            refreshApi.refresh(RefreshTokenRequest(refreshToken))
        } catch (e: Exception) {
            Timber.w(e, "Token refresh 호출 실패(일시적) - 세션 유지")
            return@withLock null
        }

        val body = response.body()
        when {
            response.isSuccessful && body?.success == true && body.data != null -> {
                tokenProvider.updateTokens(
                    accessToken = body.data.accessToken,
                    refreshToken = body.data.refreshToken,
                    expiresInSeconds = body.data.expiresIn
                )
                body.data.accessToken
            }
            response.code() == 400 || response.code() == 401 -> {
                handleSessionExpired()
                null
            }
            else -> {
                Timber.w("Token refresh 일시 실패(code=${response.code()}) - 세션 유지")
                null
            }
        }
    }

    private suspend fun handleSessionExpired() {
        val hadSession = tokenProvider.getAccessToken() != null ||
                tokenProvider.getRefreshToken() != null

        tokenProvider.clearToken()
        tokenProvider.clearUserId()

        // 현재 계정의 로컬 데이터 정리
        localAccountData.clear()

        // 이미 로그아웃했으면 만료 알림 생략
        if (hadSession) {
            sessionEventBus.notifySessionExpired()
        }
    }
}
