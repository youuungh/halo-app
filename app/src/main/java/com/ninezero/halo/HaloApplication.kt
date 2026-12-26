package com.ninezero.halo

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.DeDupeConcurrentRequestStrategy
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import com.kakao.sdk.common.KakaoSdk
import com.navercorp.nid.NidOAuth
import com.ninezero.halo.core.database.dao.CachedMessageDao
import com.ninezero.halo.core.database.dao.PendingChatMessageDao
import com.ninezero.halo.core.database.dao.PendingCommentDao
import com.ninezero.halo.core.database.dao.PendingPostDao
import com.ninezero.halo.core.database.dao.PostDraftDao
import com.ninezero.halo.core.di.ApplicationScope
import com.ninezero.halo.core.fcm.FcmIdStore
import com.ninezero.halo.core.fcm.FcmRegistrationRepository
import com.ninezero.halo.core.media.MediaCopyStore
import com.ninezero.halo.core.network.websocket.RealtimeSocket
import com.ninezero.halo.core.ui.components.media.VideoPlayerHolder
import com.ninezero.halo.feature.auth.data.local.TokenManager
import com.ninezero.halo.feature.auth.presentation.social.clearNaverSession
import com.ninezero.halo.feature.chat.domain.cache.ChatMessageMemoryCache
import com.ninezero.halo.feature.chat.domain.repository.ChatRepository
import com.ninezero.halo.feature.feed.domain.repository.CommentRepository
import com.ninezero.halo.feature.feed.domain.repository.PostRepository
import com.ninezero.halo.feature.notification.fcm.FcmNotificationHelper
import com.ninezero.halo.feature.profile.domain.repository.ProfileRepository
import com.ninezero.halo.feature.store.domain.repository.CartRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class HaloApplication : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var postDraftDao: PostDraftDao

    @Inject
    lateinit var pendingPostDao: PendingPostDao

    @Inject
    lateinit var pendingCommentDao: PendingCommentDao

    @Inject
    lateinit var pendingChatMessageDao: PendingChatMessageDao

    @Inject
    lateinit var cachedMessageDao: CachedMessageDao

    @Inject
    lateinit var mediaCopyStore: MediaCopyStore

    @Inject
    lateinit var realtimeSocket: RealtimeSocket

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var fcmIdStore: FcmIdStore

    @Inject
    lateinit var fcmRegistrationRepository: FcmRegistrationRepository

    @Inject
    lateinit var chatRepository: ChatRepository

    @Inject
    lateinit var postRepository: PostRepository

    @Inject
    lateinit var commentRepository: CommentRepository

    @Inject
    lateinit var profileRepository: ProfileRepository

    @Inject
    lateinit var cartRepository: CartRepository

    @Inject
    lateinit var chatMessageMemoryCache: ChatMessageMemoryCache

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Volatile
    private var fcmSynced = false  // FCM 토큰 서버 동기화 여부

    private var foregroundJob: Job? = null

    // 이미지 전용 OkHttp
    private val imageOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        if (BuildConfig.KAKAO_NATIVE_APP_KEY.isNotBlank()) {
            KakaoSdk.init(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        }

        if (BuildConfig.NAVER_CLIENT_ID.isNotBlank()) {
            NidOAuth.initialize(this, BuildConfig.NAVER_CLIENT_ID, "Halo")
        }

        FcmNotificationHelper.createNotificationChannels(this)

        // FID는 onRegistered로만 도착
        fcmIdStore.requestRegistration()

        // 실시간 WebSocket 수명 관리
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                // 포그라운드 표시를 먼저 켜야 소켓이 연결됨
                realtimeSocket.setForeground(true)
                VideoPlayerHolder.resumeFromBackground()  // 백그라운드로 멈춰둔 동영상 재개
                // 복귀 시 남은 그룹 요약 정리
                FcmNotificationHelper.pruneOrphanSummaries(this@HaloApplication)
                foregroundJob?.cancel()
                foregroundJob = applicationScope.launch {
                    // 로그인 상태 판정 전에 토큰 한 번 로드
                    tokenManager.getAccessToken()

                    launch {
                        tokenManager.loggedIn.collect { loggedIn ->
                            if (loggedIn) realtimeSocket.connect() else realtimeSocket.disconnect()
                        }
                    }

                    // 토큰이 갱신되면 소켓 재연결
                    launch {
                        tokenManager.tokenRefreshed.collect { realtimeSocket.onTokenRefreshed() }
                    }

                    // 채팅 실시간 이벤트는 채팅 화면이 없어도 캐시에 반영
                    launch { chatRepository.applyRealtimeEvents() }

                    // 등록이 느려 다른 작업과 따로 수집
                    tokenManager.loggedIn.collectLatest { loggedIn ->
                        if (!loggedIn) {
                            fcmSynced = false
                            FcmNotificationHelper.clearUserNotifications(this@HaloApplication)  // 현재 계정의 트레이 알림 정리
                            profileRepository.clearMyProfileCache()  // 다음 계정에 이전 계정 정보가 보이지 않게 캐시 비우기
                            postRepository.clearCachedPosts()
                            commentRepository.clearCachedComments()
                            chatMessageMemoryCache.clear()
                            cartRepository.resetCartCount()
                            clearNaverSession()  // 다음 네이버 로그인에서 계정을 다시 고르게
                            return@collectLatest
                        }
                        if (!fcmSynced) {
                            fcmIdStore.getFid()?.let { token ->
                                fcmRegistrationRepository.registerFid(token)
                                    .onSuccess { fcmSynced = true }
                            }
                        }
                    }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                // 작업 취소를 기다리는 동안 다시 연결되지 않게 먼저 끔
                realtimeSocket.setForeground(false)
                VideoPlayerHolder.pauseForBackground()
                foregroundJob?.cancel()  // 연결 해제보다 먼저 취소, 순서가 바뀌면 소켓이 다시 연결됨
                foregroundJob = null
                realtimeSocket.disconnect()
            }
        })

        // DB에 없는 임시 저장·업로드 사본 정리
        applicationScope.launch {
            // 워커가 사라진 대기 글·댓글 삭제
            runCatching {
                val workManager = WorkManager.getInstance(this@HaloApplication)
                pendingPostDao.getIdsWithoutWorker()
                    .filter { workManager.getWorkInfosByTagFlow("post_upload_$it").first().isEmpty() }
                    .forEach { pendingPostDao.deleteById(it) }
                pendingCommentDao.getIdsWithoutWorker()
                    .filter { workManager.getWorkInfosByTagFlow("comment_upload_$it").first().isEmpty() }
                    .forEach { pendingCommentDao.deleteById(it) }
            }.onFailure { Timber.e(it, "대기 글 정리 실패") }

            runCatching {
                val draftIds = postDraftDao.getAllIds().toSet()
                mediaCopyStore.cleanupOrphans(
                    MediaCopyStore.OwnerType.DRAFT,
                    draftIds
                )
                val pendingIds = pendingPostDao.getAllPendingPostIds().toSet()
                mediaCopyStore.cleanupOrphans(
                    MediaCopyStore.OwnerType.PENDING_POST,
                    pendingIds
                )

                val pendingCommentIds = pendingCommentDao.getAllIds().toSet()
                mediaCopyStore.cleanupOrphans(
                    MediaCopyStore.OwnerType.PENDING_COMMENT,
                    pendingCommentIds
                )

                val pendingChatIds = pendingChatMessageDao.getAllIds().toSet()
                mediaCopyStore.cleanupOrphans(
                    MediaCopyStore.OwnerType.PENDING_CHAT,
                    pendingChatIds
                )
            }.onFailure { Timber.e(it, "고아 미디어 정리 실패") }
        }

        // 30일 이상 재조회되지 않은 채팅 메시지 캐시 정리
        applicationScope.launch {
            runCatching {
                cachedMessageDao.deleteSentOlderThan(
                    System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
                )
            }.onFailure { Timber.e(it, "캐시된 메시지 정리 실패") }
        }

        Timber.d("HaloApplication 초기화 완료")
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    @OptIn(ExperimentalCoilApi::class)
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(200L * 1024 * 1024)  // 200MB
                    .build()
            }
            .components {
                // 로컬 동영상 프레임 디코딩
                add(VideoFrameDecoder.Factory())
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { imageOkHttpClient },
                        // 같은 사진을 동시에 요청하면 한 번만 받음
                        concurrentRequestStrategy = { DeDupeConcurrentRequestStrategy() }
                    )
                )
            }
            .crossfade(true)
            .build()
    }
}
