package com.ninezero.halo.core.ui.components.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheWriter
import java.util.Collections
import java.util.concurrent.Executors

/** 동영상 미리 받기 */
@OptIn(UnstableApi::class)
object VideoPreloader {
    private const val PREFETCH_BYTES = 2L * 1024 * 1024  // 2MB ~ 4Mbps 기준 수 초 분량

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "video-preloader").apply { isDaemon = true }
    }

    // 받아 둔 url
    private val frontCached = Collections.synchronizedSet(HashSet<String>())
    private val fullyCached = Collections.synchronizedSet(HashSet<String>())

    // 최신 요청 번호
    @Volatile
    private var generation = 0

    @Volatile
    private var activeWriter: CacheWriter? = null

    fun prefetch(context: Context, urls: List<String>) {  // 첫 동영상은 전체, 나머지는 앞부분만
        val targets = urls.filter { it.isNotBlank() }
        if (targets.isEmpty()) return

        val myGeneration = ++generation
        activeWriter?.cancel()

        val factory = VideoCache.cacheDataSourceFactory(context.applicationContext)
        executor.execute {
            for ([index, url] in targets.withIndex()) {
                if (myGeneration != generation) return@execute
                val full = index == 0
                if (full) {
                    if (url in fullyCached) continue
                } else {
                    if (url in frontCached || url in fullyCached) continue
                }
                val dataSpec = DataSpec.Builder()
                    .setUri(url)
                    .apply { if (!full) setLength(PREFETCH_BYTES) }
                    .build()
                val writer = CacheWriter(factory.createDataSource(), dataSpec, null, null)
                activeWriter = writer
                try {
                    writer.cache()
                    if (full) fullyCached.add(url) else frontCached.add(url)
                } catch (_: Exception) {
                    // 취소·네트워크 오류 무시
                }
            }
        }
    }
}
