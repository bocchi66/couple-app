package com.er.forever.feature.diary

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LiquidGlassFab
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import com.er.forever.core.ui.component.LiveAwareAsyncImage
import com.er.forever.core.ui.component.LiveAwareLocalImage
import com.er.forever.core.ui.component.LivePhotoFullscreenView
import com.er.forever.core.util.DiaryVoicePlayer
import com.er.forever.core.util.DiaryVoiceRecorder
import com.er.forever.core.util.MAX_DIARY_VOICE_SECONDS
import com.er.forever.core.util.VoicePlaybackState
import com.er.forever.core.util.formatVoiceDuration
import com.er.forever.feature.album.AlbumScreen
import com.er.forever.feature.bucket.BucketAchieveDialog
import com.er.forever.feature.bucket.BucketCategoriesManageDialog
import com.er.forever.feature.bucket.BucketItemEditorDialog
import com.er.forever.feature.bucket.BucketItemUi
import com.er.forever.feature.bucket.BucketListSection
import com.er.forever.feature.bucket.BucketTemplatePickerSheet
import com.er.forever.feature.bucket.BucketViewModel
import com.er.forever.feature.house.HouseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val QUICK_EMOJIS = listOf("❤️", "🥰", "😂", "👍", "🥹", "🔥")
private val DIARY_MOODS = listOf("开心", "甜蜜", "平静", "想你", "充实", "有点累")
private val DIARY_WEATHERS = listOf("晴", "多云", "小雨", "微风", "晚霞")

private data class CommentDraftTarget(
    val diaryId: String,
    val replyToName: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onOpenPinOnMap: (String) -> Unit = {},
    focusDiaryId: String? = null,
    onFocusDiaryConsumed: () -> Unit = {},
    initialSubTab: Int = 0,
    onConsumeInitialSubTab: () -> Unit = {},
    viewModel: DiaryViewModel = hiltViewModel(),
    houseViewModel: HouseViewModel = hiltViewModel(),
    bucketViewModel: BucketViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val houseState by houseViewModel.uiState.collectAsStateWithLifecycle()
    val bucketState by bucketViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val mainPagerState = rememberPagerState(initialPage = initialSubTab.coerceIn(0, 2), pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()
    val voicePlayer = remember(coroutineScope) { DiaryVoicePlayer(coroutineScope) }
    val voicePlaybackState by voicePlayer.state.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose {
            voicePlayer.stop()
        }
    }

    var showAlbum by remember { mutableStateOf(false) }
    var localFocusDiaryId by remember { mutableStateOf<String?>(null) }
    var hasScrolledInitialLatest by rememberSaveable { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var editingDiary by remember { mutableStateOf<DiaryFeedItem?>(null) }
    var previewGallery by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var commentTarget by remember { mutableStateOf<CommentDraftTarget?>(null) }
    var deleteTargetDiary by remember { mutableStateOf<DiaryFeedItem?>(null) }
    var deleteTargetComment by remember { mutableStateOf<DiaryCommentUi?>(null) }

    var selectedTodoDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddTodo by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }

    var showTemplatePicker by remember { mutableStateOf(false) }
    var showBucketCategoriesDialog by remember { mutableStateOf(false) }
    var showBucketEditor by remember { mutableStateOf(false) }
    var editingBucketItem by remember { mutableStateOf<BucketItemUi?>(null) }
    var achievingBucketItem by remember { mutableStateOf<BucketItemUi?>(null) }

    LaunchedEffect(initialSubTab) {
        if (initialSubTab in 0..2) {
            if (mainPagerState.currentPage != initialSubTab) {
                mainPagerState.animateScrollToPage(initialSubTab)
            }
            onConsumeInitialSubTab()
        }
    }

    DisposableEffect(Unit) {
        viewModel.startRealtime()
        houseViewModel.startRealtime()
        onDispose {
            viewModel.stopRealtime()
            houseViewModel.stopRealtime()
        }
    }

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

    LaunchedEffect(houseState.message, houseState.errorMessage) {
        val text = houseState.errorMessage ?: houseState.message
        if (!text.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(text)
            } finally {
                houseViewModel.clearMessage()
            }
        }
    }

    LaunchedEffect(bucketState.message, bucketState.errorMessage) {
        val text = bucketState.errorMessage ?: bucketState.message
        if (!text.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(text)
            } finally {
                bucketViewModel.clearMessage()
            }
        }
    }

    LaunchedEffect(focusDiaryId, localFocusDiaryId, state.items) {
        val targetId = (focusDiaryId ?: localFocusDiaryId)?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val idx = state.items.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
            if (focusDiaryId != null) onFocusDiaryConsumed()
            localFocusDiaryId = null
        }
    }

    LaunchedEffect(mainPagerState.currentPage, state.items, focusDiaryId, hasScrolledInitialLatest) {
        if (mainPagerState.currentPage == 0 &&
            focusDiaryId.isNullOrBlank() &&
            !hasScrolledInitialLatest &&
            state.items.isNotEmpty()
        ) {
            val latestIdx = state.items.indices.maxByOrNull { idx ->
                "${state.items[idx].diaryDate} ${state.items[idx].created}"
            } ?: 0
            listState.scrollToItem(latestIdx)
            hasScrolledInitialLatest = true
        }
    }

    if (showAlbum) {
        AlbumScreen(
            onBack = { showAlbum = false },
            onOpenDiary = { diaryId ->
                showAlbum = false
                viewModel.setFilter(DiaryFilter.ALL)
                localFocusDiaryId = diaryId
            },
            onOpenPin = { pinId ->
                showAlbum = false
                onOpenPinOnMap(pinId)
            },
            onOpenBucket = {
                showAlbum = false
                coroutineScope.launch {
                    mainPagerState.animateScrollToPage(2)
                }
            },
            viewModel = viewModel
        )
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
            )
        },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    if (mainPagerState.currentPage == 0 && isSearching) {
                        TextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text(s.diarySearchPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (mainPagerState.currentPage == 1) {
                        Column {
                            Text(
                                text = s.houseTabTodo,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "还有 ${houseState.pendingTodos.size} 件",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (mainPagerState.currentPage == 2) {
                        Column {
                            Text(
                                text = "恋爱清单",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "已达成 ${bucketState.doneCount} / ${bucketState.totalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = s.diaryTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    if (mainPagerState.currentPage == 0 && isSearching) {
                        IconButton(
                            onClick = {
                                if (state.searchQuery.isNotEmpty()) {
                                    viewModel.updateSearchQuery("")
                                } else {
                                    isSearching = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "关闭搜索",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        if (mainPagerState.currentPage == 0) {
                            IconButton(onClick = { isSearching = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "搜索日记",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showAlbum = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = "相册",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (mainPagerState.currentPage == 2) {
                            IconButton(onClick = { showBucketCategoriesDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "自定义主题分类",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showTemplatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "精选模板库",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        val refreshing = when (mainPagerState.currentPage) {
                            0 -> state.isRefreshing
                            1 -> houseState.isRefreshing
                            else -> bucketState.isRefreshing
                        }
                        IconButton(
                            onClick = {
                                when (mainPagerState.currentPage) {
                                    0 -> viewModel.refresh()
                                    1 -> houseViewModel.refresh()
                                    else -> bucketViewModel.refresh()
                                }
                            },
                            enabled = !refreshing
                        ) {
                            if (refreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "刷新",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                windowInsets = WindowInsets(0)
            )
        },
        floatingActionButton = {
            when (mainPagerState.currentPage) {
                0 -> {
                    LiquidGlassFab(
                        onClick = { showComposer = true },
                        icon = Icons.Outlined.Edit,
                        contentDescription = "写日记",
                        modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
                    )
                }
                1 -> {
                    LiquidGlassFab(
                        onClick = { showAddTodo = true },
                        icon = Icons.Outlined.Add,
                        contentDescription = "新建待办",
                        modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
                    )
                }
                else -> {
                    LiquidGlassFab(
                        onClick = {
                            editingBucketItem = null
                            showBucketEditor = true
                        },
                        icon = Icons.Outlined.Add,
                        contentDescription = "新增恋爱目标",
                        modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = mainPagerState.currentPage,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf(s.diaryTitle, s.houseTabTodo, "清单").forEachIndexed { index, title ->
                    Tab(
                        selected = mainPagerState.currentPage == index,
                        onClick = {
                            coroutineScope.launch {
                                mainPagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(title) }
                    )
                }
            }

            HorizontalPager(
                state = mainPagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (page == 0) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DiaryFilter.entries.forEach { filter ->
                                val label = when (filter) {
                                    DiaryFilter.ALL -> s.diaryFilterAll
                                    DiaryFilter.COUPLE -> s.diaryFilterCouple
                                    DiaryFilter.PRIVATE -> s.diaryFilterPrivate
                                }
                                LiquidGlassChip(
                                    selected = state.filter == filter,
                                    label = label,
                                    onClick = { viewModel.setFilter(filter) }
                                )
                            }
                        }

                        if (state.items.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    modifier = erCardModifier(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                                ) {
                                    Text(
                                        text = if (state.searchQuery.isNotBlank()) {
                                            String.format(s.diaryEmptySearchFmt, state.searchQuery.trim())
                                        } else {
                                            s.diaryEmptyDefault
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    top = 12.dp,
                                    end = 20.dp,
                                    bottom = 12.dp + LocalLiquidGlassBottomPadding.current
                                ),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(state.items, key = { it.id }) { item ->
                                    DiaryCard(
                                        item = item,
                                        playbackState = voicePlaybackState,
                                        onToggleVoice = {
                                            voicePlayer.toggle(
                                                key = "feed_${item.id}",
                                                source = item.voiceUrl,
                                                fallbackDurationSec = item.voiceDuration
                                            )
                                        },
                                        onImageClick = { urls, index -> previewGallery = urls to index },
                                        onToggleReaction = { emoji -> viewModel.toggleReaction(item.id, emoji) },
                                        onCommentClick = { replyToName ->
                                            commentTarget = CommentDraftTarget(
                                                diaryId = item.id,
                                                replyToName = replyToName
                                            )
                                        },
                                        onDeleteComment = { comment -> deleteTargetComment = comment },
                                        onPinClick = {
                                            if (item.pinId.isNotBlank()) {
                                                onOpenPinOnMap(item.pinId)
                                            }
                                        },
                                        onEditClick = { editingDiary = item },
                                        onDeleteClick = { deleteTargetDiary = item }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(72.dp)) }
                            }
                        }
                    }
                } else if (page == 1) {
                    DiaryTodoSection(
                        state = houseState,
                        selectedDate = selectedTodoDate,
                        onSelectDate = { selectedTodoDate = it },
                        onToggleTodo = houseViewModel::toggleTodo,
                        onEditTodo = { editingTodo = it },
                        onDeleteTodo = { todo -> houseViewModel.deleteTodo(todo.id) },
                        onClearCompleted = houseViewModel::deleteCompletedTodos
                    )
                } else {
                    BucketListSection(
                        state = bucketState,
                        onSelectStatus = bucketViewModel::setStatusFilter,
                        onSelectCategory = bucketViewModel::setCategoryFilter,
                        onOpenTemplates = { showTemplatePicker = true },
                        onAddCustom = {
                            editingBucketItem = null
                            showBucketEditor = true
                        },
                        onAchieve = { achievingBucketItem = it },
                        onEdit = {
                            editingBucketItem = it
                            showBucketEditor = true
                        },
                        onReopen = { bucketViewModel.reopenItem(it.id) },
                        onDelete = { bucketViewModel.deleteItem(it.id) },
                        onPreviewGallery = { urls, index -> previewGallery = urls to index }
                    )
                }
            }
        }
    }

    if (showTemplatePicker) {
        BucketTemplatePickerSheet(
            existingTitlesLower = bucketState.existingTitlesLower,
            isSaving = bucketState.isSaving,
            progressText = bucketState.uploadProgressText,
            onDismiss = { if (!bucketState.isSaving) showTemplatePicker = false },
            onImport = { selectedTemplates ->
                bucketViewModel.importTemplates(selectedTemplates) {
                    showTemplatePicker = false
                }
            }
        )
    }

    if (showBucketCategoriesDialog) {
        BucketCategoriesManageDialog(
            categories = bucketState.categories,
            isSaving = bucketState.isSaving,
            onDismiss = { if (!bucketState.isSaving) showBucketCategoriesDialog = false },
            onSave = { updated ->
                bucketViewModel.saveCategories(updated) {
                    showBucketCategoriesDialog = false
                }
            }
        )
    }

    if (showBucketEditor) {
        val currentEditBucket = editingBucketItem
        BucketItemEditorDialog(
            categories = bucketState.categories,
            initialItem = currentEditBucket,
            isSaving = bucketState.isSaving,
            onDismiss = {
                if (!bucketState.isSaving) {
                    showBucketEditor = false
                    editingBucketItem = null
                }
            },
            onSave = { title, description, categoryKey, icon ->
                if (currentEditBucket == null) {
                    bucketViewModel.createItem(title, description, categoryKey, icon) {
                        showBucketEditor = false
                    }
                } else {
                    bucketViewModel.updateItem(currentEditBucket.id, title, description, categoryKey, icon) {
                        showBucketEditor = false
                        editingBucketItem = null
                    }
                }
            }
        )
    }

    achievingBucketItem?.let { targetBucket ->
        BucketAchieveDialog(
            item = targetBucket,
            isSaving = bucketState.isSaving,
            progressText = bucketState.uploadProgressText,
            onDismiss = { if (!bucketState.isSaving) achievingBucketItem = null },
            onConfirm = { doneAt, doneNote, existingImages, newUris ->
                bucketViewModel.completeItem(
                    id = targetBucket.id,
                    doneAt = doneAt,
                    doneNote = doneNote,
                    existingImages = existingImages,
                    newImageUris = newUris
                ) {
                    achievingBucketItem = null
                }
            }
        )
    }

    if (showAddTodo || editingTodo != null) {
        val currentEditTodo = editingTodo
        DiaryTodoEditorDialog(
            initialTodo = currentEditTodo,
            defaultDate = selectedTodoDate,
            state = houseState,
            isBusy = houseState.isBusy,
            onDismiss = {
                showAddTodo = false
                editingTodo = null
            },
            onSave = { title, assignee, due, endTime, templateId ->
                if (currentEditTodo == null) {
                    houseViewModel.createTodo(title, assignee, due, endTime, templateId) {
                        showAddTodo = false
                    }
                } else {
                    houseViewModel.updateTodo(currentEditTodo.id, title, assignee, due, endTime, templateId) {
                        editingTodo = null
                    }
                }
            }
        )
    }

    if (showComposer || editingDiary != null) {
        val targetEdit = editingDiary
        DiaryComposerSheet(
            initialDiary = targetEdit,
            isPublishing = state.isPublishing,
            progressText = state.uploadProgressText,
            availablePins = state.availablePins,
            moodTags = state.diaryMoodTags,
            weatherTags = state.diaryWeatherTags,
            voicePlayer = voicePlayer,
            playbackState = voicePlaybackState,
            onDismiss = {
                if (!state.isPublishing) {
                    voicePlayer.stop()
                    showComposer = false
                    editingDiary = null
                }
            },
            onPublish = { content, mood, weather, existingImages, uris, isPrivate, diaryDate, pinId, pinned, existingVoiceUrl, existingVoiceDuration, newVoiceFile, newVoiceDuration ->
                voicePlayer.stop()
                if (targetEdit != null) {
                    viewModel.updateDiary(
                        id = targetEdit.id,
                        content = content,
                        mood = mood,
                        weather = weather,
                        existingImages = existingImages,
                        newImageUris = uris,
                        isPrivate = isPrivate,
                        diaryDate = diaryDate,
                        pinId = pinId,
                        pinned = pinned,
                        existingVoiceUrl = existingVoiceUrl,
                        existingVoiceDuration = existingVoiceDuration,
                        newVoiceFile = newVoiceFile,
                        newVoiceDuration = newVoiceDuration
                    ) {
                        editingDiary = null
                    }
                } else {
                    viewModel.publishDiary(
                        content = content,
                        mood = mood,
                        weather = weather,
                        imageUris = uris,
                        isPrivate = isPrivate,
                        diaryDate = diaryDate,
                        pinId = pinId,
                        pinned = pinned,
                        voiceFile = newVoiceFile,
                        voiceDuration = newVoiceDuration
                    ) { createdId ->
                        showComposer = false
                        viewModel.setFilter(DiaryFilter.ALL)
                        localFocusDiaryId = createdId
                    }
                }
            }
        )
    }

    commentTarget?.let { target ->
        CommentInputDialog(
            replyToName = target.replyToName,
            isSubmitting = state.isSubmittingComment,
            onDismiss = {
                if (!state.isSubmittingComment) {
                    commentTarget = null
                }
            },
            onSubmit = { text, imageUris ->
                viewModel.addComment(
                    diaryId = target.diaryId,
                    content = text,
                    imageUris = imageUris,
                    replyToName = target.replyToName
                ) {
                    commentTarget = null
                }
            }
        )
    }

    deleteTargetComment?.let { comment ->
        AlertDialog(
            onDismissRequest = { deleteTargetComment = null },
            title = { Text("删除评论") },
            text = { Text("确定要删除这条评论吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetComment = null
                        viewModel.deleteComment(comment.id)
                    }
                ) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetComment = null }) { Text(s.cancel) }
            }
        )
    }

    deleteTargetDiary?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTargetDiary = null },
            title = { Text(s.deleteDiaryTitle) },
            text = { Text(s.deleteDiaryMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetDiary = null
                        viewModel.deleteDiary(item.id)
                    }
                ) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetDiary = null }) { Text(s.cancel) }
            }
        )
    }

    previewGallery?.let { (urls, startIndex) ->
        if (urls.isNotEmpty()) {
            val safeInitial = startIndex.coerceIn(0, urls.lastIndex)
            val galleryPagerState = rememberPagerState(
                initialPage = safeInitial,
                pageCount = { urls.size }
            )
            Dialog(
                onDismissRequest = { previewGallery = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.94f))
                ) {
                    HorizontalPager(
                        state = galleryPagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        key(urls[page]) {
                            LivePhotoFullscreenView(
                                imageUrl = urls[page],
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }
                    }
                    if (urls.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${galleryPagerState.currentPage + 1} / ${urls.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = { previewGallery = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "关闭",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryCard(
    item: DiaryFeedItem,
    playbackState: VoicePlaybackState,
    onToggleVoice: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onToggleReaction: (String) -> Unit,
    onCommentClick: (String) -> Unit,
    onDeleteComment: (DiaryCommentUi) -> Unit,
    onPinClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showReactionBar by remember { mutableStateOf(false) }

    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.authorAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.authorAvatarUrl,
                            contentDescription = item.authorName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = item.authorName.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (item.pinned) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "置顶",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (item.isPrivate) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "仅自己可见",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    val displayDateTime = formatDiaryDateTime(item.diaryDate, item.created)
                    val meta = listOf(displayDateTime, item.mood, item.weather)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (item.isMine) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "编辑",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (item.content.isNotBlank()) {
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (item.voiceUrl.isNotBlank()) {
                val voiceKey = "feed_${item.id}"
                val isCurrent = playbackState.activeKey == voiceKey
                DiaryVoicePlayerBar(
                    isCurrent = isCurrent,
                    isPreparing = isCurrent && playbackState.isPreparing,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    positionMs = if (isCurrent) playbackState.positionMs else 0,
                    durationMs = if (isCurrent && playbackState.durationMs > 0) {
                        playbackState.durationMs
                    } else {
                        item.voiceDuration.coerceAtLeast(1) * 1000
                    },
                    durationSec = item.voiceDuration,
                    onClick = onToggleVoice
                )
            }

            if (item.images.isNotEmpty()) {
                ImageGrid(images = item.images, onImageClick = onImageClick)
            }

            if (!item.pinName.isNullOrBlank()) {
                val locText = if (!item.pinCity.isNullOrBlank()) {
                    "📍 ${item.pinName} · ${item.pinCity}"
                } else {
                    "📍 ${item.pinName}"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                        .clickable(enabled = item.pinId.isNotBlank(), onClick = onPinClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = locText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.reactions.forEach { reaction ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (reaction.reactedByMe) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onToggleReaction(reaction.emoji) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${reaction.emoji} ${reaction.count}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reaction.reactedByMe) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Row {
                    IconButton(onClick = { showReactionBar = !showReactionBar }) {
                        Icon(
                            imageVector = Icons.Outlined.AddReaction,
                            contentDescription = "表情回应",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = { onCommentClick("") }) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "评论",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showReactionBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    QUICK_EMOJIS.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(emoji)
                                    showReactionBar = false
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }

            if (item.comments.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.comments.forEach { comment ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCommentClick(comment.authorName) }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                            append(comment.authorName)
                                        }
                                        if (comment.replyToName.isNotBlank()) {
                                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                                append(" 回复 ")
                                            }
                                            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                                append(comment.replyToName)
                                            }
                                        }
                                        append("：")
                                        if (comment.content.isNotBlank()) {
                                            append(comment.content)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (comment.isMine) {
                                    Text(
                                        text = "删除",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { onDeleteComment(comment) }
                                            .padding(start = 8.dp)
                                    )
                                }
                            }
                            if (comment.images.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(comment.images) { idx, imgUrl ->
                                        LiveAwareAsyncImage(
                                            imageUrl = imgUrl,
                                            contentDescription = "评论图片",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { onImageClick(comment.images, idx) }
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
}

@Composable
private fun ImageGrid(
    images: List<String>,
    onImageClick: (List<String>, Int) -> Unit
) {
    if (images.size == 1) {
        LiveAwareAsyncImage(
            imageUrl = images.first(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(4f / 3f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onImageClick(images, 0) }
        )
        return
    }

    val columns = if (images.size == 4) 2 else 3
    val rows = images.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEachIndexed { rowIdx, rowUrls ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowUrls.forEachIndexed { colIdx, url ->
                    val globalIdx = rowIdx * columns + colIdx
                    LiveAwareAsyncImage(
                        imageUrl = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onImageClick(images, globalIdx) }
                    )
                }
                repeat(columns - rowUrls.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryComposerSheet(
    initialDiary: DiaryFeedItem? = null,
    isPublishing: Boolean,
    progressText: String?,
    availablePins: List<PinSummary>,
    moodTags: List<String>,
    weatherTags: List<String>,
    voicePlayer: DiaryVoicePlayer,
    playbackState: VoicePlaybackState,
    onDismiss: () -> Unit,
    onPublish: (
        content: String,
        mood: String,
        weather: String,
        existingImages: List<String>,
        uris: List<Uri>,
        isPrivate: Boolean,
        diaryDate: String,
        pinId: String,
        pinned: Boolean,
        existingVoiceUrl: String,
        existingVoiceDuration: Int,
        newVoiceFile: File?,
        newVoiceDuration: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val activeMoods = moodTags.ifEmpty { DIARY_MOODS }
    val activeWeathers = weatherTags.ifEmpty { DIARY_WEATHERS }
    var content by remember(initialDiary?.id) { mutableStateOf(initialDiary?.content.orEmpty()) }
    var selectedMood by remember(initialDiary?.id) {
        mutableStateOf(initialDiary?.mood?.takeIf { it.isNotBlank() } ?: activeMoods.first())
    }
    var selectedWeather by remember(initialDiary?.id) {
        mutableStateOf(initialDiary?.weather?.takeIf { it.isNotBlank() } ?: activeWeathers.first())
    }
    var existingImages by remember(initialDiary?.id) { mutableStateOf(initialDiary?.images.orEmpty()) }
    var selectedUris by remember(initialDiary?.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var isPrivate by remember(initialDiary?.id) { mutableStateOf(initialDiary?.isPrivate ?: false) }
    var pinned by remember(initialDiary?.id) { mutableStateOf(initialDiary?.pinned ?: false) }
    var selectedPinId by remember(initialDiary?.id) { mutableStateOf(initialDiary?.pinId.orEmpty()) }
    var selectedDateStr by remember(initialDiary?.id) {
        mutableStateOf(
            initialDiary?.diaryDate?.take(10)?.takeIf { it.length == 10 }
                ?: LocalDate.now().toString()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    // 语音状态
    var existingVoiceUrl by remember(initialDiary?.id) { mutableStateOf(initialDiary?.voiceUrl.orEmpty()) }
    var existingVoiceDuration by remember(initialDiary?.id) { mutableIntStateOf(initialDiary?.voiceDuration ?: 0) }
    var newVoiceFile by remember(initialDiary?.id) { mutableStateOf<File?>(null) }
    var newVoiceDuration by remember(initialDiary?.id) { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var amplitudeBars by remember { mutableStateOf(List(16) { 0.15f }) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val recorder = remember { DiaryVoiceRecorder(context) }

    val startRecordingAction = remember(recorder, voicePlayer) {
        {
            voicePlayer.stop()
            voiceError = null
            recorder.start()
                .onSuccess {
                    recordingSeconds = 0
                    amplitudeBars = List(16) { 0.15f }
                    isRecording = true
                }
                .onFailure {
                    voiceError = "无法启动录音，请检查麦克风是否被占用"
                }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingAction()
        } else {
            voiceError = "需要麦克风权限才能录制语音日记"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        while (isRecording) {
            recordingSeconds = recorder.elapsedSeconds()
            val amp = recorder.normalizedAmplitude().coerceAtLeast(0.12f)
            amplitudeBars = amplitudeBars.drop(1) + amp
            if (recordingSeconds >= MAX_DIARY_VOICE_SECONDS) {
                val res = recorder.stop()
                isRecording = false
                if (res != null) {
                    runCatching { newVoiceFile?.delete() }
                    newVoiceFile = res.first
                    newVoiceDuration = res.second
                    existingVoiceUrl = ""
                    existingVoiceDuration = 0
                }
                break
            }
            delay(120L)
        }
    }

    val totalImageCount = existingImages.size + selectedUris.size

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (9 - existingImages.size).coerceAtLeast(0)
            selectedUris = (selectedUris + uris).distinct().take(remaining)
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 顶部标题 + 右侧日期胶囊
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialDiary == null) s.writeDiary else s.editDiary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(enabled = !isPublishing) { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = selectedDateStr,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 正文输入框
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text(s.diaryContentLabel) },
                shape = RoundedCornerShape(16.dp),
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            // 照片横滑区：已选照片 + 方形「+ 添加照片」方块
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                existingImages.forEach { url ->
                    Box(modifier = Modifier.size(76.dp)) {
                        LiveAwareAsyncImage(
                            imageUrl = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .clickable(enabled = !isPublishing) {
                                    existingImages = existingImages.filterNot { it == url }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "移除",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                selectedUris.forEach { uri ->
                    Box(modifier = Modifier.size(76.dp)) {
                        LiveAwareLocalImage(
                            uri = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .clickable(enabled = !isPublishing) {
                                    selectedUris = selectedUris.filterNot { it == uri }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "移除",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                if (totalImageCount < 9) {
                    Column(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !isPublishing) {
                                multiPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "添加照片",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalImageCount/9",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 语音日记区（每篇最多 1 段，最长 3 分钟）
            val activeDraftSource = newVoiceFile?.absolutePath ?: existingVoiceUrl
            val activeDraftDuration = if (newVoiceFile != null) newVoiceDuration else existingVoiceDuration
            val draftVoiceKey = "composer_${initialDiary?.id ?: "new"}_${activeDraftSource}"
            val isDraftPlaying = playbackState.activeKey == draftVoiceKey && playbackState.isPlaying
            val isDraftPreparing = playbackState.activeKey == draftVoiceKey && playbackState.isPreparing

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                            Text(
                                text = "正在录音 ${formatVoiceDuration(recordingSeconds)} / ${formatVoiceDuration(MAX_DIARY_VOICE_SECONDS)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = {
                                    recorder.cancel()
                                    isRecording = false
                                    recordingSeconds = 0
                                }
                            ) {
                                Text("取消")
                            }
                            Button(
                                onClick = {
                                    val res = recorder.stop()
                                    isRecording = false
                                    if (res == null) {
                                        voiceError = "录音时间太短，请再试一次"
                                    } else {
                                        voiceError = null
                                        runCatching { newVoiceFile?.delete() }
                                        newVoiceFile = res.first
                                        newVoiceDuration = res.second
                                        existingVoiceUrl = ""
                                        existingVoiceDuration = 0
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("完成", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        amplitudeBars.forEach { amp ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((4.dp + 16.dp * amp))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                } else if (activeDraftSource.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable(enabled = !isPublishing) {
                                    voicePlayer.toggle(
                                        key = draftVoiceKey,
                                        source = activeDraftSource,
                                        fallbackDurationSec = activeDraftDuration
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDraftPreparing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isDraftPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (isDraftPlaying) "暂停试听" else "试听语音",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isDraftPlaying) "正在试听..." else "语音已就绪（点击试听）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formatVoiceDuration(activeDraftDuration.coerceAtLeast(1)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        TextButton(
                            onClick = {
                                voicePlayer.stop()
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startRecordingAction()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            enabled = !isPublishing
                        ) {
                            Text("重录")
                        }
                        IconButton(
                            onClick = {
                                voicePlayer.stop()
                                runCatching { newVoiceFile?.delete() }
                                newVoiceFile = null
                                newVoiceDuration = 0
                                existingVoiceUrl = ""
                                existingVoiceDuration = 0
                            },
                            enabled = !isPublishing
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "移除语音",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "语音日记（最长 3 分钟）",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startRecordingAction()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !isPublishing,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("开始录音", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                voiceError?.let { errText ->
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // 分组标签卡片（心情 / 天气 / 关联足迹）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "心情",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeMoods.forEach { m ->
                            SelectableChip(
                                text = m,
                                selected = selectedMood == m,
                                unselectedContainerColor = MaterialTheme.colorScheme.surface,
                                onClick = { selectedMood = m }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "天气",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeWeathers.forEach { w ->
                            SelectableChip(
                                text = w,
                                selected = selectedWeather == w,
                                unselectedContainerColor = MaterialTheme.colorScheme.surface,
                                onClick = { selectedWeather = w }
                            )
                        }
                    }
                }

                if (availablePins.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "足迹",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(34.dp)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableChip(
                                text = s.noLinkPin,
                                selected = selectedPinId.isBlank(),
                                unselectedContainerColor = MaterialTheme.colorScheme.surface,
                                onClick = { selectedPinId = "" }
                            )
                            availablePins.forEach { pin ->
                                val label = if (pin.city.isNotBlank()) "${pin.name} · ${pin.city}" else pin.name
                                SelectableChip(
                                    text = "📍 $label",
                                    selected = selectedPinId == pin.id,
                                    unselectedContainerColor = MaterialTheme.colorScheme.surface,
                                    onClick = {
                                        selectedPinId = if (selectedPinId == pin.id) "" else pin.id
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 权限与置顶设置卡
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(s.privateOnly, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("置顶这篇日记", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }

            Button(
                onClick = {
                    val existingTime = initialDiary?.diaryDate?.trim().orEmpty()
                        .let { raw ->
                            if (raw.length >= 16 && raw[10] == ' ') raw.substring(11, 16) else ""
                        }
                    val timeStr = existingTime.ifBlank {
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    }
                    onPublish(
                        content,
                        selectedMood,
                        selectedWeather,
                        existingImages,
                        selectedUris,
                        isPrivate,
                        "$selectedDateStr $timeStr",
                        selectedPinId,
                        pinned,
                        existingVoiceUrl,
                        existingVoiceDuration,
                        newVoiceFile,
                        newVoiceDuration
                    )
                },
                enabled = !isPublishing && !isRecording,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(progressText ?: s.publishDiaryBtn)
            }
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now()
        val todayMaxUtcMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val initialMillis = runCatching {
            LocalDate.parse(selectedDateStr)
                .let { if (it.isAfter(today)) today else it }
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayMaxUtcMillis
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year <= today.year
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            selectedDateStr = (if (picked.isAfter(today)) today else picked).toString()
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DiaryVoicePlayerBar(
    isCurrent: Boolean,
    isPreparing: Boolean,
    isPlaying: Boolean,
    positionMs: Int,
    durationMs: Int,
    durationSec: Int,
    onClick: () -> Unit
) {
    val safeTotalMs = durationMs.coerceAtLeast(1000)
    val progress = if (isCurrent) {
        (positionMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val totalLabel = formatVoiceDuration(
        (if (durationSec > 0) durationSec else (safeTotalMs + 500) / 1000).coerceAtLeast(1)
    )
    val timeLabel = if (isCurrent && (isPlaying || positionMs > 0)) {
        "${formatVoiceDuration(positionMs / 1000)} / $totalLabel"
    } else {
        totalLabel
    }
    val barHeights = remember {
        listOf(0.35f, 0.65f, 0.90f, 0.50f, 0.80f, 0.45f, 0.95f, 0.60f, 0.40f, 0.85f, 0.55f, 0.75f, 0.45f, 0.70f, 0.35f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isCurrent) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                }
            )
            .border(
                width = 1.dp,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (isPreparing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "暂停语音" else "播放语音",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            barHeights.forEachIndexed { idx, ratio ->
                val barFraction = (idx + 1).toFloat() / barHeights.size.toFloat()
                val filled = isCurrent && barFraction <= progress
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((4.dp + 14.dp * ratio))
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (filled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                )
            }
        }

        Text(
            text = timeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (isCurrent) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun SelectableChip(
    text: String,
    selected: Boolean,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else unselectedContainerColor
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CommentInputDialog(
    replyToName: String = "",
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String, List<Uri>) -> Unit
) {
    val s = LocalAppStrings.current
    var text by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = (selectedUris + uris).distinct().take(3)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (replyToName.isNotBlank()) "回复 $replyToName" else s.writeCommentTitle)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    label = {
                        Text(if (replyToName.isNotBlank()) "回复 $replyToName..." else s.commentPlaceholder)
                    },
                    enabled = !isSubmitting,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSubmitting && selectedUris.size < 3
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(String.format(s.addCommentImagesFmt, selectedUris.size))
                    }
                }
                if (selectedUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedUris) { uri ->
                            Box(modifier = Modifier.size(64.dp)) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { selectedUris = selectedUris - uri },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "移除",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(text, selectedUris) },
                enabled = !isSubmitting && (text.isNotBlank() || selectedUris.isNotEmpty())
            ) {
                Text(if (isSubmitting) "发送中..." else s.send)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) { Text(s.cancel) }
        }
    )
}

private fun formatDiaryDateTime(diaryDate: String, created: String): String {
    val trimmed = diaryDate.trim()
    if (Regex("""^\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}""").containsMatchIn(trimmed)) {
        return trimmed.take(16)
    }
    val datePart = trimmed.take(10).ifBlank { created.take(10) }
    val timePart = runCatching {
        val raw = created.trim()
        if (raw.length >= 19) {
            val normalized = raw.replace(' ', 'T').let {
                if (it.endsWith("Z") || it.contains("+")) it else "${it}Z"
            }
            val instant = Instant.parse(normalized)
            val local = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
            local.format(DateTimeFormatter.ofPattern("HH:mm"))
        } else {
            ""
        }
    }.getOrDefault("")
    return if (timePart.isNotBlank() && datePart.isNotBlank()) "$datePart $timePart" else datePart
}
