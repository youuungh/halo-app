package com.ninezero.halo.feature.feed.data.repository

import android.content.Context
import android.net.Uri
import com.ninezero.halo.core.database.dao.PendingPostDao
import com.ninezero.halo.core.database.entity.PendingPostEntity
import com.ninezero.halo.core.database.entity.UploadStatus
import com.ninezero.halo.core.media.MediaCopyStore
import com.ninezero.halo.core.media.MediaUtils
import com.ninezero.halo.feature.feed.data.mapper.isVideoMediaUrl
import com.ninezero.halo.feature.feed.data.mapper.toPost
import com.ninezero.halo.feature.feed.data.worker.PostUploadWorker
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.feed.domain.model.PostType
import com.ninezero.halo.feature.feed.domain.repository.PendingPostRepository
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PendingPostRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val pendingPostDao: PendingPostDao,
    private val mediaCopyStore: MediaCopyStore
) : PendingPostRepository {

    override suspend fun addPendingPost(
        content: String,
        postType: PostType,
        mediaUris: List<Uri>?,
        authorId: Int,
        authorUsername: String,
        authorDisplayName: String?,
        authorAvatarUrl: String?,
        tagIds: List<Int>?,
        sectionTagId: Int?,
        requiredTier: SubscriptionPlanTier,
        creatorId: Int?,
        isSecret: Boolean
    ): Long {
        val tagIdsJson = tagIds?.let { Json.encodeToString(it) }

        val initialEntity = PendingPostEntity(
            clientRequestId = UUID.randomUUID().toString(),
            content = content,
            postType = postType.name,
            mediaUris = null,  // 저장한 뒤 id로 사본을 만들어 채움
            authorId = authorId,
            authorUsername = authorUsername,
            authorDisplayName = authorDisplayName,
            authorAvatarUrl = authorAvatarUrl,
            tagIds = tagIdsJson,
            sectionTagId = sectionTagId,
            requiredTier = requiredTier.name,
            creatorId = creatorId,
            isSecret = isSecret,
            status = UploadStatus.PENDING
        )
        val id = pendingPostDao.insert(initialEntity)

        try {
            // 원본 접근 권한이 사라져도 쓸 수 있는 사본
            val copied = if (mediaUris.isNullOrEmpty()) {
                emptyList()
            } else {
                mediaCopyStore.copyForOwner(
                    sourceUris = mediaUris,
                    ownerType = MediaCopyStore.OwnerType.PENDING_POST,
                    ownerId = id
                )
            }
            if (copied.size != mediaUris.orEmpty().size) throw IOException("게시 미디어 복사 실패")
            val copiedJson: String? = if (copied.isEmpty()) {
                null
            } else {
                Json.encodeToString(copied.map { it.toString() })
            }
            val dimensionsJson: String? = if (copied.isEmpty()) {
                null
            } else {
                val dimensions = copied.map { uri ->
                    val [width, height] = if (isVideoMediaUrl(uri.toString())) {
                        MediaUtils.getVideoDimensions(context, uri)
                    } else {
                        MediaUtils.getImageDimensions(context, uri)
                    }
                    listOf(width, height)
                }
                Json.encodeToString(dimensions)
            }

            // 워커가 읽을 수 있게 시작하기 전에 저장
            pendingPostDao.update(initialEntity.copy(id = id, mediaUris = copiedJson, mediaDimensions = dimensionsJson))
        } catch (e: Exception) {
            // 실패하면 대기 기록과 사본 삭제
            withContext(NonCancellable) {
                pendingPostDao.deleteById(id)
                mediaCopyStore.cleanupOwner(MediaCopyStore.OwnerType.PENDING_POST, id)
            }
            throw e
        }

        val workerId = PostUploadWorker.enqueue(context, id)
        pendingPostDao.updateStatusWithWorkerId(id, UploadStatus.UPLOADING, workerId)

        return id
    }

    override fun getPendingPostsByAuthor(authorId: Int): Flow<List<Post>> {
        return pendingPostDao.getByAuthorId(authorId).map { entities ->
            // 커뮤니티 글은 해당 탭에서만 노출
            entities.filter { it.creatorId == null }.map { it.toPost() }
        }
    }

    override fun getPendingCommunityPosts(authorId: Int, creatorId: Int): Flow<List<Post>> {
        return pendingPostDao.getByAuthorId(authorId).map { entities ->
            entities.filter { it.creatorId == creatorId }.map { it.toPost() }
        }
    }
}
