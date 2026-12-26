package com.ninezero.halo.feature.settings.presentation.info

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.layout.HazeScreenHeader
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationPadding
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.launchCustomTab
import com.ninezero.halo.feature.settings.presentation.components.SettingsMenuItem
import com.ninezero.halo.feature.update.presentation.AppUpdateIntent
import com.ninezero.halo.feature.update.presentation.AppUpdateSheetHost
import com.ninezero.halo.feature.update.presentation.AppUpdateViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState

private const val DEVELOPER_GITHUB_URL = "https://github.com/youuungh"

@Composable
fun InfoScreen(
    onNavigateBack: () -> Unit,
    onNavigateToOpenSourceLicenses: () -> Unit,
    updateViewModel: AppUpdateViewModel = hiltViewModel()
) {
    val updateState by updateViewModel.collectAsState()

    LaunchedEffect(Unit) {
        updateViewModel.onIntent(AppUpdateIntent.Check)
    }

    InfoContent(
        currentVersion = updateState.currentVersion,
        newVersion = updateState.release?.version,
        isChecked = updateState.isChecked,
        onNavigateBack = onNavigateBack,
        onNavigateToOpenSourceLicenses = onNavigateToOpenSourceLicenses,
        onUpdateClick = { updateViewModel.onIntent(AppUpdateIntent.OpenSheet) }
    )

    AppUpdateSheetHost(viewModel = updateViewModel)
}

@Composable
private fun InfoContent(
    currentVersion: String,
    newVersion: String?,
    isChecked: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToOpenSourceLicenses: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val context = LocalContext.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }

    var headerHeight by rememberSaveableDp()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .buttonNavigationPadding()
        ) {
            Spacer(modifier = Modifier.height(headerHeight + 16.dp))

            AppVersionItem(
                currentVersion = currentVersion,
                newVersion = newVersion,
                isChecked = isChecked,
                onUpdateClick = onUpdateClick
            )

            SettingsMenuItem(
                iconRes = null,
                title = "개발자 정보",
                onClick = { context.launchCustomTab(DEVELOPER_GITHUB_URL) }
            )

            SettingsMenuItem(
                iconRes = null,
                title = "오픈소스 라이선스",
                onClick = onNavigateToOpenSourceLicenses
            )
        }

        HazeScreenHeader(
            title = "정보",
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            onNavigateBack = onNavigateBack,
            onHeightMeasured = { headerHeight = it }
        )
    }
}

@Composable
private fun AppVersionItem(
    currentVersion: String,
    newVersion: String?,
    isChecked: Boolean,
    onUpdateClick: () -> Unit
) {
    val clickable = newVersion != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(
                if (clickable) {
                    Modifier
                        .bounceClick()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = MaterialTheme.colorScheme.onSurface),
                            onClick = onUpdateClick
                        )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "앱 버전",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (newVersion != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$newVersion 업데이트",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // 확인하지 못했으면 현재 버전만 표시
            Text(
                text = if (isChecked) "$currentVersion · 최신 버전" else currentVersion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun InfoScreenPreview() {
    HaloTheme {
        InfoContent(
            currentVersion = "1.0.0",
            newVersion = "1.1.0",
            isChecked = true,
            onNavigateBack = {},
            onNavigateToOpenSourceLicenses = {},
            onUpdateClick = {}
        )
    }
}
