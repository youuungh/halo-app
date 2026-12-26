package com.ninezero.halo.feature.settings.presentation.my_account.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.loading.CenteredLoadingIndicator
import com.ninezero.halo.core.ui.components.section.SettingsDivider
import com.ninezero.halo.core.ui.components.section.SettingsGroup
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.auth.domain.model.Device
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountIntent
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountState

@Composable
internal fun DevicesContent(
    state: MyAccountState,
    onIntent: (MyAccountIntent) -> Unit,
    topPadding: Dp = 0.dp
) {
    AccountPage(title = "로그인된 기기", topPadding = topPadding) {
        Text(
            text = "내 계정에 로그인된 기기 목록입니다.\n낯선 기기가 있다면 로그아웃해주세요.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            state.isDevicesLoading -> {
                CenteredLoadingIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp)
                )
            }

            state.devicesError != null -> {
                ListErrorState(
                    title = "기기 목록을 불러오지 못했습니다",
                    reason = state.devicesError,
                    onRetry = { onIntent(MyAccountIntent.RetryLoadDevices) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp)
                )
            }

            else -> {
                SettingsGroup {
                    state.devices.forEachIndexed { index, device ->
                        if (index > 0) SettingsDivider(startPadding = DividerStart)
                        DeviceRow(
                            device = device,
                            onLogoutClick = { onIntent(MyAccountIntent.RequestDeviceLogout(device)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(
    device: Device,
    onLogoutClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tablet_smartphone),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = device.deviceName.ifBlank { "알 수 없는 기기" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (device.isCurrent) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "현재 기기",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = listOfNotNull(
                    device.os.takeIf { it.isNotBlank() },
                    "${device.lastActiveAt.toRelativeTime()} 활동"
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val locationText = device.location?.takeIf { it.isNotBlank() }
                ?: device.ipAddress.takeIf { it.isNotBlank() }
            if (locationText != null) {
                Text(
                    text = locationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!device.isCurrent) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "로그아웃",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { onLogoutClick() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
