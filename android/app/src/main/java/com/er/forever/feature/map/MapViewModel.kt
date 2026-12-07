package com.er.forever.feature.map

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.data.repository.PinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PinCategoryFilter(val key: String, val label: String) {
    ALL("all", "全部"),
    FOOD("food", "美食"),
    TRAVEL("travel", "旅行")
}

data class PinUiItem(
    val id: String,
    val category: String,
    val poiId: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val adcode: String,
    val cityCode: String,
    val city: String,
    val rating: Int,
    val review: String,
    val images: List<String>,
    val visitedAt: String
)

data class LitCityGroup(
    val city: String,
    val pins: List<PinUiItem>
)

data class MapUiState(
    val privacyAgreed: Boolean = false,
    val filter: PinCategoryFilter = PinCategoryFilter.ALL,
    val allPins: List<PinUiItem> = emptyList(),
    val visiblePins: List<PinUiItem> = emptyList(),
    val litCities: List<LitCityGroup> = emptyList(),
    val searchResults: List<PoiCandidate> = emptyList(),
    val isSearching: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class MapControlState(
    val filter: PinCategoryFilter = PinCategoryFilter.ALL,
    val searchResults: List<PoiCandidate> = emptyList(),
    val isSearching: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val uploadProgressText: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pinRepository: PinRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val controlState = MutableStateFlow(MapControlState())

    private val privacyFlow = sessionManager.sessionFlow.map { it.amapPrivacyAgreed }

    val uiState: StateFlow<MapUiState> = combine(
        privacyFlow,
        pinRepository.pinsFlow,
        controlState
    ) { agreed, entities, ctrl ->
        if (agreed) {
            AmapSearchHelper.applyPrivacyAgreed(context)
        }
        val allPins = entities.map { e ->
            PinUiItem(
                id = e.id,
                category = e.category,
                poiId = e.poiId,
                name = e.name,
                address = e.address,
                lat = e.lat,
                lng = e.lng,
                adcode = e.adcode,
                cityCode = e.cityCode,
                city = e.city,
                rating = e.rating,
                review = e.review,
                images = pinRepository.decodeImages(e.imagesJson),
                visitedAt = e.visitedAt
            )
        }
        val visiblePins = when (ctrl.filter) {
            PinCategoryFilter.ALL -> allPins
            PinCategoryFilter.FOOD -> allPins.filter { it.category == "food" }
            PinCategoryFilter.TRAVEL -> allPins.filter { it.category == "travel" }
        }
        val litCities = allPins
            .filter { it.city.isNotBlank() }
            .groupBy { it.city }
            .map { (city, list) -> LitCityGroup(city = city, pins = list) }
            .sortedByDescending { it.pins.size }

        MapUiState(
            privacyAgreed = agreed,
            filter = ctrl.filter,
            allPins = allPins,
            visiblePins = visiblePins,
            litCities = litCities,
            searchResults = ctrl.searchResults,
            isSearching = ctrl.isSearching,
            isRefreshing = ctrl.isRefreshing,
            isSaving = ctrl.isSaving,
            uploadProgressText = ctrl.uploadProgressText,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            pinRepository.realtimeEvents
                .debounce(400)
                .collect {
                    pinRepository.refreshPins()
                }
        }
    }

    fun startRealtime() {
        pinRepository.startRealtime()
    }

    fun stopRealtime() {
        pinRepository.stopRealtime()
    }

    fun agreePrivacy() {
        viewModelScope.launch {
            AmapSearchHelper.applyPrivacyAgreed(context)
            sessionManager.setAmapPrivacyAgreed(true)
        }
    }

    fun setFilter(filter: PinCategoryFilter) {
        controlState.update { it.copy(filter = filter) }
    }

    fun refresh() {
        viewModelScope.launch {
            controlState.update { it.copy(isRefreshing = true, errorMessage = null) }
            pinRepository.refreshPins()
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

    fun searchPoi(keyword: String) {
        if (keyword.isBlank()) {
            controlState.update { it.copy(searchResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            controlState.update { it.copy(isSearching = true, errorMessage = null) }
            runCatching {
                AmapSearchHelper.searchPoi(context, keyword)
            }.onSuccess { results ->
                controlState.update { it.copy(isSearching = false, searchResults = results) }
                if (results.isEmpty()) {
                    controlState.update { it.copy(message = "没有找到相关地点，试试长按地图直接选点") }
                }
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isSearching = false,
                        errorMessage = throwable.message ?: "搜索失败"
                    )
                }
            }
        }
    }

    fun clearSearchResults() {
        controlState.update { it.copy(searchResults = emptyList()) }
    }

    fun reverseGeocode(lat: Double, lng: Double, onReady: (PoiCandidate) -> Unit) {
        viewModelScope.launch {
            runCatching {
                AmapSearchHelper.reverseGeocode(context, lat, lng)
            }.onSuccess { candidate ->
                onReady(candidate)
            }
        }
    }

    fun savePin(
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
        onDone: () -> Unit
    ) {
        if (name.isBlank()) {
            controlState.update { it.copy(errorMessage = "请输入地点名称") }
            return
        }
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isSaving = true,
                    uploadProgressText = "准备保存...",
                    errorMessage = null,
                    message = null
                )
            }
            pinRepository.savePin(
                existingId = existingId,
                existingImages = existingImages,
                newImageUris = newImageUris,
                category = category,
                poiId = poiId,
                name = name,
                address = address,
                lat = lat,
                lng = lng,
                adcode = adcode,
                cityCode = cityCode,
                city = city,
                rating = rating,
                review = review,
                visitedAt = visitedAt,
                onProgress = { progress ->
                    controlState.update { it.copy(uploadProgressText = progress) }
                }
            ).onSuccess {
                controlState.update {
                    it.copy(
                        isSaving = false,
                        uploadProgressText = null,
                        message = "足迹已保存"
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

    fun deletePin(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            pinRepository.deletePin(id)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "已删除该足迹") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun clearMessage() {
        controlState.update { it.copy(message = null, errorMessage = null) }
    }
}
