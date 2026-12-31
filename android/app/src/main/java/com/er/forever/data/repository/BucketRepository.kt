package com.er.forever.data.repository

import android.content.Context
import android.net.Uri
import com.er.forever.core.database.dao.BucketDao
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.entity.BucketItemEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.PocketBaseSseClient
import com.er.forever.core.network.dto.BucketItemDto
import com.er.forever.core.network.dto.CompleteBucketItemRequest
import com.er.forever.core.network.dto.CreateBucketItemRequest
import com.er.forever.core.network.dto.UpdateBucketItemRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.util.ImageUploadUtils
import com.er.forever.core.util.MotionPhotoUtils
import com.er.forever.feature.bucket.BucketTemplate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class BucketRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val sseClient: PocketBaseSseClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val bucketDao: BucketDao,
    private val json: Json
) {
    val itemsFlow: Flow<List<BucketItemEntity>> = bucketDao.observeBucketItems()
    val realtimeEvents = sseClient.events.filter { it.topic == "bucket_items" }

    suspend fun refresh(): Result<Unit> = runCatching {
        val items = api.listBucketItems().items.map { it.toEntity() }
        bucketDao.replaceAll(items)
    }

    suspend fun createItem(
        title: String,
        description: String,
        category: String,
        icon: String
    ): Result<BucketItemEntity> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val created = api.createBucketItem(
            CreateBucketItemRequest(
                couple = coupleId,
                title = title.trim(),
                description = description.trim(),
                category = category,
                icon = icon.ifBlank { "💕" },
                done = false,
                images = emptyList(),
                createdBy = session.userId
            )
        )
        val entity = created.toEntity()
        bucketDao.insertItems(listOf(entity))
        entity
    }

    suspend fun createBatch(templates: List<BucketTemplate>): Result<Int> = runCatching {
        if (templates.isEmpty()) return@runCatching 0
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val inserted = mutableListOf<BucketItemEntity>()
        templates.forEach { tpl ->
            val created = api.createBucketItem(
                CreateBucketItemRequest(
                    couple = coupleId,
                    title = tpl.title.trim(),
                    description = tpl.description.trim(),
                    category = tpl.category.key,
                    icon = tpl.icon,
                    done = false,
                    images = emptyList(),
                    createdBy = session.userId
                )
            )
            inserted.add(created.toEntity())
        }
        if (inserted.isNotEmpty()) {
            bucketDao.insertItems(inserted)
        }
        inserted.size
    }

    suspend fun updateItem(
        id: String,
        title: String,
        description: String,
        category: String,
        icon: String
    ): Result<Unit> = runCatching {
        val updated = api.updateBucketItem(
            id = id,
            body = UpdateBucketItemRequest(
                title = title.trim(),
                description = description.trim(),
                category = category,
                icon = icon.ifBlank { "💕" }
            )
        )
        bucketDao.insertItems(listOf(updated.toEntity()))
    }

    suspend fun completeItem(
        id: String,
        doneAt: String,
        doneNote: String,
        existingImages: List<String>,
        newImageUris: List<Uri>,
        onProgress: (String) -> Unit
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val uploadedUrls = uploadImages(newImageUris.take(3), onProgress)
        val mergedImages = (existingImages + uploadedUrls).distinct().take(3)
        onProgress("正在记录成就...")
        val updated = api.completeBucketItem(
            id = id,
            body = CompleteBucketItemRequest(
                done = true,
                doneAt = doneAt.trim(),
                doneNote = doneNote.trim(),
                doneBy = session.userId,
                images = mergedImages
            )
        )
        bucketDao.insertItems(listOf(updated.toEntity()))
    }

    suspend fun reopenItem(id: String): Result<Unit> = runCatching {
        val updated = api.completeBucketItem(
            id = id,
            body = CompleteBucketItemRequest(
                done = false,
                doneAt = "",
                doneNote = "",
                doneBy = "",
                images = emptyList()
            )
        )
        bucketDao.insertItems(listOf(updated.toEntity()))
    }

    suspend fun deleteItem(id: String): Result<Unit> = runCatching {
        val res = api.deleteBucketItem(id)
        if (!res.isSuccessful) {
            throw IllegalStateException("删除清单目标失败（${res.code()}）")
        }
        bucketDao.deleteItemById(id)
    }

    fun decodeImages(imagesJson: String): List<String> {
        if (imagesJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), imagesJson)
        }.getOrDefault(emptyList())
    }

    private suspend fun uploadImages(
        imageUris: List<Uri>,
        onProgress: (String) -> Unit
    ): List<String> {
        val uploaded = mutableListOf<String>()
        imageUris.forEachIndexed { index, uri ->
            onProgress("正在上传第 ${index + 1}/${imageUris.size} 张纪念照...")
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
            uploaded.add(finalUrl)
        }
        return uploaded
    }

    private fun BucketItemDto.toEntity(): BucketItemEntity = BucketItemEntity(
        id = id,
        couple = couple,
        title = title,
        description = description,
        category = category.ifBlank { "romance" },
        icon = icon.ifBlank { "💕" },
        done = done,
        doneAt = doneAt,
        doneNote = doneNote,
        doneBy = doneBy,
        imagesJson = json.encodeToString(ListSerializer(String.serializer()), images.orEmpty()),
        createdBy = createdBy,
        created = created,
        updated = updated
    )

    private suspend fun resolveCoupleId(): String {
        val session = sessionManager.sessionFlow.first()
        if (session.coupleId.isNotBlank()) return session.coupleId
        val localCouple = coupleDao.observeCouple().first()
        if (localCouple != null && localCouple.id.isNotBlank()) return localCouple.id
        val me = api.getCoupleMe()
        val cid = me.couple?.id.orEmpty()
        if (cid.isNotBlank()) {
            sessionManager.updateCoupleId(cid)
            return cid
        }
        throw IllegalStateException("请先完成伴侣配对")
    }
}
