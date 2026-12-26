package com.ninezero.halo.feature.feed.presentation.reply

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassActionButton
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationPadding
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.components.popup.ProfilePopupData
import com.ninezero.halo.core.ui.components.popup.ProfilePopupHost
import com.ninezero.halo.core.ui.components.popup.rememberProfilePopupHostState
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.text.completeMention
import com.ninezero.halo.core.ui.components.text.typingMention
import com.ninezero.halo.core.util.createCameraImageUri
import com.ninezero.halo.feature.feed.presentation.reply.components.MENTION_HEIGHT_MILLIS
import com.ninezero.halo.feature.feed.presentation.reply.components.MentionHeightEasing
import com.ninezero.halo.feature.feed.presentation.reply.components.MentionSuggestions
import com.ninezero.halo.feature.feed.presentation.reply.components.ReplyThreadSection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.collectLatest
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private val MentionCardGap = 8.dp
private val MentionCardOrigin = TransformOrigin(0.5f, 1f)
private val MentionCardEnter =
    scaleIn(spring(dampingRatio = 0.9f, stiffness = 480f), initialScale = 0.94f, transformOrigin = MentionCardOrigin) +
            fadeIn(tween(180))
private val MentionCardExit =
    scaleOut(tween(150, easing = FastOutLinearInEasing), targetScale = 0.96f, transformOrigin = MentionCardOrigin) +
            fadeOut(tween(150))

@Composable
fun ReplyScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    viewModel: ReplyViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isCameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> isCameraPermissionGranted = granted }

    BackHandler {
        viewModel.onIntent(ReplyIntent.NavigateBack)
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is ReplySideEffect.NavigateBack -> {
                keyboardController?.hide()
                onNavigateBack()
            }
            is ReplySideEffect.ReplySubmitted -> {
                keyboardController?.hide()
                onNavigateBack()
            }
        }
    }

    ReplyScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateToProfile = onNavigateToProfile,
        isCameraPermissionGranted = isCameraPermissionGranted,
        onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
    )
}

@Composable
internal fun ReplyScreenContent(
    state: ReplyState,
    onIntent: (ReplyIntent) -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    isCameraPermissionGranted: Boolean = true,
    onRequestCameraPermission: () -> Unit = {}
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val hazeState = remember { HazeState() }
    val backgroundColor = MaterialTheme.colorScheme.background
    val density = LocalDensity.current
    var headerHeight by rememberSaveableDp()
    var showClearDialog by remember { mutableStateOf(false) }
    val hasContent = state.replyContent.isNotBlank()
    val hasAnyContent = hasContent || state.selectedMediaUris.isNotEmpty()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val profilePopupState = rememberProfilePopupHostState()
    var replyInput by remember {
        mutableStateOf(TextFieldValue(state.replyContent, TextRange(state.replyContent.length)))
    }
    val typingMention = replyInput.typingMention()
    var isMentionClosed by remember(typingMention) { mutableStateOf(false) }
    val showMentions = typingMention != null && !isMentionClosed && (state.isMentionLoading || state.mentionUsers.isNotEmpty())
    var mentionCardHeight by remember { mutableStateOf(0.dp) }
    var shownMentionUsers by remember { mutableStateOf(state.mentionUsers) }  // 사라지는 동안 보여 줄 마지막 목록
    if (showMentions) shownMentionUsers = state.mentionUsers

    val updateReplyInput: (TextFieldValue) -> Unit = {
        replyInput = it
        onIntent(ReplyIntent.UpdateReplyContent(it.text))
    }

    LaunchedEffect(typingMention) {
        onIntent(ReplyIntent.SearchMention(typingMention))
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
        // 키보드가 올라오면 맨 아래로 스크롤
        snapshotFlow { scrollState.maxValue }
            .collectLatest { max ->
                if (max > 0) scrollState.scrollTo(max)
            }
    }

    var cameraImageUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onIntent(ReplyIntent.AddMedia(uris))
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) cameraImageUri?.let { onIntent(ReplyIntent.AddMedia(listOf(it))) }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onIntent(ReplyIntent.AddMedia(listOf(it))) }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { onIntent(ReplyIntent.SnackbarDismissed) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .imePadding()
                .verticalScroll(scrollState)
                .buttonNavigationPadding()
        ) {
            Spacer(modifier = Modifier.height(headerHeight + 8.dp))

            // 댓글에 다는 답글이면 원글 대신 그 댓글 표시
            val parentComment = state.parentComment
            val post = state.post
            val author = parentComment?.author ?: post?.author
            if (author != null) {
                ReplyThreadSection(
                    authorName = author.name,
                    authorRole = author.role,
                    authorAvatarUrl = author.smallAvatarUrl,
                    onProfileClick = { offset ->
                        when {
                            author.isDeleted -> Unit
                            state.myProfile?.userId == author.id -> onNavigateToProfile(author.id)
                            else -> profilePopupState.show(author.id, offset)
                        }
                    },
                    content = (parentComment?.content ?: post?.content).orEmpty(),
                    mediaAttachments = (parentComment?.mediaAttachments ?: post?.mediaAttachments).orEmpty(),
                    myProfile = state.myProfile,
                    isReplyToComment = state.isReplyToComment,
                    replyContent = replyInput,
                    selectedMediaUris = state.selectedMediaUris,
                    onContentChange = updateReplyInput,
                    onImageClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onVideoClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onCameraClick = {
                        if (isCameraPermissionGranted) {
                            val uri = context.createCameraImageUri()
                            cameraImageUri = uri
                            cameraLauncher.launch(uri)
                        } else {
                            onRequestCameraPermission()
                        }
                    },
                    onRemoveMedia = { onIntent(ReplyIntent.RemoveMedia(it)) },
                    hasContent = hasContent,
                    onClearClick = { showClearDialog = true },
                    focusRequester = focusRequester
                )
            }

            // 목록이 뜨면 입력 중인 줄을 그 위로 올림
            MentionSpace(height = if (showMentions) mentionCardHeight + MentionCardGap else 0.dp)
        }

        AnimatedVisibility(
            visible = showMentions,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .buttonNavigationPadding(),
            enter = MentionCardEnter,
            exit = MentionCardExit
        ) {
            MentionSuggestions(
                users = shownMentionUsers,
                hazeState = hazeState,
                onUserClick = { updateReplyInput(replyInput.completeMention(it.username)) },
                onCloseClick = { isMentionClosed = true },
                onHeightChange = { mentionCardHeight = it },
                modifier = Modifier.padding(start = 20.dp, end = 16.dp, bottom = MentionCardGap)
            )
        }

        // 헤더
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
                .blockTouches()
                .onGloballyPositioned { coordinates ->
                    headerHeight = with(density) { coordinates.size.height.toDp() }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPaddingIgnoringVisibility()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = { onIntent(ReplyIntent.NavigateBack) },
                    icon = R.drawable.ic_close,
                    contentDescription = "닫기",
                    hazeState = hazeState
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (state.isReplyToComment) "답글 달기" else "댓글 달기",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(12.dp))

                val isEnabled = hasAnyContent && !state.isSubmitting
                GlassActionButton(
                    onClick = { onIntent(ReplyIntent.SubmitReply) },
                    hazeState = hazeState,
                    enabled = isEnabled
                ) {
                    Text(
                        text = "게시",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )

        if (showClearDialog) {
            ConfirmDialog(
                title = "작성한 내용을 삭제하시겠어요?",
                confirmText = "삭제",
                dismissText = "취소",
                confirmTone = PillButtonTone.Destructive,
                onConfirm = {
                    updateReplyInput(TextFieldValue())
                    onIntent(ReplyIntent.ClearAllMedia)
                    showClearDialog = false
                },
                onDismiss = { showClearDialog = false }
            )
        }

        ProfilePopupHost(
            state = profilePopupState,
            hazeState = hazeState,
            resolveAuthor = { authorId ->
                val author = state.post?.author?.takeIf { it.id == authorId }
                    ?: state.parentComment?.author?.takeIf { it.id == authorId }
                author?.let { ProfilePopupData(id = it.id, isFollowing = it.isFollowing) }
            },
            onNavigateToProfile = onNavigateToProfile,
            onFollow = { onIntent(ReplyIntent.ToggleAuthorFollow(it, shouldFollow = true)) },
            onUnfollow = { onIntent(ReplyIntent.ToggleAuthorFollow(it, shouldFollow = false)) }
        )
    }
}

@Composable
private fun MentionSpace(height: Dp) {
    val animatedHeight by animateDpAsState(
        targetValue = height,
        animationSpec = tween(MENTION_HEIGHT_MILLIS, easing = MentionHeightEasing),
        label = "mention_space"
    )
    Spacer(modifier = Modifier.height(animatedHeight))
}
