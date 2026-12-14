package com.er.forever.data.repository

import android.content.Context
import android.net.Uri
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.DiaryDao
import com.er.forever.core.database.entity.DiaryCommentEntity
import com.er.forever.core.database.entity.DiaryEntity
import com.er.forever.core.database.entity.DiaryReactionEntity
import com.er.forever.core.database.entity.UserEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.PocketBaseSseClient
import com.er.forever.core.network.dto.CreateDiaryCommentRequest
import com.er.forever.core.network.dto.CreateDiaryReactionRequest
import com.er.forever.core.network.dto.CreateDiaryRequest
import com.er.forever.core.network.dto.UpdateDiaryRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.util.ImageUploadUtils
import com.er.forever.core.util.MotionPhotoUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class DiaryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val sseClient: PocketBaseSseClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val diaryDao: DiaryDao,
    private val json: Json
) {
    val diariesFlow: Flow<List<DiaryEntity>> = diaryDao.observeDiaries()
    val commentsFlow: Flow<List<DiaryCommentEntity>> = diaryDao.observeComments()
    val reactionsFlow: Flow<List<DiaryReactionEntity>> = diaryDao.observeReactions()
    val selfUserFlow: Flow<UserEntity?> = coupleDao.observeSelfUser()
    val partnerUserFlow: Flow<UserEntity?> = coupleDao.observePartnerUser()
    val realtimeEvents = sseClient.events

    fun startRealtime() {
        sseClient.connect(listOf("diaries", "diary_comments", "diary_reactions"))
    }

    fun stopRealtime() {
        sseClient.disconnect()
    }

    suspend fun refreshDiaries(): Result<Unit> = runCatching {
        coroutineScope {
            val diariesDef = async { api.listDiaries() }
            val commentsDef = async { api.listDiaryComments() }
            val reactionsDef = async { api.listDiaryReactions() }

            val diaries = diariesDef.await().items.map { dto ->
                val imgs = dto.images.orEmpty()
                DiaryEntity(
                    id = dto.id,
                    couple = dto.couple,
                    author = dto.author,
                    content = dto.content,
                    mood = dto.mood,
                    weather = dto.weather,
                    imagesJson = json.encodeToString(ListSerializer(String.serializer()), imgs),
                    visibility = dto.visibility.ifBlank { "couple" },
                    diaryDate = dto.diaryDate.ifBlank { dto.created.take(10) },
                    pin = dto.pin,
                    created = dto.created
                )
            }

            val comments = commentsDef.await().items.map { dto ->
                DiaryCommentEntity(
                    id = dto.id,
                    couple = dto.couple,
                    diary = dto.diary,
                    author = dto.author,
                    content = dto.content,
                    imagesJson = json.encodeToString(
                        ListSerializer(String.serializer()),
                        dto.images.orEmpty()
                    ),
                    created = dto.created
                )
            }

            val reactions = reactionsDef.await().items.map { dto ->
                DiaryReactionEntity(
                    id = dto.id,
                    couple = dto.couple,
                    diary = dto.diary,
                    user = dto.user,
                    emoji = dto.emoji
                )
            }

            diaryDao.replaceAll(diaries, comments, reactions)
        }
    }

    private suspend fun uploadDiaryImages(
        imageUris: List<Uri>,
        onProgress: (String) -> Unit
    ): List<String> {
        val uploadedUrls = mutableListOf<String>()
        imageUris.forEachIndexed { index, uri ->
            onProgress("正在上传第 ${index + 1}/${imageUris.size} 张图片...")
            val prepared = withContext(Dispatchers.IO) {
                ImageUploadUtils.prepareMediaForUpload(context, uri)
            }
            val sign = api.signUpload(UploadSignRequest(ext = "jpg"))
            withContext(Dispatchers.IO) {
                ImageUploadUtils.uploadBytesToPresignedUrl(
                    plainClient = plainOkHttpClient,
                    uploadUrl = sign.uploadUrl,
                    bytes = prepared.coverBytes,
                    contentType = sign.contentType
                )
            }
            var finalUrl = sign.publicUrl
            val liveBytes = prepared.liveVideoBytes
            if (liveBytes != null) {
                val liveUrl = runCatching {
                    onProgress("正在上传第 ${index + 1}/${imageUris.size} 张实况视频...")
                    val videoSign = api.signUpload(UploadSignRequest(ext = "mp4"))
                    withContext(Dispatchers.IO) {
                        ImageUploadUtils.uploadBytesToPresignedUrl(
                            plainClient = plainOkHttpClient,
                            uploadUrl = videoSign.uploadUrl,
                            bytes = liveBytes,
                            contentType = videoSign.contentType
                        )
                    }
                    MotionPhotoUtils.buildLiveImageUrl(sign.publicUrl, videoSign.publicUrl)
                }.getOrNull()
                if (!liveUrl.isNullOrBlank()) {
                    finalUrl = liveUrl
                }
            }
            uploadedUrls.add(finalUrl)
        }
        return uploadedUrls
    }

    suspend fun publishDiary(
        content: String,
        mood: String,
        weather: String,
        imageUris: List<Uri>,
        visibility: String,
        diaryDate: String = LocalDate.now().toString(),
        pinId: String = "",
        onProgress: (String) -> Unit
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val uploadedUrls = uploadDiaryImages(imageUris, onProgress)

        onProgress("正在保存日记...")
        val created = api.createDiary(
            CreateDiaryRequest(
                couple = coupleId,
                author = session.userId,
                content = content.trim(),
                mood = mood.trim(),
                weather = weather.trim(),
                images = uploadedUrls,
                visibility = visibility,
                diaryDate = diaryDate,
                pin = pinId
            )
        )
        diaryDao.insertDiaries(
            listOf(
                DiaryEntity(
                    id = created.id,
                    couple = created.couple,
                    author = created.author,
                    content = created.content,
                    mood = created.mood,
                    weather = created.weather,
                    imagesJson = json.encodeToString(
                        ListSerializer(String.serializer()),
                        created.images.orEmpty()
                    ),
                    visibility = created.visibility.ifBlank { visibility },
                    diaryDate = created.diaryDate.ifBlank { diaryDate },
                    pin = created.pin,
                    created = created.created
                )
            )
        )
    }

    suspend fun updateDiary(
        id: String,
        content: String,
        mood: String,
        weather: String,
        existingImages: List<String>,
        newImageUris: List<Uri>,
        visibility: String,
        diaryDate: String,
        pinId: String = "",
        onProgress: (String) -> Unit
    ): Result<Unit> = runCatching {
        val uploadedUrls = uploadDiaryImages(newImageUris, onProgress)
        val mergedImages = (existingImages + uploadedUrls).distinct()

        onProgress("正在保存修改...")
        val updated = api.updateDiary(
            id = id,
            body = UpdateDiaryRequest(
                content = content.trim(),
                mood = mood.trim(),
                weather = weather.trim(),
                images = mergedImages,
                visibility = visibility,
                diaryDate = diaryDate,
                pin = pinId
            )
        )
        diaryDao.insertDiaries(
            listOf(
                DiaryEntity(
                    id = updated.id,
                    couple = updated.couple,
                    author = updated.author,
                    content = updated.content,
                    mood = updated.mood,
                    weather = updated.weather,
                    imagesJson = json.encodeToString(
                        ListSerializer(String.serializer()),
                        updated.images ?: mergedImages
                    ),
                    visibility = updated.visibility.ifBlank { visibility },
                    diaryDate = updated.diaryDate.ifBlank { diaryDate },
                    pin = updated.pin,
                    created = updated.created
                )
            )
        )
    }

    suspend fun deleteDiary(id: String): Result<Unit> = runCatching {
        val res = api.deleteDiary(id)
        if (!res.isSuccessful) {
            throw IllegalStateException("删除日记失败（${res.code()}）")
        }
        diaryDao.deleteDiaryById(id)
    }

    suspend fun addComment(
        diaryId: String,
        content: String,
        imageUris: List<Uri> = emptyList()
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val uploadedUrls = if (imageUris.isNotEmpty()) {
            uploadDiaryImages(imageUris.take(3)) {}
        } else {
            emptyList()
        }
        val created = api.createDiaryComment(
            CreateDiaryCommentRequest(
                couple = coupleId,
                diary = diaryId,
                author = session.userId,
                content = content.trim(),
                images = uploadedUrls
            )
        )
        diaryDao.insertComments(
            listOf(
                DiaryCommentEntity(
                    id = created.id,
                    couple = created.couple,
                    diary = created.diary,
                    author = created.author,
                    content = created.content,
                    imagesJson = json.encodeToString(
                        ListSerializer(String.serializer()),
                        created.images ?: uploadedUrls
                    ),
                    created = created.created
                )
            )
        )
    }

    suspend fun deleteComment(commentId: String): Result<Unit> = runCatching {
        val res = api.deleteDiaryComment(commentId)
        if (!res.isSuccessful) {
            throw IllegalStateException("删除评论失败（${res.code()}）")
        }
        diaryDao.deleteCommentById(commentId)
    }

    suspend fun toggleReaction(diaryId: String, emoji: String): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val existing = diaryDao.observeReactions().first().firstOrNull {
            it.diary == diaryId && it.user == session.userId && it.emoji == emoji
        }
        if (existing != null) {
            val res = api.deleteDiaryReaction(existing.id)
            if (!res.isSuccessful) {
                throw IllegalStateException("取消回应失败（${res.code()}）")
            }
            diaryDao.deleteReactionById(existing.id)
        } else {
            val created = api.createDiaryReaction(
                CreateDiaryReactionRequest(
                    couple = coupleId,
                    diary = diaryId,
                    user = session.userId,
                    emoji = emoji
                )
            )
            diaryDao.insertReactions(
                listOf(
                    DiaryReactionEntity(
                        id = created.id,
                        couple = created.couple,
                        diary = created.diary,
                        user = created.user,
                        emoji = created.emoji
                    )
                )
            )
        }
    }

    fun decodeImages(imagesJson: String): List<String> {
        if (imagesJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), imagesJson)
        }.getOrDefault(emptyList())
    }

    private suspend fun resolveCoupleId(): String {
        val sessionCouple = sessionManager.sessionFlow.first().coupleId
        if (sessionCouple.isNotBlank()) return sessionCouple
        return coupleDao.observeCouple().first()?.id
            ?: throw IllegalStateException("尚未完成伴侣绑定")
    }
}
