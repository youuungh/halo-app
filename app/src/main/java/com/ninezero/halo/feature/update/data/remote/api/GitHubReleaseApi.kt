package com.ninezero.halo.feature.update.data.remote.api

import com.ninezero.halo.feature.update.data.remote.dto.GitHubReleaseDto
import retrofit2.http.GET

interface GitHubReleaseApi {

    @GET("repos/youuungh/halo-app/releases/latest")
    suspend fun getLatestRelease(): GitHubReleaseDto
}
