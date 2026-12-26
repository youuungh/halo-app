package com.ninezero.halo.feature.settings.presentation.my_account.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.shimmer
import com.ninezero.halo.core.ui.components.section.SettingsDivider
import com.ninezero.halo.core.ui.components.section.SettingsGroup
import com.ninezero.halo.core.ui.components.section.SettingsInfoRow
import com.ninezero.halo.core.ui.components.section.SettingsRowHeight
import com.ninezero.halo.core.ui.components.section.SettingsSectionLabel
import com.ninezero.halo.core.ui.theme.GroupShape
import com.ninezero.halo.core.ui.theme.MembershipColors
import com.ninezero.halo.core.util.toFormattedDate
import com.ninezero.halo.feature.creator.domain.model.CreatorApplicationStatus
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountIntent
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountState

@Composable
internal fun MyAccountRootContent(
    state: MyAccountState,
    onIntent: (MyAccountIntent) -> Unit,
    topPadding: Dp = 0.dp
) {
    AccountPage(title = "내 계정", topPadding = topPadding) {
        SettingsSectionLabel("계정 정보")
        SettingsGroup {
            SettingsInfoRow("이메일", state.email)
            SettingsDivider()
            SettingsInfoRow("로그인 방법", state.loginMethods)
            SettingsDivider()
            SettingsInfoRow("가입일", state.joinedAt?.toFormattedDate("yyyy.MM.dd"))
        }

        SettingsSectionLabel("보안", modifier = Modifier.padding(top = 16.dp))
        SettingsGroup {
            if (state.hasPassword) {
                MenuRow(R.drawable.ic_key, "비밀번호 변경", onClick = { onIntent(MyAccountIntent.ChangePasswordClick) })
                SettingsDivider(startPadding = DividerStart)
            }
            MenuRow(
                iconRes = R.drawable.ic_tablet_smartphone,
                title = "로그인된 기기",
                value = state.devices.size.takeIf { it > 0 }?.let { "${it}대" },
                onClick = { onIntent(MyAccountIntent.DevicesClick) }
            )
        }

        SettingsSectionLabel("크리에이터", modifier = Modifier.padding(top = 16.dp))
        if (!state.isCreatorLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SettingsRowHeight)
                    .clip(GroupShape)
                    .shimmer()
            )
        } else {
            SettingsGroup {
                Column(modifier = Modifier.background(MembershipColors.groupCardBrush)) {
                    val status = creatorStatus(state.isCreator, state.applicationStatus)
                    MenuRow(
                        iconRes = R.drawable.ic_store,
                        title = if (status != null) "신청 현황" else "크리에이터 신청하기",
                        status = status,
                        onClick = { onIntent(MyAccountIntent.CreatorApplicationClick) }
                    )
                    if (state.isCreator) {
                        SettingsDivider(startPadding = DividerStart)
                        MenuRow(R.drawable.ic_user_minus, "크리에이터 해제", onClick = { onIntent(MyAccountIntent.LeaveCreatorClick) })
                    }
                }
            }
        }

        // 계정 삭제
        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroup {
            MenuRow(
                iconRes = R.drawable.ic_delete,
                title = "계정 삭제하기",
                isDanger = true,
                onClick = { onIntent(MyAccountIntent.DeleteAccountClick) }
            )
        }
    }
}

private val MyAccountState.loginMethods: String?
    get() {
        if (email == null) return null
        val socials = socialProviders.map {
            when (it) {
                "KAKAO" -> "카카오"
                "NAVER" -> "네이버"
                else -> "구글"
            }
        }
        return (listOfNotNull("이메일".takeIf { hasPassword }) + socials).joinToString(" · ")
    }

internal class CreatorStatus(val label: String, val isActive: Boolean)

internal fun creatorStatus(isCreator: Boolean, applicationStatus: CreatorApplicationStatus?): CreatorStatus? = when {
    isCreator || applicationStatus == CreatorApplicationStatus.APPROVED -> CreatorStatus("승인됨", true)
    applicationStatus == CreatorApplicationStatus.PENDING -> CreatorStatus("심사 중", true)
    applicationStatus == CreatorApplicationStatus.REJECTED -> CreatorStatus("반려됨", false)
    applicationStatus == CreatorApplicationStatus.REVOKED -> CreatorStatus("해제됨", false)
    else -> null
}

@Composable
private fun MenuRow(
    iconRes: Int,
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    status: CreatorStatus? = null,
    isDanger: Boolean = false
) {
    val tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple()
            ) { onClick() }
            .heightIn(min = SettingsRowHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
        if (status != null) {
            val statusColor = if (status.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = statusColor,
                modifier = Modifier
                    .border(0.5.dp, statusColor, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
