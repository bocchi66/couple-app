package com.er.forever.data.repository

import android.content.Context
import android.net.Uri
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.PinDao
import com.er.forever.core.database.entity.PinEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.PocketBaseSseClient
import com.er.forever.core.network.dto.ReportLocationRequest
import com.er.forever.core.network.dto.SavePinRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.network.dto.UserLocationDto
import com.er.forever.core.util.ImageUploadUtils
import com.er.forever.core.util.MotionPhotoUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
class PinRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val sseClient: PocketBaseSseClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val pinDao: PinDao,
    private val json: Json
) {
    val pinsFlow: Flow<List<PinEntity>> = pinDao.observePins()
    val realtimeEvents = sseClient.events

    private val _locationsFlow = MutableStateFlow<List<UserLocationDto>>(emptyList())
    val locationsFlow: StateFlow<List<UserLocationDto>> = _locationsFlow.asStateFlow()

    fun startRealtime() {
        sseClient.connect(listOf("pins", "user_locations"))
    }

    fun stopRealtime() {
        sseClient.disconnect()
    }

    suspend fun refreshLocations(): Result<Unit> = runCatching {
        _locationsFlow.value = api.listUserLocations().items
    }

    suspend fun reportLocation(
        lat: Double?,
        lng: Double?,
        city: String,
        address: String,
        sharing: Boolean
    ): Result<UserLocationDto> = runCatching {
        val dto = api.reportLocation(
            ReportLocationRequest(
                lat = lat,
                lng = lng,
                city = city,
                address = address,
                sharing = sharing
            )
        )
        val current = _locationsFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.user == dto.user }
        if (idx >= 0) {
            current[idx] = dto
        } else {
            current.add(dto)
        }
        _locationsFlow.value = current
        dto
    }

    suspend fun refreshPins(): Result<Unit> = runCatching {
        val list = api.listPins().items.map { dto ->
            PinEntity(
                id = dto.id,
                couple = dto.couple,
                author = dto.author,
                category = dto.category.ifBlank { "food" },
                poiId = dto.poiId,
                name = dto.name,
                address = dto.address,
                lat = dto.lat,
                lng = dto.lng,
                adcode = dto.adcode,
                cityCode = dto.cityCode,
                city = dto.city,
                rating = dto.rating.coerceIn(1, 5),
                review = dto.review,
                imagesJson = json.encodeToString(ListSerializer(String.serializer()), dto.images.orEmpty()),
                visitedAt = dto.visitedAt,
                created = dto.created
            )
        }
        pinDao.replaceAll(list)
    }

    suspend fun savePin(
        existingId: String?,
        existingImages: List<String>,
        newImageUris: List<Uri>,
        category: String,
        poiId: String,
        name: String,
        address: String,
        lat: Double,
        lng: Double,
        adcode: String,
        cityCode: String,
        city: String,
        rating: Int,
        review: String,
        visitedAt: String,
        onProgress: (String) -> Unit
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()

        val allImages = existingImages.toMutableList()
        newImageUris.forEachIndexed { index, uri ->
            onProgress("正在上传第 ${index + 1}/${newImageUris.size} 张合照...")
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
            allImages.add(finalUrl)
        }

        onProgress("正在保存足迹...")
        val req = SavePinRequest(
            couple = coupleId,
            author = session.userId,
            category = category,
            poiId = poiId,
            name = name.trim(),
            address = address.trim(),
            lat = lat,
            lng = lng,
            adcode = adcode,
            cityCode = cityCode,
            city = city.trim(),
            rating = rating.coerceIn(1, 5),
            review = review.trim(),
            images = allImages,
            visitedAt = visitedAt.trim()
        )
        val saved = if (existingId.isNullOrBlank()) {
            api.createPin(req)
        } else {
            api.updatePin(existingId, req)
        }

        pinDao.insertPins(
            listOf(
                PinEntity(
                    id = saved.id,
                    couple = saved.couple,
                    author = saved.author,
                    category = saved.category.ifBlank { category },
                    poiId = saved.poiId,
                    name = saved.name,
                    address = saved.address,
                    lat = saved.lat,
                    lng = saved.lng,
                    adcode = saved.adcode,
                    cityCode = saved.cityCode,
                    city = saved.city,
                    rating = saved.rating.coerceIn(1, 5),
                    review = saved.review,
                    imagesJson = json.encodeToString(ListSerializer(String.serializer()), saved.images.orEmpty()),
                    visitedAt = saved.visitedAt,
                    created = saved.created
                )
            )
        )
    }

    suspend fun deletePin(id: String): Result<Unit> = runCatching {
        val res = api.deletePin(id)
        if (!res.isSuccessful) {
            throw IllegalStateException("删除足迹失败（${res.code()}）")
        }
        pinDao.deletePinById(id)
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
