package com.ninezero.halo.feature.update.presentation

import com.ninezero.halo.feature.update.domain.model.AppRelease
import java.io.File

data class AppUpdateState(
    val currentVersion: String = "",
    val release: AppRelease? = null,
    val isChecked: Boolean = false,  // 확인 전이거나 실패하면 현재 버전만 표시
    val sheetStep: UpdateSheetStep? = null  // null = 시트 닫힘
)

sealed interface UpdateSheetStep {
    data object Notes : UpdateSheetStep
    data object NeedPermission : UpdateSheetStep
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : UpdateSheetStep
    data object Failed : UpdateSheetStep
}

sealed interface AppUpdateIntent {
    data object CheckOnLaunch : AppUpdateIntent  // "나중에"를 누르지 않은 새 버전이면 시트 표시
    data object Check : AppUpdateIntent
    data object OpenSheet : AppUpdateIntent
    data class StartUpdate(val canInstall: Boolean) : AppUpdateIntent
    data object OpenInstallSettings : AppUpdateIntent
    data object Later : AppUpdateIntent
    data object CloseSheet : AppUpdateIntent  // 다운로드 중이면 중단
}

sealed interface AppUpdateSideEffect {
    data object OpenInstallSettings : AppUpdateSideEffect
    data class Install(val apk: File) : AppUpdateSideEffect
}
