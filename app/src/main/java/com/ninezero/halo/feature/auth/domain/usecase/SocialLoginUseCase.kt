package com.ninezero.halo.feature.auth.domain.usecase

import com.ninezero.halo.feature.auth.domain.model.SocialLoginResult
import com.ninezero.halo.feature.auth.domain.repository.AuthRepository
import com.ninezero.halo.feature.auth.domain.repository.TokenStore
import javax.inject.Inject

class SocialLoginUseCase @Inject constructor(
    private val repository: AuthRepository,
    private val tokenStore: TokenStore
) {
    suspend operator fun invoke(
        provider: String,
        token: String,
        fid: String? = null
    ): Result<SocialLoginResult> {
        return repository.socialLogin(provider, token, fid).onSuccess { result ->
            if (result is SocialLoginResult.Success) {
                tokenStore.saveLoginResult(result.token, result.user.id)
            }
        }
    }
}
