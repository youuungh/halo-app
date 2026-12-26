package com.ninezero.halo.feature.update.presentation

import androidx.lifecycle.ViewModel
import com.ninezero.halo.feature.update.domain.model.UpdateDownload
import com.ninezero.halo.feature.update.domain.repository.AppUpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val appUpdateRepository: AppUpdateRepository
) : ViewModel(), OrbitContainerHost<AppUpdateState, AppUpdateState, AppUpdateSideEffect> {

    override val container: OrbitContainer<AppUpdateState, AppUpdateState, AppUpdateSideEffect> =
        orbitContainer(AppUpdateState(currentVersion = appUpdateRepository.currentVersion))

    private var launchChecked = false  // 앱을 켰을 때 한 번만 확인
    private var downloadJob: Job? = null

    fun onIntent(intent: AppUpdateIntent) {
        when (intent) {
            is AppUpdateIntent.CheckOnLaunch -> checkOnLaunch()
            is AppUpdateIntent.Check -> check()
            is AppUpdateIntent.OpenSheet -> openSheet()
            is AppUpdateIntent.StartUpdate -> startUpdate(intent.canInstall)
            is AppUpdateIntent.OpenInstallSettings -> openInstallSettings()
            is AppUpdateIntent.Later -> later()
            is AppUpdateIntent.CloseSheet -> closeSheet()
        }
    }

    private fun checkOnLaunch() {
        if (launchChecked) return
        launchChecked = true
        intent {
            val release = appUpdateRepository.getNewerRelease().getOrNull() ?: return@intent
            if (appUpdateRepository.isDismissed(release.version)) {
                reduce { state.copy(release = release, isChecked = true) }
            } else {
                reduce { state.copy(release = release, isChecked = true, sheetStep = UpdateSheetStep.Notes) }
            }
        }
    }

    private fun check() = intent {
        appUpdateRepository.getNewerRelease()
            .onSuccess { release -> reduce { state.copy(release = release, isChecked = true) } }
    }

    private fun openSheet() = intent {
        if (state.release != null) reduce { state.copy(sheetStep = UpdateSheetStep.Notes) }
    }

    private fun startUpdate(canInstall: Boolean) {
        if (downloadJob?.isActive == true) return
        downloadJob = intent {
            val release = state.release ?: return@intent
            if (!canInstall) {
                reduce { state.copy(sheetStep = UpdateSheetStep.NeedPermission) }
                return@intent
            }
            reduce { state.copy(sheetStep = UpdateSheetStep.Downloading(0, release.apkSize)) }
            try {
                appUpdateRepository.download(release).collect { download ->
                    when (download) {
                        is UpdateDownload.Progress -> reduce {
                            state.copy(sheetStep = UpdateSheetStep.Downloading(download.downloadedBytes, download.totalBytes))
                        }
                        is UpdateDownload.Done -> {
                            reduce { state.copy(sheetStep = null) }
                            postSideEffect(AppUpdateSideEffect.Install(download.file))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "업데이트 다운로드 실패")
                reduce { state.copy(sheetStep = UpdateSheetStep.Failed) }
            }
        }
    }

    private fun openInstallSettings() = intent {
        postSideEffect(AppUpdateSideEffect.OpenInstallSettings)
    }

    private fun later() = intent {
        state.release?.let { appUpdateRepository.dismiss(it.version) }
        reduce { state.copy(sheetStep = null) }
    }

    private fun closeSheet() = intent {
        downloadJob?.cancel()
        reduce { state.copy(sheetStep = null) }
    }
}
