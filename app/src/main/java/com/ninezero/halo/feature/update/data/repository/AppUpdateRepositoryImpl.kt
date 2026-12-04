package com.ninezero.halo.feature.update.data.repository

import android.content.Context
import com.ninezero.halo.BuildConfig
import com.ninezero.halo.core.datastore.PreferencesManager
import com.ninezero.halo.core.di.GitHubRelease
import com.ninezero.halo.feature.update.data.remote.api.GitHubReleaseApi
import com.ninezero.halo.feature.update.data.remote.dto.GitHubReleaseDto
import com.ninezero.halo.feature.update.domain.model.AppRelease
import com.ninezero.halo.feature.update.domain.model.UpdateDownload
import com.ninezero.halo.feature.update.domain.repository.AppUpdateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val UPDATE_DIR = "updates"  // file_paths.xml의 cache-path와 같게
private const val BUFFER_SIZE = 8 * 1024
private val BULLET_PREFIX = Regex("""^\s*[-*]\s+""")
private val MARKDOWN_LINK = Regex("""\[([^]]+)]\([^)]*\)""")

@Singleton
class AppUpdateRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val api: GitHubReleaseApi,
    @param:GitHubRelease private val okHttpClient: OkHttpClient,
    private val preferencesManager: PreferencesManager
) : AppUpdateRepository {

    override val currentVersion: String = BuildConfig.VERSION_NAME

    private val checkMutex = Mutex()
    private var checked: AppRelease? = null
    private var hasChecked = false

    override suspend fun getNewerRelease(): Result<AppRelease?> = checkMutex.withLock {
        if (hasChecked) return Result.success(checked)
        try {
            val release = api.getLatestRelease().toNewerRelease()
            checked = release
            hasChecked = true
            Result.success(release)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "업데이트 확인 실패")
            Result.failure(e)
        }
    }

    override fun download(release: AppRelease): Flow<UpdateDownload> = flow {
        val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }  // 지난번 받은 파일 정리
        val file = File(dir, "Halo-${release.version}.apk")

        try {
            okHttpClient.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("APK 다운로드 실패: ${response.code}")
                val body = response.body
                val total = body.contentLength().takeIf { it > 0 } ?: release.apkSize
                var downloaded = 0L
                var lastPercent = -1

                body.byteStream().use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()  // 취소하면 다음 조각에서 멈춤
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = (downloaded * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                emit(UpdateDownload.Progress(downloaded, total))
                            }
                        }
                    }
                }
                if (downloaded != total) throw IOException("APK 크기 불일치: $downloaded / $total")
            }
            emit(UpdateDownload.Done(file))
        } catch (e: Throwable) {
            file.delete()  // 받다 만 파일은 설치하지 않게 지움
            throw e
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun isDismissed(version: String): Boolean =
        preferencesManager.getDismissedUpdateVersion() == version

    override suspend fun dismiss(version: String) {
        preferencesManager.setDismissedUpdateVersion(version)
    }

    private fun GitHubReleaseDto.toNewerRelease(): AppRelease? {
        val version = tagName.removePrefix("v")
        if (!isNewer(version, currentVersion)) return null
        val apk = assets.firstOrNull { it.name.endsWith(".apk") } ?: return null  // APK 없는 릴리즈는 알리지 않음
        return AppRelease(
            version = version,
            notes = parseNotes(body.orEmpty()),
            apkUrl = apk.browserDownloadUrl,
            apkSize = apk.size
        )
    }
}

/** 숫자 버전 비교, 못 읽는 태그는 새 버전으로 보지 않음 */
internal fun isNewer(candidate: String, current: String): Boolean {
    val a = candidate.split(".").map { it.toIntOrNull() ?: return false }
    val b = current.split(".").map { it.toIntOrNull() ?: return false }
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (diff != 0) return diff > 0
    }
    return false
}

/** "변경" 제목 아래 목록, 없으면 첫 제목 전 문단 */
internal fun parseNotes(body: String): List<String> {
    val lines = body.lines().map { it.trim() }
    val heading = lines.indexOfFirst { it.startsWith("#") && "변경" in it }
    val section = if (heading >= 0) {
        lines.drop(heading + 1).takeWhile { !it.startsWith("#") }.filter { BULLET_PREFIX.containsMatchIn(it) }
    } else {
        lines.takeWhile { !it.startsWith("#") }
    }
    return section
        .map { it.replace(BULLET_PREFIX, "").replace(MARKDOWN_LINK, "$1").trim() }
        .filter { it.isNotEmpty() }
}
