package com.ninezero.halo.feature.update.domain.repository

import com.ninezero.halo.feature.update.domain.model.AppRelease
import com.ninezero.halo.feature.update.domain.model.UpdateDownload
import kotlinx.coroutines.flow.Flow

interface AppUpdateRepository {
    val currentVersion: String

    /** 새 릴리즈 확인, 성공하면 앱을 끌 때까지 결과 유지 */
    suspend fun getNewerRelease(): Result<AppRelease?>

    fun download(release: AppRelease): Flow<UpdateDownload>

    /** 시작 알림에서 "나중에"를 누른 버전인지 */
    suspend fun isDismissed(version: String): Boolean

    suspend fun dismiss(version: String)
}
