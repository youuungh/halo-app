package com.ninezero.halo.feature.settings.presentation.my_account

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.bottomsheet.BottomSheetDragHandle
import com.ninezero.halo.core.ui.components.bottomsheet.FullScreenBottomSheet
import com.ninezero.halo.core.ui.components.bottomsheet.rememberHaloSheetState
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.dialog.LoadingDialog
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.creator.presentation.CreatorApplicationIntent
import com.ninezero.halo.feature.creator.presentation.CreatorApplicationViewModel
import com.ninezero.halo.feature.creator.presentation.components.CreatorApplicationContent
import com.ninezero.halo.feature.settings.presentation.my_account.components.AccountPage
import com.ninezero.halo.feature.settings.presentation.my_account.components.ChangePasswordContent
import com.ninezero.halo.feature.settings.presentation.my_account.components.DeleteAccountDialog
import com.ninezero.halo.feature.settings.presentation.my_account.components.DevicesContent
import com.ninezero.halo.feature.settings.presentation.my_account.components.LeaveCreatorDialog
import com.ninezero.halo.feature.settings.presentation.my_account.components.MyAccountRootContent
import com.ninezero.halo.feature.settings.presentation.my_account.components.creatorStatus
import com.ninezero.halo.navigation.pushTransition
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MyAccountBottomSheet(
    onDismiss: () -> Unit,
    onAccountDeleted: () -> Unit,
    viewModel: MyAccountViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val sheetState = rememberHaloSheetState()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = remember { HazeState() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }

    LaunchedEffect(Unit) {
        viewModel.onIntent(MyAccountIntent.Load)
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is MyAccountSideEffect.ClearFocus -> focusManager.clearFocus()
            is MyAccountSideEffect.AccountDeleted -> onAccountDeleted()
        }
    }

    val scope = rememberCoroutineScope()

    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    FullScreenBottomSheet(
        onDismissRequest = {
            // 시트를 다시 열면 첫 페이지부터
            viewModel.onIntent(MyAccountIntent.BackToRoot)
            onDismiss()
        },
        sheetState = sheetState
    ) {
        // 하위 페이지에서 뒤로가기는 첫 페이지로
        BackHandler(enabled = state.page != MyAccountPage.ROOT) {
            viewModel.onIntent(MyAccountIntent.BackToRoot)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.page,
                transitionSpec = { pushTransition(forward = targetState != MyAccountPage.ROOT) },
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
                label = "my_account_page"
            ) { page ->
                when (page) {
                    MyAccountPage.ROOT -> MyAccountRootContent(
                        state = state,
                        topPadding = headerHeight,
                        onIntent = viewModel::onIntent
                    )

                    MyAccountPage.CHANGE_PASSWORD -> ChangePasswordContent(
                        state = state,
                        topPadding = headerHeight,
                        onIntent = viewModel::onIntent
                    )

                    MyAccountPage.DEVICES -> DevicesContent(
                        state = state,
                        topPadding = headerHeight,
                        onIntent = viewModel::onIntent
                    )

                    MyAccountPage.CREATOR_APPLICATION -> CreatorApplicationPage(
                        hasApplied = creatorStatus(state.isCreator, state.applicationStatus) != null,
                        topPadding = headerHeight,
                        snackbarHostState = snackbarHostState
                    )
                }
            }

            // 제목은 내용과 함께 스크롤, 버튼은 고정
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .haloBlur(hazeState, HaloBlurs.fadeDown(MaterialTheme.colorScheme.surface))
                    .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
            ) {
                BottomSheetDragHandle()

                val isRoot = state.page == MyAccountPage.ROOT
                GlassIconButton(
                    onClick = if (isRoot) close else { { viewModel.onIntent(MyAccountIntent.BackToRoot) } },
                    icon = if (isRoot) R.drawable.ic_close else R.drawable.ic_chevron_left,
                    contentDescription = if (isRoot) "닫기" else "뒤로가기",
                    hazeState = hazeState,
                    size = 36.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            DefaultSnackbarHost(
                hostState = snackbarHostState,
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(MyAccountIntent.SnackbarDismissed) }
    )

    if (state.showDeleteDialog) {
        DeleteAccountDialog(
            isAgreed = state.isDeleteAgreed,
            onAgreementChange = { viewModel.onIntent(MyAccountIntent.DeleteAgreementChanged(it)) },
            onConfirm = { viewModel.onIntent(MyAccountIntent.ConfirmDeleteAccount) },
            onDismiss = { viewModel.onIntent(MyAccountIntent.DismissDeleteDialog) }
        )
    }

    if (state.showLeaveCreatorDialog) {
        LeaveCreatorDialog(
            isAgreed = state.isLeaveAgreed,
            onAgreementChange = { viewModel.onIntent(MyAccountIntent.LeaveAgreementChanged(it)) },
            onConfirm = { viewModel.onIntent(MyAccountIntent.ConfirmLeaveCreator) },
            onDismiss = { viewModel.onIntent(MyAccountIntent.DismissLeaveDialog) }
        )
    }

    state.deviceToLogout?.let { device ->
        ConfirmDialog(
            title = "이 기기에서 로그아웃할까요?",
            message = device.deviceName,
            confirmText = "로그아웃",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { viewModel.onIntent(MyAccountIntent.ConfirmDeviceLogout) },
            onDismiss = { viewModel.onIntent(MyAccountIntent.DismissDeviceLogoutDialog) }
        )
    }

    if (state.isDeleting || state.isLoggingOutDevice || state.isLeavingCreator) {
        LoadingDialog()
    }
}

/** 크리에이터 신청 내용, 열 때마다 다시 받음 */
@Composable
private fun CreatorApplicationPage(
    hasApplied: Boolean,  // 신청 내용을 받기 전에 제목을 정하는 용도
    topPadding: Dp,
    snackbarHostState: SnackbarHostState,
    viewModel: CreatorApplicationViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onIntent(CreatorApplicationIntent.LoadApplication)
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(CreatorApplicationIntent.SnackbarDismissed) }
    )

    val showsStatus = if (state.isLoading) hasApplied else state.application != null
    AccountPage(title = if (showsStatus) "신청 현황" else "크리에이터 신청", topPadding = topPadding) {
        CreatorApplicationContent(state = state, onIntent = viewModel::onIntent)
    }
}
