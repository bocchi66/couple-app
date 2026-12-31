package com.er.forever.feature.bucket

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.model.BucketCategoryItem
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.data.repository.AuthRepository
import com.er.forever.data.repository.BucketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BucketItemUi(
    val id: String,
    val title: String,
    val description: String,
    val categoryKey: String,
    val categoryLabel: String,
    val categoryEmoji: String,
    val icon: String,
    val done: Boolean,
    val doneAt: String,
    val doneNote: String,
    val images: List<String>,
    val created: String
)

data class BucketUiState(
    val items: List<BucketItemUi> = emptyList(),
    val filteredItems: List<BucketItemUi> = emptyList(),
    val categories: List<BucketCategoryItem> = PersonalizationDefaults.DEFAULT_BUCKET_CATEGORIES,
    val statusFilter: BucketStatusFilter = BucketStatusFilter.ALL,
    val categoryFilterKey: String? = null,
    val totalCount: Int = 0,
    val doneCount: Int = 0,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
) {
    val existingTitlesLower: Set<String>
        get() = items.map { it.title.trim().lowercase() }.toSet()
}

private data class BucketControlState(
    val statusFilter: BucketStatusFilter = BucketStatusFilter.ALL,
    val categoryFilterKey: String? = null,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class BucketViewModel @Inject constructor(
    private val bucketRepository: BucketRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val controlState = MutableStateFlow(BucketControlState())

    val uiState: StateFlow<BucketUiState> = combine(
        bucketRepository.itemsFlow,
        authRepository.coupleFlow,
        controlState
    ) { entities, couple, ctrl ->
        val categories = PersonalizationDefaults.decodeBucketCategories(couple?.bucketCategoriesJson.orEmpty())
        val allUi = entities.map { entity ->
            val resolvedCat = resolveBucketCategory(entity.category, categories)
            BucketItemUi(
                id = entity.id,
                title = entity.title,
                description = entity.description,
                categoryKey = resolvedCat.key,
                categoryLabel = resolvedCat.label,
                categoryEmoji = resolvedCat.emoji,
                icon = entity.icon.ifBlank { "💕" },
                done = entity.done,
                doneAt = entity.doneAt,
                doneNote = entity.doneNote,
                images = bucketRepository.decodeImages(entity.imagesJson),
                created = entity.created
            )
        }
        val activeFilterKey = ctrl.categoryFilterKey?.takeIf { key ->
            categories.any { it.key.equals(key, ignoreCase = true) }
        }
        val filtered = allUi.filter { item ->
            val statusOk = when (ctrl.statusFilter) {
                BucketStatusFilter.ALL -> true
                BucketStatusFilter.PENDING -> !item.done
                BucketStatusFilter.DONE -> item.done
            }
            val categoryOk = activeFilterKey == null || item.categoryKey.equals(activeFilterKey, ignoreCase = true)
            statusOk && categoryOk
        }
        BucketUiState(
            items = allUi,
            filteredItems = filtered,
            categories = categories,
            statusFilter = ctrl.statusFilter,
            categoryFilterKey = activeFilterKey,
            totalCount = allUi.size,
            doneCount = allUi.count { it.done },
            isRefreshing = ctrl.isRefreshing,
            isSaving = ctrl.isSaving,
            uploadProgressText = ctrl.uploadProgressText,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BucketUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            bucketRepository.realtimeEvents
                .debounce(400)
                .collect {
                    bucketRepository.refresh()
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            controlState.update { it.copy(isRefreshing = true, errorMessage = null) }
            bucketRepository.refresh()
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

    fun setStatusFilter(filter: BucketStatusFilter) {
        controlState.update { it.copy(statusFilter = filter) }
    }

    fun setCategoryFilter(categoryKey: String?) {
        controlState.update { it.copy(categoryFilterKey = categoryKey) }
    }

    fun saveCategories(categories: List<BucketCategoryItem>, onDone: () -> Unit) {
        val cleaned = categories
            .map { it.copy(emoji = it.emoji.ifBlank { "✨" }, label = it.label.trim()) }
            .filter { it.key.isNotBlank() && it.label.isNotBlank() }
            .distinctBy { it.key }
            .take(12)
        if (cleaned.isEmpty()) {
            controlState.update { it.copy(errorMessage = "至少保留 1 个主题分类") }
            return
        }
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            authRepository.updateCustomTags(bucketCategories = cleaned)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "主题分类已同步 ✨") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun createItem(
        title: String,
        description: String,
        categoryKey: String,
        icon: String,
        onDone: () -> Unit
    ) {
        if (title.isBlank()) {
            controlState.update { it.copy(errorMessage = "请填写清单目标标题") }
            return
        }
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            bucketRepository.createItem(
                title = title,
                description = description,
                category = categoryKey,
                icon = icon
            ).onSuccess {
                controlState.update { it.copy(isSaving = false, message = "已加入恋爱清单 ✨") }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                }
            }
        }
    }

    fun importTemplates(templates: List<BucketTemplate>, onDone: () -> Unit) {
        if (templates.isEmpty()) return
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isSaving = true,
                    uploadProgressText = "正在批量加入 ${templates.size} 项目标...",
                    errorMessage = null,
                    message = null
                )
            }
            bucketRepository.createBatch(templates)
                .onSuccess { count ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            uploadProgressText = null,
                            message = "已成功加入 $count 项恋爱清单 ✨"
                        )
                    }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            uploadProgressText = null,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun updateItem(
        id: String,
        title: String,
        description: String,
        categoryKey: String,
        icon: String,
        onDone: () -> Unit
    ) {
        if (title.isBlank()) {
            controlState.update { it.copy(errorMessage = "请填写清单目标标题") }
            return
        }
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            bucketRepository.updateItem(
                id = id,
                title = title,
                description = description,
                category = categoryKey,
                icon = icon
            ).onSuccess {
                controlState.update { it.copy(isSaving = false, message = "清单目标已更新") }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                }
            }
        }
    }

    fun completeItem(
        id: String,
        doneAt: String,
        doneNote: String,
        existingImages: List<String>,
        newImageUris: List<Uri>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isSaving = true,
                    uploadProgressText = "准备上传纪念照片...",
                    errorMessage = null,
                    message = null
                )
            }
            bucketRepository.completeItem(
                id = id,
                doneAt = doneAt,
                doneNote = doneNote,
                existingImages = existingImages,
                newImageUris = newImageUris,
                onProgress = { progress ->
                    controlState.update { it.copy(uploadProgressText = progress) }
                }
            ).onSuccess {
                controlState.update {
                    it.copy(
                        isSaving = false,
                        uploadProgressText = null,
                        message = "恭喜！又共同达成一个约定 🎉"
                    )
                }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isSaving = false,
                        uploadProgressText = null,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun reopenItem(id: String) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null) }
            bucketRepository.reopenItem(id)
                .onSuccess {
                    controlState.update {
                        it.copy(isSaving = false, message = "已恢复为待实现目标")
                    }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            bucketRepository.deleteItem(id)
                .onSuccess {
                    controlState.update { it.copy(message = "已从恋爱清单移除") }
                }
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
