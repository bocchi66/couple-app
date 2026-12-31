package com.er.forever.feature.diary

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.core.util.AvatarUtils
import com.er.forever.core.util.DateCalculator
import com.er.forever.data.repository.AuthRepository
import com.er.forever.data.repository.BucketRepository
import com.er.forever.data.repository.DiaryRepository
import com.er.forever.data.repository.PinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class DiaryFilter(val label: String) {
    ALL("全部"),
    COUPLE("共享"),
    PRIVATE("仅自己")
}

data class DiaryCommentUi(
    val id: String,
    val authorName: String,
    val isMine: Boolean,
    val content: String,
    val images: List<String> = emptyList(),
    val replyToName: String = ""
)

data class DiaryReactionUi(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean
)

data class PinSummary(
    val id: String,
    val name: String,
    val city: String
)

data class DiaryFeedItem(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarUrl: String?,
    val isMine: Boolean,
    val content: String,
    val mood: String,
    val weather: String,
    val images: List<String>,
    val isPrivate: Boolean,
    val pinned: Boolean = false,
    val voiceUrl: String = "",
    val voiceDuration: Int = 0,
    val diaryDate: String,
    val created: String = "",
    val pinId: String = "",
    val pinName: String? = null,
    val pinCity: String? = null,
    val comments: List<DiaryCommentUi>,
    val reactions: List<DiaryReactionUi>
)

enum class AlbumPhotoSource(val label: String) {
    DIARY("日记"),
    PIN("足迹"),
    BUCKET("清单")
}

data class AlbumPhotoItem(
    val url: String,
    val date: String,
    val caption: String,
    val sourceType: AlbumPhotoSource = AlbumPhotoSource.DIARY,
    val sourceLabel: String = "日记照片",
    val sourceId: String = ""
)

data class AlbumMonthGroup(
    val monthLabel: String,
    val photos: List<AlbumPhotoItem>
)

data class DiaryUiState(
    val filter: DiaryFilter = DiaryFilter.ALL,
    val searchQuery: String = "",
    val items: List<DiaryFeedItem> = emptyList(),
    val albumGroups: List<AlbumMonthGroup> = emptyList(),
    val availablePins: List<PinSummary> = emptyList(),
    val diaryMoodTags: List<String> = PersonalizationDefaults.DEFAULT_DIARY_MOOD_TAGS,
    val diaryWeatherTags: List<String> = PersonalizationDefaults.DEFAULT_DIARY_WEATHER_TAGS,
    val isRefreshing: Boolean = false,
    val isPublishing: Boolean = false,
    val isSubmittingComment: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class DiaryControlState(
    val filter: DiaryFilter = DiaryFilter.ALL,
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isPublishing: Boolean = false,
    val isSubmittingComment: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class DiaryUserLookup(
    val selfId: String,
    val selfName: String,
    val selfAvatarUrl: String?,
    val partnerName: String,
    val partnerAvatarUrl: String?
)

@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val diaryRepository: DiaryRepository,
    private val pinRepository: PinRepository,
    private val bucketRepository: BucketRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val controlState = MutableStateFlow(DiaryControlState())

    private val userLookupFlow = combine(
        authRepository.sessionFlow,
        diaryRepository.selfUserFlow,
        diaryRepository.partnerUserFlow
    ) { session, selfUser, partnerUser ->
        DiaryUserLookup(
            selfId = session.userId,
            selfName = selfUser?.nickname?.ifBlank { session.nickname } ?: session.nickname.ifBlank { "我" },
            selfAvatarUrl = AvatarUtils.buildAvatarUrl(
                baseUrl = session.baseUrl,
                userId = selfUser?.id ?: session.userId,
                avatar = selfUser?.avatar.orEmpty(),
                avatarKey = selfUser?.avatarKey.orEmpty()
            ),
            partnerName = partnerUser?.nickname?.ifBlank { "TA" } ?: "TA",
            partnerAvatarUrl = AvatarUtils.buildAvatarUrl(
                baseUrl = session.baseUrl,
                userId = partnerUser?.id.orEmpty(),
                avatar = partnerUser?.avatar.orEmpty(),
                avatarKey = partnerUser?.avatarKey.orEmpty()
            )
        )
    }

    private val mediaLocationsFlow = combine(
        pinRepository.pinsFlow,
        bucketRepository.itemsFlow
    ) { pins, buckets -> pins to buckets }

    private val rawDataFlow = combine(
        userLookupFlow,
        diaryRepository.diariesFlow,
        diaryRepository.commentsFlow,
        diaryRepository.reactionsFlow,
        mediaLocationsFlow
    ) { lookup, diaries, comments, reactions, (pins, buckets) ->
        val commentsByDiary = comments.groupBy { it.diary }
        val reactionsByDiary = reactions.groupBy { it.diary }
        val pinsById = pins.associateBy { it.id }
        val availablePins = pins.map { PinSummary(id = it.id, name = it.name, city = it.city) }

        val feedItems = diaries.map { entity ->
            val isMine = entity.author == lookup.selfId
            val authorName = if (isMine) lookup.selfName else lookup.partnerName
            val authorAvatar = if (isMine) lookup.selfAvatarUrl else lookup.partnerAvatarUrl

            val itemComments = commentsByDiary[entity.id].orEmpty().map { c ->
                val cMine = c.author == lookup.selfId
                DiaryCommentUi(
                    id = c.id,
                    authorName = if (cMine) lookup.selfName else lookup.partnerName,
                    isMine = cMine,
                    content = c.content,
                    images = diaryRepository.decodeImages(c.imagesJson),
                    replyToName = c.replyToName
                )
            }

            val itemReactions = reactionsByDiary[entity.id].orEmpty()
                .groupBy { it.emoji }
                .map { (emoji, list) ->
                    DiaryReactionUi(
                        emoji = emoji,
                        count = list.size,
                        reactedByMe = list.any { it.user == lookup.selfId }
                    )
                }

            val linkedPin = if (entity.pin.isNotBlank()) pinsById[entity.pin] else null

            DiaryFeedItem(
                id = entity.id,
                authorId = entity.author,
                authorName = authorName,
                authorAvatarUrl = authorAvatar,
                isMine = isMine,
                content = entity.content,
                mood = entity.mood,
                weather = entity.weather,
                images = diaryRepository.decodeImages(entity.imagesJson),
                isPrivate = entity.visibility == "private",
                pinned = entity.pinned,
                voiceUrl = entity.voiceUrl,
                voiceDuration = entity.voiceDuration,
                diaryDate = entity.diaryDate,
                created = entity.created,
                pinId = entity.pin,
                pinName = linkedPin?.name,
                pinCity = linkedPin?.city,
                comments = itemComments,
                reactions = itemReactions
            )
        }

        val diaryPhotos = feedItems.flatMap { item ->
            item.images.map { url ->
                AlbumPhotoItem(
                    url = url,
                    date = item.diaryDate,
                    caption = item.content,
                    sourceType = AlbumPhotoSource.DIARY,
                    sourceLabel = if (item.mood.isNotBlank()) "日记 · ${item.mood}" else "日记照片",
                    sourceId = item.id
                )
            }
        }

        val pinPhotos = pins.flatMap { pin ->
            val pinDate = pin.visitedAt.ifBlank { DateCalculator.formatUtcToLocalDate(pin.created) }
            val placeTitle = if (pin.city.isNotBlank()) "${pin.name} · ${pin.city}" else pin.name
            pinRepository.decodeImages(pin.imagesJson).map { url ->
                AlbumPhotoItem(
                    url = url,
                    date = pinDate,
                    caption = pin.review.ifBlank { placeTitle },
                    sourceType = AlbumPhotoSource.PIN,
                    sourceLabel = "足迹 · $placeTitle",
                    sourceId = pin.id
                )
            }
        }

        val bucketPhotos = buckets
            .filter { it.done }
            .flatMap { bucket ->
                val bDate = bucket.doneAt.ifBlank { DateCalculator.formatUtcToLocalDate(bucket.updated.ifBlank { bucket.created }) }
                val icon = bucket.icon.ifBlank { "🎯" }
                bucketRepository.decodeImages(bucket.imagesJson).map { url ->
                    AlbumPhotoItem(
                        url = url,
                        date = bDate,
                        caption = bucket.doneNote.ifBlank { "$icon ${bucket.title}" },
                        sourceType = AlbumPhotoSource.BUCKET,
                        sourceLabel = "清单 · ${bucket.title}",
                        sourceId = bucket.id
                    )
                }
            }

        val albumPhotos = (diaryPhotos + pinPhotos + bucketPhotos)
            .sortedByDescending { it.date }

        val albumGroups = albumPhotos
            .groupBy { photo ->
                if (photo.date.length >= 7) {
                    "${photo.date.substring(0, 4)}年${photo.date.substring(5, 7)}月"
                } else {
                    "其他时光"
                }
            }
            .map { (monthLabel, photos) ->
                AlbumMonthGroup(monthLabel = monthLabel, photos = photos)
            }

        Triple(feedItems, albumGroups, availablePins)
    }

    val uiState: StateFlow<DiaryUiState> = combine(
        rawDataFlow,
        authRepository.coupleFlow,
        controlState
    ) { (allItems, albumGroups, availablePins), couple, ctrl ->
        val diaryMoodTags = PersonalizationDefaults.decodeStringTags(
            couple?.diaryMoodTagsJson.orEmpty(),
            PersonalizationDefaults.DEFAULT_DIARY_MOOD_TAGS
        )
        val diaryWeatherTags = PersonalizationDefaults.decodeStringTags(
            couple?.diaryWeatherTagsJson.orEmpty(),
            PersonalizationDefaults.DEFAULT_DIARY_WEATHER_TAGS
        )
        val byVisibility = when (ctrl.filter) {
            DiaryFilter.ALL -> allItems
            DiaryFilter.COUPLE -> allItems.filter { !it.isPrivate }
            DiaryFilter.PRIVATE -> allItems.filter { it.isPrivate }
        }
        val query = ctrl.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            byVisibility
        } else {
            byVisibility.filter { item ->
                item.content.contains(query, ignoreCase = true) ||
                    item.diaryDate.contains(query, ignoreCase = true) ||
                    item.mood.contains(query, ignoreCase = true) ||
                    item.weather.contains(query, ignoreCase = true) ||
                    item.authorName.contains(query, ignoreCase = true) ||
                    item.pinName?.contains(query, ignoreCase = true) == true ||
                    item.pinCity?.contains(query, ignoreCase = true) == true ||
                    item.comments.any { it.content.contains(query, ignoreCase = true) }
            }
        }
        DiaryUiState(
            filter = ctrl.filter,
            searchQuery = ctrl.searchQuery,
            items = filtered,
            albumGroups = albumGroups,
            availablePins = availablePins,
            diaryMoodTags = diaryMoodTags,
            diaryWeatherTags = diaryWeatherTags,
            isRefreshing = ctrl.isRefreshing,
            isPublishing = ctrl.isPublishing,
            isSubmittingComment = ctrl.isSubmittingComment,
            uploadProgressText = ctrl.uploadProgressText,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            diaryRepository.realtimeEvents
                .debounce(400)
                .collect {
                    diaryRepository.refreshDiaries()
                }
        }
    }

    fun startRealtime() {
        diaryRepository.startRealtime()
    }

    fun stopRealtime() {
        diaryRepository.stopRealtime()
    }

    fun setFilter(filter: DiaryFilter) {
        controlState.update { it.copy(filter = filter) }
    }

    fun updateSearchQuery(query: String) {
        controlState.update { it.copy(searchQuery = query) }
    }

    fun refresh() {
        viewModelScope.launch {
            controlState.update { it.copy(isRefreshing = true, errorMessage = null) }
            diaryRepository.refreshDiaries()
                .onSuccess {
                    controlState.update { it.copy(isRefreshing = false) }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun publishDiary(
        content: String,
        mood: String,
        weather: String,
        imageUris: List<Uri>,
        isPrivate: Boolean,
        diaryDate: String,
        pinId: String = "",
        pinned: Boolean = false,
        voiceFile: File? = null,
        voiceDuration: Int = 0,
        onDone: (String) -> Unit
    ) {
        if (content.isBlank() && imageUris.isEmpty() && voiceFile == null) {
            controlState.update { it.copy(errorMessage = "写点文字、选张照片或录段语音吧") }
            return
        }

        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isPublishing = true,
                    uploadProgressText = "准备发布...",
                    errorMessage = null,
                    message = null
                )
            }
            diaryRepository.publishDiary(
                content = content,
                mood = mood,
                weather = weather,
                imageUris = imageUris,
                visibility = if (isPrivate) "private" else "couple",
                diaryDate = diaryDate,
                pinId = pinId,
                pinned = pinned,
                voiceFile = voiceFile,
                voiceDuration = voiceDuration,
                onProgress = { progress ->
                    controlState.update { it.copy(uploadProgressText = progress) }
                }
            ).onSuccess { createdId ->
                controlState.update {
                    it.copy(
                        isPublishing = false,
                        uploadProgressText = null,
                        message = "日记已发布"
                    )
                }
                onDone(createdId)
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isPublishing = false,
                        uploadProgressText = null,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun updateDiary(
        id: String,
        content: String,
        mood: String,
        weather: String,
        existingImages: List<String>,
        newImageUris: List<Uri>,
        isPrivate: Boolean,
        diaryDate: String,
        pinId: String = "",
        pinned: Boolean = false,
        existingVoiceUrl: String = "",
        existingVoiceDuration: Int = 0,
        newVoiceFile: File? = null,
        newVoiceDuration: Int = 0,
        onDone: () -> Unit
    ) {
        if (content.isBlank() &&
            existingImages.isEmpty() &&
            newImageUris.isEmpty() &&
            existingVoiceUrl.isBlank() &&
            newVoiceFile == null
        ) {
            controlState.update { it.copy(errorMessage = "写点文字、选张照片或录段语音吧") }
            return
        }

        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isPublishing = true,
                    uploadProgressText = "准备保存修改...",
                    errorMessage = null,
                    message = null
                )
            }
            diaryRepository.updateDiary(
                id = id,
                content = content,
                mood = mood,
                weather = weather,
                existingImages = existingImages,
                newImageUris = newImageUris,
                visibility = if (isPrivate) "private" else "couple",
                diaryDate = diaryDate,
                pinId = pinId,
                pinned = pinned,
                existingVoiceUrl = existingVoiceUrl,
                existingVoiceDuration = existingVoiceDuration,
                newVoiceFile = newVoiceFile,
                newVoiceDuration = newVoiceDuration,
                onProgress = { progress ->
                    controlState.update { it.copy(uploadProgressText = progress) }
                }
            ).onSuccess {
                controlState.update {
                    it.copy(
                        isPublishing = false,
                        uploadProgressText = null,
                        message = "日记已更新"
                    )
                }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isPublishing = false,
                        uploadProgressText = null,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun deleteDiary(id: String) {
        viewModelScope.launch {
            diaryRepository.deleteDiary(id)
                .onSuccess {
                    controlState.update { it.copy(message = "日记已删除") }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun addComment(
        diaryId: String,
        content: String,
        imageUris: List<Uri> = emptyList(),
        replyToName: String = "",
        onDone: () -> Unit
    ) {
        if (controlState.value.isSubmittingComment) return
        if (content.isBlank() && imageUris.isEmpty()) return
        controlState.update { it.copy(isSubmittingComment = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                diaryRepository.addComment(diaryId, content, imageUris, replyToName)
                    .onSuccess { onDone() }
                    .onFailure { throwable ->
                        controlState.update {
                            it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                        }
                    }
            } finally {
                controlState.update { it.copy(isSubmittingComment = false) }
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            diaryRepository.deleteComment(commentId)
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun toggleReaction(diaryId: String, emoji: String) {
        viewModelScope.launch {
            diaryRepository.toggleReaction(diaryId, emoji)
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun clearMessage() {
        controlState.update { it.copy(message = null, errorMessage = null) }
    }
}
