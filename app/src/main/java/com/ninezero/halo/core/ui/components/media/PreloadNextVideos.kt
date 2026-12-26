package com.ninezero.halo.core.ui.components.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private const val PRELOAD_COUNT = 2

/** 다음에 나올 동영상 미리 받기 */
@Composable
fun <K : Any> PreloadNextVideos(activeKey: K?, videos: List<Pair<K, String>>) {
    val context = LocalContext.current
    val enabled = LocalAutoplayEnabled.current
    // 재생 중인 동영상이 없으면 마지막에 본 것 기준
    var lastActiveKey by rememberSaveable { mutableStateOf<K?>(null) }
    LaunchedEffect(activeKey) {
        if (activeKey != null) lastActiveKey = activeKey
    }
    val nextUrls = remember(videos, lastActiveKey) {
        val lastIndex = videos.indexOfFirst { it.first == lastActiveKey }
        videos.drop(lastIndex + 1).take(PRELOAD_COUNT).map { it.second }
    }
    LaunchedEffect(nextUrls, enabled) {
        // 숨은 탭이 보이는 탭의 미리 받기를 취소하지 않게
        if (enabled) VideoPreloader.prefetch(context, nextUrls)
    }
}
