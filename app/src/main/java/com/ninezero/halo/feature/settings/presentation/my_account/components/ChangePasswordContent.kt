package com.ninezero.halo.feature.settings.presentation.my_account.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PrimaryButton
import com.ninezero.halo.core.ui.components.input.LabeledTextField
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountIntent
import com.ninezero.halo.feature.settings.presentation.my_account.MyAccountState

@Composable
internal fun ChangePasswordContent(
    state: MyAccountState,
    onIntent: (MyAccountIntent) -> Unit,
    topPadding: Dp = 0.dp
) {
    // 시트 창이 키보드만큼 줄어 imePadding 불필요
    AccountPage(title = "비밀번호 변경", topPadding = topPadding) {
        Text(
            text = "변경하면 현재 기기를 제외한 모든 기기에서 로그아웃됩니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        LabeledTextField(
            value = state.currentPassword,
            onValueChange = { onIntent(MyAccountIntent.CurrentPasswordChanged(it)) },
            label = "현재 비밀번호",
            isPassword = true,
            isPasswordVisible = state.isCurrentPasswordVisible,
            onPasswordVisibilityToggle = { onIntent(MyAccountIntent.ToggleCurrentPasswordVisibility) },
            keyboardType = KeyboardType.Password,
            isError = state.currentPasswordError != null,
            errorMessage = state.currentPasswordError,
            enabled = !state.isSubmitting
        )

        Spacer(modifier = Modifier.height(16.dp))

        LabeledTextField(
            value = state.newPassword,
            onValueChange = { onIntent(MyAccountIntent.NewPasswordChanged(it)) },
            label = "새 비밀번호",
            isPassword = true,
            isPasswordVisible = state.isNewPasswordVisible,
            onPasswordVisibilityToggle = { onIntent(MyAccountIntent.ToggleNewPasswordVisibility) },
            keyboardType = KeyboardType.Password,
            isError = state.newPasswordError != null,
            errorMessage = state.newPasswordError,
            enabled = !state.isSubmitting
        )

        Spacer(modifier = Modifier.height(16.dp))

        LabeledTextField(
            value = state.confirmPassword,
            onValueChange = { onIntent(MyAccountIntent.ConfirmPasswordChanged(it)) },
            label = "새 비밀번호 확인",
            isPassword = true,
            isPasswordVisible = state.isConfirmPasswordVisible,
            onPasswordVisibilityToggle = { onIntent(MyAccountIntent.ToggleConfirmPasswordVisibility) },
            keyboardType = KeyboardType.Password,
            isError = state.confirmPasswordError != null,
            errorMessage = state.confirmPasswordError,
            enabled = !state.isSubmitting
        )

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "변경하기",
            onClick = { onIntent(MyAccountIntent.SubmitPasswordChange) },
            isLoading = state.isSubmitting
        )
    }
}
