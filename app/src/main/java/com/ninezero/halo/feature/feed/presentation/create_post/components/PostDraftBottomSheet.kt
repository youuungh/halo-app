package com.ninezero.halo.feature.feed.presentation.create_post.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.media.MediaUtils
import com.ninezero.halo.core.ui.components.bottomsheet.FullScreenBottomSheet
import com.ninezero.halo.core.ui.components.bottomsheet.SheetHeader
import com.ninezero.halo.core.ui.components.bottomsheet.blockSheetFling
import com.ninezero.halo.core.ui.components.bottomsheet.rememberHaloSheetState
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationHeight
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenu
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenuItem
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.PostDraft
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun PostDraftBottomSheet(
    drafts: List<PostDraft>,
    showDeletedSnackbar: Boolean,
    sheetState: SheetState,
    onDraftClick: (PostDraft) -> Unit,
    onDeleteDraft: (PostDraft) -> Unit,
    onDismiss: () -> Unit,
    onSnackbarDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    var headerHeight by remember { mutableStateOf(0.dp) }

    val sheetProperties = remember {
        ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = false
        )
    }

    FullScreenBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        properties = sheetProperties
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor)
        ) {
            // 목록이 비어도 헤더 블러가 같게 보이도록 유지
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                when {
                    drafts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = headerHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "임시 저장된 글이 없어요",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .blockSheetFling(),
                            contentPadding = PaddingValues(top = headerHeight, bottom = buttonNavigationHeight()),
                            overscrollEffect = null
                        ) {
                            item {
                                HaloDivider()
                            }
                            items(
                                items = drafts,
                                key = { it.id }
                            ) { draft ->
                                PostDraftItem(
                                    hazeState = hazeState,
                                    draft = draft,
                                    onClick = { onDraftClick(draft) },
                                    onDelete = { onDeleteDraft(draft) }
                                )
                                HaloDivider()
                            }
                        }
                    }
                }
            }

            SheetHeader(
                title = "임시 저장",
                onClose = onDismiss,
                hazeState = hazeState,
                onHeightChange = { headerHeight = it }
            )

            DefaultSnackbarHost(
                hostState = snackbarHostState,
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    SnackbarHandler(
        message = "삭제됨".takeIf { showDeletedSnackbar },
        hostState = snackbarHostState,
        onDismiss = onSnackbarDismiss
    )
}

@Composable
private fun PostDraftItem(
    hazeState: HazeState,
    draft: PostDraft,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val imageSize = 100.dp
    val horizontalPadding = 16.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null
            ) { onClick() }
            .padding(vertical = 12.dp)
    ) {
        // 이름 + 시간 + 더보기
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f)) {
                Text(
                    text = draft.authorDisplayName ?: draft.authorUsername,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline()
                )

                Text(
                    text = " · ${draft.updatedAt.toRelativeTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline()
                )
            }

            Box {
                Icon(
                    painter = painterResource(R.drawable.ic_ellipsis_horizontal),
                    contentDescription = "더보기",
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(
                            interactionSource = null,
                            indication = null
                        ) { showMenu = true },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (showMenu) {
                    HaloPopupMenu(
                        hazeState = hazeState,
                        alignment = Alignment.TopEnd,
                        onDismiss = { showMenu = false }
                    ) {
                        HaloPopupMenuItem(
                            text = "임시 저장 삭제",
                            icon = R.drawable.ic_delete,
                            onClick = onDelete,
                            destructive = true
                        )
                    }
                }
            }
        }

        // 본문
        if (draft.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = draft.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }

        // 첨부 미디어
        if (draft.mediaUris.isNotEmpty()) {
            val context = LocalContext.current
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                overscrollEffect = null
            ) {
                items(draft.mediaUris) { uri ->
                    val isVideo = remember(uri) {
                        MediaUtils.resolveMimeType(context, uri).startsWith("video/")
                    }
                    PostDraftMediaThumbnail(
                        model = uri,
                        isVideo = isVideo,
                        size = imageSize,
                        placeholderColor = placeholderColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PostDraftMediaThumbnail(
    model: Any?,
    isVideo: Boolean,
    size: Dp,
    placeholderColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.small)
    ) {
        AsyncImage(
            model = model,
            contentDescription = if (isVideo) "첨부 동영상" else "첨부 이미지",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(placeholderColor),
            error = ColorPainter(placeholderColor)
        )
        if (isVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_circle),
                    contentDescription = "재생",
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostDraftBottomSheetPreview() {
    HaloTheme {
        val sheetState = rememberHaloSheetState()
        PostDraftBottomSheet(
            drafts = listOf(
                PostDraft(
                    id = 1,
                    content = "오늘 새로운 프로젝트를 시작했습니다! 정말 기대되네요.",
                    mediaUris = listOf(
                        "https://picsum.photos/200/200".toUri(),
                        "https://picsum.photos/201/200".toUri()
                    ),
                    authorUsername = "developer",
                    authorDisplayName = "개발자",
                    updatedAt = System.currentTimeMillis() - 3600000
                ),
                PostDraft(
                    id = 2,
                    content = "두 번째 임시 저장 글입니다.",
                    mediaUris = emptyList(),
                    authorUsername = "developer",
                    authorDisplayName = "개발자",
                    updatedAt = System.currentTimeMillis() - 7200000
                )
            ),
            showDeletedSnackbar = false,
            sheetState = sheetState,
            onDraftClick = {},
            onDeleteDraft = {},
            onDismiss = {},
            onSnackbarDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun PostDraftBottomSheetEmptyPreview() {
    HaloTheme {
        val sheetState = rememberHaloSheetState()
        PostDraftBottomSheet(
            drafts = emptyList(),
            showDeletedSnackbar = false,
            sheetState = sheetState,
            onDraftClick = {},
            onDeleteDraft = {},
            onDismiss = {},
            onSnackbarDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun PostDraftItemPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostDraftItem(
                hazeState = remember { HazeState() },
                draft = PostDraft(
                    id = 1,
                    content = "오늘 새로운 프로젝트를 시작했습니다! 정말 기대되네요. 많은 분들이 관심 가져주시면 좋겠습니다.",
                    mediaUris = listOf(
                        "https://picsum.photos/200/200".toUri(),
                        "https://picsum.photos/201/200".toUri()
                    ),
                    authorUsername = "developer",
                    authorDisplayName = "개발자",
                    updatedAt = System.currentTimeMillis() - 3600000
                ),
                onClick = {},
                onDelete = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostDraftMediaThumbnailImagePreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                PostDraftMediaThumbnail(
                    model = "https://picsum.photos/200/200",
                    isVideo = false,
                    size = 100.dp,
                    placeholderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostDraftMediaThumbnailVideoPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                PostDraftMediaThumbnail(
                    model = "https://picsum.photos/200/200",
                    isVideo = true,
                    size = 100.dp,
                    placeholderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
