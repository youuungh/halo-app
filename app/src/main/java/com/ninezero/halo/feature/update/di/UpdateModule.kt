package com.ninezero.halo.feature.update.di

import com.ninezero.halo.core.di.GitHubRelease
import com.ninezero.halo.feature.update.data.remote.api.GitHubReleaseApi
import com.ninezero.halo.feature.update.data.repository.AppUpdateRepositoryImpl
import com.ninezero.halo.feature.update.domain.repository.AppUpdateRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val GITHUB_API_URL = "https://api.github.com/"
private const val GITHUB_TIMEOUT_SECONDS = 30L

@Module
@InstallIn(SingletonComponent::class)
abstract class UpdateModule {
    @Binds
    @Singleton
    abstract fun bindAppUpdateRepository(
        appUpdateRepositoryImpl: AppUpdateRepositoryImpl
    ): AppUpdateRepository

    companion object {
        // 앱 서버 토큰이 GitHub으로 전송되지 않게 분리
        @Provides
        @Singleton
        @GitHubRelease
        fun provideGitHubOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(GITHUB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(GITHUB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
        }

        @Provides
        @Singleton
        fun provideGitHubReleaseApi(@GitHubRelease okHttpClient: OkHttpClient, json: Json): GitHubReleaseApi {
            return Retrofit.Builder()
                .baseUrl(GITHUB_API_URL)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(GitHubReleaseApi::class.java)
        }
    }
}
