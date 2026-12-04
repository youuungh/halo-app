package com.ninezero.halo.feature.update.presentation

import com.ninezero.halo.feature.update.domain.model.AppRelease
import java.io.File

data class AppUpdateState(
    val currentVersion: String = "",
    val release: AppRelease? = null,
    val isChecked: Boolean = false,  // 확인 전이나 실패면 지금 버전만 보여 줌
    val sheetStep: UpdateSheetStep? = null  // null = 시트 닫힘
)

sealed interface UpdateSheetStep {
    data object Notes : UpdateSheetStep
    data object NeedPermission : UpdateSheetStep
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : UpdateSheetStep
    data object Failed : UpdateSheetStep
}

sealed interface AppUpdateIntent {
    data object CheckOnLaunch : AppUpdateIntent  // "나중에" 안 누른 새 버전이면 시트
    data object Check : AppUpdateIntent
    data object OpenSheet : AppUpdateIntent
    data class StartUpdate(val canInstall: Boolean) : AppUpdateIntent
    data object OpenInstallSettings : AppUpdateIntent
    data object Later : AppUpdateIntent
    data object CloseSheet : AppUpdateIntent  // 받는 중이면 다운로드도 멈춤
}

sealed interface AppUpdateSideEffect {
    data object OpenInstallSettings : AppUpdateSideEffect
    data class Install(val apk: File) : AppUpdateSideEffect
}
