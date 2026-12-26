package com.ninezero.halo.feature.auth.domain.usecase

import com.ninezero.halo.core.database.LocalAccountData
import com.ninezero.halo.core.fcm.FcmRegistrationRepository
import com.ninezero.halo.feature.auth.domain.repository.AuthRepository
import com.ninezero.halo.feature.auth.domain.repository.TokenStore
import timber.log.Timber
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository,
    private val fcmRegistrationRepository: FcmRegistrationRepository,
    private val tokenStore: TokenStore,
    private val localAccountData: LocalAccountData
) {
    suspend operator fun invoke(): Result<Unit> {
        // 실패해도 계속 진행
        runCatching { fcmRegistrationRepository.deleteFid() }

        // 서버 결과와 상관없이 로컬 데이터 정리
        val serverResult = repository.logout()
        serverResult.onFailure { Timber.w(it, "로그아웃 서버 요청 실패") }

        tokenStore.clearToken()
        tokenStore.clearUserId()
        localAccountData.clear()

        return Result.success(Unit)
    }
}
