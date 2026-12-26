package com.ninezero.halo.feature.update.presentation

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ninezero.halo.core.ui.components.bottomsheet.FloatingBottomSheet
import com.ninezero.halo.core.ui.components.button.PrimaryButton
import com.ninezero.halo.core.ui.components.button.PrimaryButtonStyle
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toReadableFileSize
import com.ninezero.halo.feature.update.domain.model.AppRelease
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import java.util.Locale

private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

@Composable
fun AppUpdateSheetHost(viewModel: AppUpdateViewModel) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppUpdateSideEffect.OpenInstallSettings -> context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
            )
            is AppUpdateSideEffect.Install -> context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", sideEffect.apk),
                        APK_MIME_TYPE
                    )
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        }
    }

    // 설치 권한을 허용하고 돌아오면 바로 다운로드
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.sheetStep == UpdateSheetStep.NeedPermission && context.canInstallPackages()) {
            viewModel.onIntent(AppUpdateIntent.StartUpdate(canInstall = true))
        }
    }

    val release = state.release
    val step = state.sheetStep
    if (release != null && step != null) {
        FloatingBottomSheet(onDismissRequest = { viewModel.onIntent(AppUpdateIntent.CloseSheet) }) {
            AppUpdateSheetContent(
                step = step,
                currentVersion = state.currentVersion,
                release = release,
                onUpdate = { viewModel.onIntent(AppUpdateIntent.StartUpdate(context.canInstallPackages())) },
                onOpenInstallSettings = { viewModel.onIntent(AppUpdateIntent.OpenInstallSettings) },
                onLater = { viewModel.onIntent(AppUpdateIntent.Later) },
                onClose = { viewModel.onIntent(AppUpdateIntent.CloseSheet) }
            )
        }
    }
}

private fun Context.canInstallPackages(): Boolean = packageManager.canRequestPackageInstalls()

@Composable
private fun AppUpdateSheetContent(
    step: UpdateSheetStep,
    currentVersion: String,
    release: AppRelease,
    onUpdate: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onLater: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
    ) {
        when (step) {
            is UpdateSheetStep.Notes -> {
                SheetTitle(
                    title = "새 버전이 있습니다",
                    description = "$currentVersion → ${release.version} · ${release.apkSize.toReadableFileSize()}"
                )
                if (release.notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    ReleaseNotes(notes = release.notes)
                }
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(text = "업데이트", onClick = onUpdate)
                Spacer(modifier = Modifier.height(8.dp))
                PrimaryButton(text = "나중에", onClick = onLater, style = PrimaryButtonStyle.Tonal)
            }
            is UpdateSheetStep.NeedPermission -> {
                SheetTitle(
                    title = "설치 허용이 필요합니다",
                    description = "업데이트를 설치하려면 Halo에서 앱 설치를 허용해야 합니다. 처음 한 번만 허용하면 됩니다."
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(text = "설정에서 허용", onClick = onOpenInstallSettings)
                Spacer(modifier = Modifier.height(8.dp))
                PrimaryButton(text = "나중에", onClick = onLater, style = PrimaryButtonStyle.Tonal)
            }
            is UpdateSheetStep.Downloading -> {
                SheetTitle(
                    title = "다운로드 중입니다",
                    description = "${release.version} · ${step.downloadedBytes.toMegabytes()} / ${step.totalBytes.toReadableFileSize()}"
                )
                Spacer(modifier = Modifier.height(20.dp))
                DownloadProgress(downloadedBytes = step.downloadedBytes, totalBytes = step.totalBytes)
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(text = "취소", onClick = onClose, style = PrimaryButtonStyle.Tonal)
            }
            is UpdateSheetStep.Failed -> {
                SheetTitle(
                    title = "다운로드하지 못했습니다",
                    description = "네트워크 연결을 확인한 뒤 다시 시도해 주세요."
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(text = "다시 시도", onClick = onUpdate)
                Spacer(modifier = Modifier.height(8.dp))
                PrimaryButton(text = "닫기", onClick = onClose, style = PrimaryButtonStyle.Tonal)
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String, description: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ReleaseNotes(notes: List<String>) {
    val textCenter = with(LocalDensity.current) { 4.6.sp.roundToPx() }
    Text(
        text = "변경 내역",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        notes.forEach { note ->
            Row {
                Box(
                    modifier = Modifier
                        .alignBy { it.measuredHeight / 2 + textCenter }
                        .size(4.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
    }
}

@Composable
private fun DownloadProgress(downloadedBytes: Long, totalBytes: Long) {
    val progress = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun Long.toMegabytes(): String = String.format(Locale.getDefault(), "%.1f", this / (1024.0 * 1024.0))

@HaloLightDarkPreview
@Composable
private fun AppUpdateSheetContentPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AppUpdateSheetContent(
                step = UpdateSheetStep.Notes,
                currentVersion = "1.0.0",
                release = AppRelease(
                    version = "1.1.0",
                    notes = listOf("업데이트 알림을 추가했습니다", "채팅 사진 전송 오류를 고쳤습니다"),
                    apkUrl = "",
                    apkSize = 20_399_614
                ),
                onUpdate = {},
                onOpenInstallSettings = {},
                onLater = {},
                onClose = {}
            )
        }
    }
}
