package com.er.forever.feature.map

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.amap.api.maps.AMap
import com.amap.api.maps.AMapUtils
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.TextureMapView
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MarkerOptions
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.LocalLiquidGlassEnabled
import com.er.forever.core.util.DateCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val CHINA_CENTER = LatLng(35.8617, 104.1954)
private const val CHINA_ZOOM = 4.0f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    isActive: Boolean = true,
    focusedPinId: String? = null,
    onConsumeFocusedPin: () -> Unit = {},
    viewModel: MapViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.errorMessage ?: state.message
        if (!text.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(text)
            } finally {
                viewModel.clearMessage()
            }
        }
    }

    if (!state.privacyAgreed) {
        if (isActive) {
            AmapPrivacyGate(onAgree = viewModel::agreePrivacy)
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var aMapRef by remember { mutableStateOf<AMap?>(null) }
    var mapViewRef by remember { mutableStateOf<TextureMapView?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedLocationPermission by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(isActive, state.privacyAgreed, hasLocationPermission) {
        if (isActive && state.privacyAgreed && !hasLocationPermission && !hasRequestedLocationPermission) {
            hasRequestedLocationPermission = true
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    var activityResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val lifecycleState = remember {
        object {
            var isResumed = false
            var isDestroyed = false
        }
    }

    var hasAutoFittedCoupleBounds by rememberSaveable { mutableStateOf(false) }
    var hasInitializedDefaultCamera by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current

    // 首次进入地图时根据双方位置自动调整地图比例；若暂未获取到位置，仅首次默认居中全国视图
    LaunchedEffect(
        isActive,
        aMapRef,
        state.selfLocation,
        state.partnerLocation,
        focusedPinId,
        hasAutoFittedCoupleBounds
    ) {
        val aMap = aMapRef ?: return@LaunchedEffect
        if (!isActive || lifecycleState.isDestroyed || !focusedPinId.isNullOrBlank()) return@LaunchedEffect

        if (!hasInitializedDefaultCamera && !hasAutoFittedCoupleBounds) {
            aMap.moveCamera(CameraUpdateFactory.newLatLngZoom(CHINA_CENTER, CHINA_ZOOM))
            hasInitializedDefaultCamera = true
        }

        if (hasAutoFittedCoupleBounds) return@LaunchedEffect

        val selfLoc = state.selfLocation?.takeIf { it.lat != 0.0 || it.lng != 0.0 }
        val partnerLoc = state.partnerLocation?.takeIf { it.sharing && (it.lat != 0.0 || it.lng != 0.0) }

        when {
            selfLoc != null && partnerLoc != null -> {
                val selfLatLng = LatLng(selfLoc.lat, selfLoc.lng)
                val partnerLatLng = LatLng(partnerLoc.lat, partnerLoc.lng)
                val distanceMeters = AMapUtils.calculateLineDistance(selfLatLng, partnerLatLng)
                if (distanceMeters < 500f) {
                    val midPoint = LatLng(
                        (selfLatLng.latitude + partnerLatLng.latitude) / 2.0,
                        (selfLatLng.longitude + partnerLatLng.longitude) / 2.0
                    )
                    aMap.animateCamera(CameraUpdateFactory.newLatLngZoom(midPoint, 14.5f))
                } else {
                    val bounds = LatLngBounds.Builder()
                        .include(selfLatLng)
                        .include(partnerLatLng)
                        .build()
                    val paddingPx = with(density) { 96.dp.roundToPx() }
                    aMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
                }
                hasAutoFittedCoupleBounds = true
            }
            selfLoc != null || partnerLoc != null -> {
                kotlinx.coroutines.delay(600L)
                val single = selfLoc ?: partnerLoc!!
                aMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(single.lat, single.lng), 13f)
                )
                hasAutoFittedCoupleBounds = true
            }
        }
    }

    // 前台定位监听（使用系统 LocationManager + 高德 CoordinateConverter，仅在地图页可见且已授权时开启）
    DisposableEffect(isActive, hasLocationPermission) {
        val stop = if (isActive && hasLocationPermission) {
            DeviceLocationHelper.startLocationUpdates(context) { lat, lng ->
                viewModel.onDeviceLocationChanged(lat, lng)
            }
        } else {
            {}
        }
        onDispose {
            stop()
        }
    }

    var selectedPin by remember { mutableStateOf<PinUiItem?>(null) }

    LaunchedEffect(isActive, aMapRef, focusedPinId, state.allPins) {
        val targetId = focusedPinId
        val aMap = aMapRef
        if (isActive && aMap != null && !lifecycleState.isDestroyed && !targetId.isNullOrBlank()) {
            val targetPin = state.allPins.firstOrNull { it.id == targetId }
            if (targetPin != null) {
                aMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(targetPin.lat, targetPin.lng), 15f)
                )
                selectedPin = targetPin
                onConsumeFocusedPin()
            }
        }
    }
    var editingPin by remember { mutableStateOf<PinUiItem?>(null) }
    var draftCandidate by remember { mutableStateOf<PoiCandidate?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showCitiesSheet by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }

    DisposableEffect(isActive) {
        if (isActive) {
            viewModel.startRealtime()
        }
        onDispose {
            if (isActive) {
                viewModel.stopRealtime()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> activityResumed = true
                Lifecycle.Event.ON_PAUSE -> activityResumed = false
                else -> Unit
            }
        }
        activityResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(mapViewRef, isActive, activityResumed) {
        val view = mapViewRef ?: return@LaunchedEffect
        if (lifecycleState.isDestroyed) return@LaunchedEffect
        val shouldResume = isActive && activityResumed
        if (shouldResume && !lifecycleState.isResumed) {
            runCatching { view.onResume() }
            lifecycleState.isResumed = true
        } else if (!shouldResume && lifecycleState.isResumed) {
            runCatching { view.onPause() }
            lifecycleState.isResumed = false
        }
    }

    // 同步图钉与双方实时位置到地图 Marker
    LaunchedEffect(aMapRef, state.visiblePins, state.selfLocation, state.partnerLocation) {
        if (lifecycleState.isDestroyed) return@LaunchedEffect
        val aMap = aMapRef ?: return@LaunchedEffect
        aMap.clear()
        state.visiblePins.forEach { pin ->
            val hue = if (pin.category == "food") {
                BitmapDescriptorFactory.HUE_ROSE
            } else {
                BitmapDescriptorFactory.HUE_AZURE
            }
            val marker = aMap.addMarker(
                MarkerOptions()
                    .position(LatLng(pin.lat, pin.lng))
                    .title(pin.name)
                    .snippet(pin.city.ifBlank { pin.address })
                    .icon(BitmapDescriptorFactory.defaultMarker(hue))
                    .zIndex(1f)
            )
            marker.`object` = pin
        }

        state.selfLocation?.takeIf { it.lat != 0.0 || it.lng != 0.0 }?.let { selfLoc ->
            val bmp = AvatarMarkerHelper.createAvatarMarkerBitmap(
                context = context,
                avatarUrl = selfLoc.avatarUrl,
                fallbackName = selfLoc.nickname.ifBlank { "我" },
                borderColorInt = 0xFFE8A0A8.toInt()
            )
            val marker = aMap.addMarker(
                MarkerOptions()
                    .position(LatLng(selfLoc.lat, selfLoc.lng))
                    .title(selfLoc.nickname.ifBlank { "我" })
                    .snippet(selfLoc.address.ifBlank { AvatarMarkerHelper.formatRelativeTime(selfLoc.updatedAt) })
                    .icon(BitmapDescriptorFactory.fromBitmap(bmp))
                    .anchor(0.5f, 1.0f)
                    .zIndex(10f)
            )
            marker.`object` = selfLoc
        }

        state.partnerLocation?.takeIf { it.sharing && (it.lat != 0.0 || it.lng != 0.0) }?.let { partnerLoc ->
            val bmp = AvatarMarkerHelper.createAvatarMarkerBitmap(
                context = context,
                avatarUrl = partnerLoc.avatarUrl,
                fallbackName = partnerLoc.nickname.ifBlank { "TA" },
                borderColorInt = 0xFF5B9BD5.toInt()
            )
            val marker = aMap.addMarker(
                MarkerOptions()
                    .position(LatLng(partnerLoc.lat, partnerLoc.lng))
                    .title(partnerLoc.nickname.ifBlank { "TA" })
                    .snippet(partnerLoc.address.ifBlank { AvatarMarkerHelper.formatRelativeTime(partnerLoc.updatedAt) })
                    .icon(BitmapDescriptorFactory.fromBitmap(bmp))
                    .anchor(0.5f, 1.0f)
                    .zIndex(11f)
            )
            marker.`object` = partnerLoc
        }
    }

    Scaffold(
        containerColor = if (isActive) MaterialTheme.colorScheme.background else Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = LocalLiquidGlassBottomPadding.current)
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                factory = { ctx ->
                    AmapSearchHelper.applyPrivacyAgreed(ctx)
                    lifecycleState.isDestroyed = false
                    lifecycleState.isResumed = false
                    TextureMapView(ctx).apply {
                        onCreate(null)
                        mapViewRef = this
                        val map = map
                        aMapRef = map
                        map.uiSettings.isZoomControlsEnabled = false
                        map.uiSettings.isRotateGesturesEnabled = false
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(CHINA_CENTER, CHINA_ZOOM))
                        map.setOnMarkerClickListener { marker ->
                            when (val obj = marker.`object`) {
                                is PinUiItem -> {
                                    selectedPin = obj
                                }
                                is LocationUiItem -> {
                                    map.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(obj.lat, obj.lng), 15f)
                                    )
                                    marker.showInfoWindow()
                                }
                            }
                            true
                        }
                        map.setOnMapLongClickListener { latLng ->
                            viewModel.reverseGeocode(latLng.latitude, latLng.longitude) { candidate ->
                                editingPin = null
                                draftCandidate = candidate
                            }
                        }
                    }
                },
                update = { view ->
                    view.visibility = if (isActive) View.VISIBLE else View.INVISIBLE
                },
                onRelease = { view ->
                    runCatching {
                        aMapRef?.setOnMarkerClickListener(null)
                        aMapRef?.setOnMapLongClickListener(null)
                    }
                    aMapRef = null
                    mapViewRef = null
                    if (lifecycleState.isResumed) {
                        runCatching { view.onPause() }
                        lifecycleState.isResumed = false
                    }
                    if (!lifecycleState.isDestroyed) {
                        lifecycleState.isDestroyed = true
                        runCatching { view.onDestroy() }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isActive) {
                // 顶部悬浮控制条
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PinCategoryFilter.entries.forEach { f ->
                                val selected = state.filter == f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { viewModel.setFilter(f) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = f.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .clickable { showCitiesSheet = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationCity,
                                    contentDescription = "点亮城市",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${state.litCities.size} 城",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(onClick = { showSearchDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = s.search,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(onClick = { viewModel.refresh() }, enabled = !state.isRefreshing) {
                                if (state.isRefreshing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = s.refresh,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                ) {
                    Text(
                        text = "提示：点右上角搜索店名/景点，或长按地图任意位置插图钉",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // 底部实时位置与距离悬浮条
            LiveLocationBar(
                selfLocation = state.selfLocation,
                partnerLocation = state.partnerLocation,
                distanceText = state.distanceText,
                isSharingLocation = state.isSharingLocation,
                hasLocationPermission = hasLocationPermission,
                onFocusSelf = {
                    val selfLoc = state.selfLocation
                    if (selfLoc != null && (selfLoc.lat != 0.0 || selfLoc.lng != 0.0)) {
                        aMapRef?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(selfLoc.lat, selfLoc.lng), 15f)
                        )
                    } else if (!hasLocationPermission) {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onFocusPartner = {
                    val partnerLoc = state.partnerLocation
                    if (partnerLoc != null && partnerLoc.sharing && (partnerLoc.lat != 0.0 || partnerLoc.lng != 0.0)) {
                        aMapRef?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(partnerLoc.lat, partnerLoc.lng), 15f)
                        )
                    }
                },
                onResetChina = {
                    aMapRef?.animateCamera(CameraUpdateFactory.newLatLngZoom(CHINA_CENTER, CHINA_ZOOM))
                },
                onToggleSharing = {
                    viewModel.toggleLocationSharing(!state.isSharingLocation)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(if (LocalLiquidGlassEnabled.current) Modifier.navigationBarsPadding() else Modifier)
                    .padding(
                        start = 14.dp,
                        top = 14.dp,
                        end = 14.dp,
                        bottom = 14.dp + LocalLiquidGlassBottomPadding.current
                    )
            )
            }
        }
    }

    if (isActive) {
    // 详情弹窗
    selectedPin?.let { pin ->
        PinDetailSheet(
            pin = pin,
            isSaving = state.isSaving,
            onDismiss = { selectedPin = null },
            onImageClick = { previewImageUrl = it },
            onEdit = {
                selectedPin = null
                editingPin = pin
                draftCandidate = PoiCandidate(
                    poiId = pin.poiId,
                    name = pin.name,
                    address = pin.address,
                    lat = pin.lat,
                    lng = pin.lng,
                    adcode = pin.adcode,
                    cityCode = pin.cityCode,
                    city = pin.city
                )
            },
            onDelete = {
                viewModel.deletePin(pin.id) {
                    selectedPin = null
                }
            }
        )
    }

    // 添加或编辑图钉弹窗
    draftCandidate?.let { candidate ->
        PinEditorSheet(
            existingPin = editingPin,
            candidate = candidate,
            isSaving = state.isSaving,
            progressText = state.uploadProgressText,
            onDismiss = {
                if (!state.isSaving) {
                    draftCandidate = null
                    editingPin = null
                }
            },
            onSave = { category, name, address, city, rating, review, visitedAt, existingImages, newUris ->
                viewModel.savePin(
                    existingId = editingPin?.id,
                    existingImages = existingImages,
                    newImageUris = newUris,
                    category = category,
                    poiId = candidate.poiId,
                    name = name,
                    address = address,
                    lat = candidate.lat,
                    lng = candidate.lng,
                    adcode = candidate.adcode,
                    cityCode = candidate.cityCode,
                    city = city,
                    rating = rating,
                    review = review,
                    visitedAt = visitedAt
                ) {
                    aMapRef?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(LatLng(candidate.lat, candidate.lng), 14f)
                    )
                    draftCandidate = null
                    editingPin = null
                }
            }
        )
    }

    // POI 搜索弹窗
    if (showSearchDialog) {
        PoiSearchDialog(
            results = state.searchResults,
            isSearching = state.isSearching,
            onSearch = viewModel::searchPoi,
            onSelect = { item ->
                showSearchDialog = false
                viewModel.clearSearchResults()
                aMapRef?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(item.lat, item.lng), 15f))
                editingPin = null
                draftCandidate = item
            },
            onDismiss = {
                showSearchDialog = false
                viewModel.clearSearchResults()
            }
        )
    }

    // 点亮城市弹窗
    if (showCitiesSheet) {
        LitCitiesSheet(
            cities = state.litCities,
            onDismiss = { showCitiesSheet = false },
            onSelectPin = { pin ->
                showCitiesSheet = false
                aMapRef?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(pin.lat, pin.lng), 14f))
                selectedPin = pin
            }
        )
    }

    // 大图预览
    previewImageUrl?.let { url ->
        Dialog(
            onDismissRequest = { previewImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { previewImageUrl = null }
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { previewImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White)
                }
            }
        }
    }
    }
}

@Composable
private fun AmapPrivacyGate(onAgree: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "开启美食与旅行地图",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "「我们俩」使用高德地图 SDK 展示你们的美食与旅行足迹，并用于地点 POI 搜索与坐标反查。根据高德开放平台隐私合规要求，需要你先同意高德地图隐私政策后再加载地图组件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onAgree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("同意并开启地图")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinDetailSheet(
    pin: PinUiItem,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onImageClick: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (pin.category == "food") Icons.Outlined.Restaurant else Icons.Outlined.TravelExplore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = pin.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) { idx ->
                    Icon(
                        imageVector = if (idx < pin.rating) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (pin.visitedAt.isNotBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = pin.visitedAt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val locText = listOf(pin.city, pin.address).filter { it.isNotBlank() }.joinToString(" · ")
            if (locText.isNotBlank()) {
                Text(
                    text = locText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (pin.review.isNotBlank()) {
                Text(
                    text = pin.review,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (pin.images.isNotEmpty()) {
                val rows = pin.images.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowUrls ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowUrls.forEach { url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onImageClick(url) }
                                )
                            }
                            repeat(3 - rowUrls.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除该足迹？") },
            text = { Text("删除后双方地图上都会移除「${pin.name}」。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    enabled = !isSaving
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinEditorSheet(
    existingPin: PinUiItem?,
    candidate: PoiCandidate,
    isSaving: Boolean,
    progressText: String?,
    onDismiss: () -> Unit,
    onSave: (
        category: String,
        name: String,
        address: String,
        city: String,
        rating: Int,
        review: String,
        visitedAt: String,
        existingImages: List<String>,
        newUris: List<Uri>
    ) -> Unit
) {
    var category by remember { mutableStateOf(existingPin?.category ?: "food") }
    var name by remember { mutableStateOf(existingPin?.name ?: candidate.name) }
    var address by remember { mutableStateOf(existingPin?.address ?: candidate.address) }
    var city by remember { mutableStateOf(existingPin?.city ?: candidate.city) }
    var rating by remember { mutableIntStateOf(existingPin?.rating ?: 5) }
    var review by remember { mutableStateOf(existingPin?.review.orEmpty()) }
    var visitedAt by remember { mutableStateOf(existingPin?.visitedAt ?: LocalDate.now().toString()) }
    var existingImages by remember { mutableStateOf(existingPin?.images.orEmpty()) }
    var newUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remain = (9 - existingImages.size).coerceAtLeast(0)
            newUris = (newUris + uris).distinct().take(remain)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingPin == null) "插下新足迹" else "编辑足迹",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("food" to "🍜 美食探店", "travel" to "✈️ 旅行足迹").forEach { (key, label) ->
                    val selected = category == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { category = key }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("店名 / 地点名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("所在城市（用于点亮城市统计）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("详细地址") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = visitedAt,
                onValueChange = { visitedAt = it },
                label = { Text("打卡日期（YYYY-MM-DD）") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "选日期")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("评分：", style = MaterialTheme.typography.bodyMedium)
                for (i in 1..5) {
                    Icon(
                        imageVector = if (i <= rating) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = "$i 星",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { rating = i }
                    )
                }
            }

            OutlinedTextField(
                value = review,
                onValueChange = { review = it },
                label = { Text("合照评价 / 小故事") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            if (existingImages.isNotEmpty() || newUris.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    existingImages.forEach { url ->
                        ThumbnailRemovable(model = url) {
                            existingImages = existingImages.filterNot { it == url }
                        }
                    }
                    newUris.forEach { uri ->
                        ThumbnailRemovable(model = uri) {
                            newUris = newUris.filterNot { it == uri }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !isSaving && (existingImages.size + newUris.size) < 9
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("添加合照（${existingImages.size + newUris.size}/9）")
            }

            Button(
                onClick = {
                    onSave(category, name, address, city, rating, review, visitedAt, existingImages, newUris)
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(progressText ?: "保存足迹")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = DateCalculator.parseLocalDateOrNull(visitedAt)
            ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        visitedAt = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun ThumbnailRemovable(model: Any, onRemove: () -> Unit) {
    Box(modifier = Modifier.size(68.dp)) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "移除",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun PoiSearchDialog(
    results: List<PoiCandidate>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onSelect: (PoiCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    var keyword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("搜索美食或旅行地点") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        label = { Text("店名 / 景点") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSearch(keyword) }, enabled = !isSearching) {
                        Text(if (isSearching) "..." else "搜索")
                    }
                }
                if (results.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onSelect(item) }
                                    .padding(12.dp)
                            ) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                val sub = listOf(item.city, item.address).filter { it.isNotBlank() }.joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LitCitiesSheet(
    cities: List<LitCityGroup>,
    onDismiss: () -> Unit,
    onSelectPin: (PinUiItem) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "已点亮 ${cities.size} 座城市",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (cities.isEmpty()) {
                Text(
                    text = "还没有点亮任何城市，快去地图上插下你们的第一个足迹吧。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(cities, key = { it.city }) { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${group.city}（${group.pins.size} 处）",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            group.pins.forEach { pin ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { onSelectPin(pin) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${if (pin.category == "food") "🍜" else "✈️"} ${pin.name}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "★${pin.rating}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLocationBar(
    selfLocation: LocationUiItem?,
    partnerLocation: LocationUiItem?,
    distanceText: String?,
    isSharingLocation: Boolean,
    hasLocationPermission: Boolean,
    onFocusSelf: () -> Unit,
    onFocusPartner: () -> Unit,
    onResetChina: () -> Unit,
    onToggleSharing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val partnerStatus = when {
        partnerLocation == null -> "等待对方定位"
        !partnerLocation.sharing -> "对方已暂停共享"
        partnerLocation.updatedAt.isNotBlank() -> {
            val rel = AvatarMarkerHelper.formatRelativeTime(partnerLocation.updatedAt)
            if (rel.isNotBlank()) "对方 $rel" else "对方在线"
        }
        else -> "对方在线"
    }
    val headline = when {
        !distanceText.isNullOrBlank() -> distanceText
        !hasLocationPermission -> "未开启定位权限"
        !isSharingLocation -> "已暂停位置共享"
        selfLocation != null -> {
            if (selfLocation.city.isNotBlank()) "当前在 ${selfLocation.city}" else "已获取我的位置"
        }
        else -> "正在定位中…"
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = partnerStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onResetChina)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = "全国视图",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "全国",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSharingLocation) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleSharing)
                    ) {
                        Text(
                            text = if (isSharingLocation) "共享中" else "已暂停",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSharingLocation) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LocationAvatarChip(
                    label = selfLocation?.nickname?.ifBlank { "我" } ?: "我",
                    subLabel = selfLocation?.city?.ifBlank { if (selfLocation.lat != 0.0 || selfLocation.lng != 0.0) "已定位" else "未定位" } ?: "未定位",
                    avatarUrl = selfLocation?.avatarUrl,
                    borderColor = Color(0xFFE8A0A8),
                    enabled = (selfLocation != null && (selfLocation.lat != 0.0 || selfLocation.lng != 0.0)) || !hasLocationPermission,
                    onClick = onFocusSelf,
                    modifier = Modifier.weight(1f)
                )
                LocationAvatarChip(
                    label = partnerLocation?.nickname?.ifBlank { "TA" } ?: "TA",
                    subLabel = when {
                        partnerLocation == null -> "未定位"
                        !partnerLocation.sharing -> "已暂停"
                        partnerLocation.city.isNotBlank() -> partnerLocation.city
                        partnerLocation.lat != 0.0 || partnerLocation.lng != 0.0 -> "已定位"
                        else -> "未定位"
                    },
                    avatarUrl = partnerLocation?.avatarUrl,
                    borderColor = Color(0xFF5B9BD5),
                    enabled = partnerLocation != null && partnerLocation.sharing && (partnerLocation.lat != 0.0 || partnerLocation.lng != 0.0),
                    onClick = onFocusPartner,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LocationAvatarChip(
    label: String,
    subLabel: String,
    avatarUrl: String?,
    borderColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.7f else 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(2.dp, borderColor, CircleShape)
                    .background(borderColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = label.trim().take(1).ifBlank { "•" },
                        style = MaterialTheme.typography.labelMedium,
                        color = borderColor
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
