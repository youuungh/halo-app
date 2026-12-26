package com.ninezero.halo.feature.feed.data.repository

import android.content.Context
import androidx.core.net.toUri
import com.ninezero.halo.core.database.dao.PendingCommentDao
import com.ninezero.halo.core.database.entity.PendingCommentEntity
import com.ninezero.halo.core.database.entity.UploadStatus
import com.ninezero.halo.core.media.MediaCopyStore
import com.ninezero.halo.core.media.MediaUtils
import com.ninezero.halo.feature.feed.data.mapper.toComment
import com.ninezero.halo.feature.feed.data.worker.CommentUploadWorker
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.repository.PendingCommentRepository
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
class PendingCommentRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val pendingCommentDao: PendingCommentDao,
    private val mediaCopyStore: MediaCopyStore
) : PendingCommentRepository {

    override suspend fun addPendingComment(
        postId: Int,
        content: String,
        parentCommentId: Int?,
        authorId: Int,
        authorUsername: String,
        authorDisplayName: String?,
        authorAvatarUrl: String?,
        mediaUris: List<String>?
    ): Long {
        val initialEntity = PendingCommentEntity(
            clientRequestId = UUID.randomUUID().toString(),
            postId = postId,
            content = content,
            parentCommentId = parentCommentId,
            authorId = authorId,
            authorUsername = authorUsername,
            authorDisplayName = authorDisplayName,
            authorAvatarUrl = authorAvatarUrl,
            mediaUris = null,  // 저장한 뒤 id로 사본을 만들어 채움
            status = UploadStatus.PENDING
        )
        val id = pendingCommentDao.insert(initialEntity)

        try {
            // 원본 접근 권한이 사라져도 쓸 수 있는 사본
            val copied = if (mediaUris.isNullOrEmpty()) {
                emptyList()
            } else {
                mediaCopyStore.copyForOwner(
                    sourceUris = mediaUris.map { it.toUri() },
                    ownerType = MediaCopyStore.OwnerType.PENDING_COMMENT,
                    ownerId = id
                )
            }
            if (copied.size != mediaUris.orEmpty().size) throw IOException("게시 미디어 복사 실패")
            val mediaDimensions = copied.map { uri ->
                val isVideo = MediaUtils.resolveMimeType(context, uri).startsWith("video/")
                val [w, h] = if (isVideo) {
                    MediaUtils.getVideoDimensions(context, uri)
                } else {
                    MediaUtils.getImageDimensions(context, uri)
                }
                if (w != null && h != null) "${w}x${h}" else null
            }

            // 워커가 읽을 수 있게 시작하기 전에 저장
            if (copied.isNotEmpty()) {
                pendingCommentDao.update(
                    initialEntity.copy(
                        id = id,
                        mediaUris = Json.encodeToString(copied.map { it.toString() }),
                        mediaDimensions = Json.encodeToString(mediaDimensions)
                    )
                )
            }
        } catch (e: Exception) {
            // 실패하면 대기 기록과 사본 삭제
            withContext(NonCancellable) {
                pendingCommentDao.deleteById(id)
                mediaCopyStore.cleanupOwner(MediaCopyStore.OwnerType.PENDING_COMMENT, id)
            }
            throw e
        }

        val workerId = CommentUploadWorker.enqueue(context, id)
        pendingCommentDao.updateStatusWithWorkerId(id, UploadStatus.UPLOADING, workerId)

        return id
    }

    override fun getPendingCommentsByPostId(postId: Int): Flow<List<Comment>> {
        return pendingCommentDao.getByPostId(postId).map { entities ->
            entities.map { it.toComment() }
        }
    }

    override fun getPendingCommentsByParentId(parentCommentId: Int): Flow<List<Comment>> {
        return pendingCommentDao.getByParentCommentId(parentCommentId).map { entities ->
            entities.map { it.toComment() }
        }
    }
}
