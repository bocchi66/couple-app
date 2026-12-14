package com.er.forever.feature.diary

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.core.ui.component.LiveAwareAsyncImage
import com.er.forever.core.ui.component.LiveAwareLocalImage
import com.er.forever.core.ui.component.LivePhotoFullscreenView
import com.er.forever.feature.album.AlbumScreen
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onOpenPinOnMap: (String) -> Unit = {},
    focusDiaryId: String? = null,
    onFocusDiaryConsumed: () -> Unit = {},
    viewModel: DiaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showAlbum by remember { mutableStateOf(false) }
    var localFocusDiaryId by remember { mutableStateOf<String?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var editingDiary by remember { mutableStateOf<DiaryFeedItem?>(null) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var commentTargetDiaryId by remember { mutableStateOf<String?>(null) }
    var deleteTargetDiary by remember { mutableStateOf<DiaryFeedItem?>(null) }

    DisposableEffect(Unit) {
        viewModel.startRealtime()
        onDispose { viewModel.stopRealtime() }
    }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.errorMessage ?: state.message
        if (!text.isNullOrBlank()) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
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
            viewModel = viewModel
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    if (isSearching) {
                        TextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("搜索内容、日期、心情...") },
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
                    } else {
                        Text(
                            text = "日记",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    if (isSearching) {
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
                        IconButton(
                            onClick = { viewModel.refresh() },
                            enabled = !state.isRefreshing
                        ) {
                            if (state.isRefreshing) {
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
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets(0)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Outlined.Edit, contentDescription = "写日记")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiaryFilter.entries.forEach { filter ->
                    val selected = state.filter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { viewModel.setFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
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
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = if (state.searchQuery.isNotBlank()) {
                                "没有找到包含「${state.searchQuery.trim()}」的日记。"
                            } else {
                                "还没有日记，点击右下角写下今天的故事吧。"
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
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        DiaryCard(
                            item = item,
                            onImageClick = { previewImageUrl = it },
                            onToggleReaction = { emoji -> viewModel.toggleReaction(item.id, emoji) },
                            onCommentClick = { commentTargetDiaryId = item.id },
                            onDeleteComment = { commentId -> viewModel.deleteComment(commentId) },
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
            onDismiss = {
                if (!state.isPublishing) {
                    showComposer = false
                    editingDiary = null
                }
            },
            onPublish = { content, mood, weather, existingImages, uris, isPrivate, diaryDate, pinId ->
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
                        pinId = pinId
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
                        pinId = pinId
                    ) {
                        showComposer = false
                    }
                }
            }
        )
    }

    commentTargetDiaryId?.let { diaryId ->
        CommentInputDialog(
            onDismiss = { commentTargetDiaryId = null },
            onSubmit = { text, imageUris ->
                viewModel.addComment(diaryId, text, imageUris) {
                    commentTargetDiaryId = null
                }
            }
        )
    }

    deleteTargetDiary?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTargetDiary = null },
            title = { Text("删除这篇日记？") },
            text = { Text("删除后将同时移除它的评论与回应。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetDiary = null
                        viewModel.deleteDiary(item.id)
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetDiary = null }) { Text("取消") }
            }
        )
    }

    previewImageUrl?.let { url ->
        Dialog(
            onDismissRequest = { previewImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
            ) {
                LivePhotoFullscreenView(
                    imageUrl = url,
                    contentDescription = null,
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

@Composable
private fun DiaryCard(
    item: DiaryFeedItem,
    onImageClick: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onCommentClick: () -> Unit,
    onDeleteComment: (String) -> Unit,
    onPinClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showReactionBar by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    IconButton(onClick = onCommentClick) {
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
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (comment.content.isNotBlank()) {
                                        "${comment.authorName}：${comment.content}"
                                    } else {
                                        "${comment.authorName}："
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
                                            .clickable { onDeleteComment(comment.id) }
                                            .padding(start = 8.dp)
                                    )
                                }
                            }
                            if (comment.images.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(comment.images) { imgUrl ->
                                        LiveAwareAsyncImage(
                                            imageUrl = imgUrl,
                                            contentDescription = "评论图片",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { onImageClick(imgUrl) }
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
    onImageClick: (String) -> Unit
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
                .clickable { onImageClick(images.first()) }
        )
        return
    }

    val columns = if (images.size == 4) 2 else 3
    val rows = images.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowUrls ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowUrls.forEach { url ->
                    LiveAwareAsyncImage(
                        imageUrl = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onImageClick(url) }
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
    onDismiss: () -> Unit,
    onPublish: (
        content: String,
        mood: String,
        weather: String,
        existingImages: List<String>,
        uris: List<Uri>,
        isPrivate: Boolean,
        diaryDate: String,
        pinId: String
    ) -> Unit
) {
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
    var selectedPinId by remember(initialDiary?.id) { mutableStateOf(initialDiary?.pinId.orEmpty()) }
    var selectedDateStr by remember(initialDiary?.id) {
        mutableStateOf(
            initialDiary?.diaryDate?.take(10)?.takeIf { it.length == 10 }
                ?: LocalDate.now().toString()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val totalImageCount = existingImages.size + selectedUris.size

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (9 - existingImages.size).coerceAtLeast(0)
            selectedUris = (selectedUris + uris).distinct().take(remaining)
        }
    }

    val liveDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialDiary == null) "写日记" else "修改日记",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("记录今天发生的小事...") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeMoods.forEach { m ->
                    SelectableChip(
                        text = m,
                        selected = selectedMood == m,
                        onClick = { selectedMood = m }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeWeathers.forEach { w ->
                    SelectableChip(
                        text = w,
                        selected = selectedWeather == w,
                        onClick = { selectedWeather = w }
                    )
                }
            }

            if (availablePins.isNotEmpty()) {
                Text(
                    text = "关联足迹地点（可选）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        text = "不关联",
                        selected = selectedPinId.isBlank(),
                        onClick = { selectedPinId = "" }
                    )
                    availablePins.forEach { pin ->
                        val label = if (pin.city.isNotBlank()) "${pin.name} · ${pin.city}" else pin.name
                        SelectableChip(
                            text = "📍 $label",
                            selected = selectedPinId == pin.id,
                            onClick = {
                                selectedPinId = if (selectedPinId == pin.id) "" else pin.id
                            }
                        )
                    }
                }
            }

            if (existingImages.isNotEmpty() || selectedUris.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    existingImages.forEach { url ->
                        Box(modifier = Modifier.size(72.dp)) {
                            LiveAwareAsyncImage(
                                imageUrl = url,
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
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable {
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
                        Box(modifier = Modifier.size(72.dp)) {
                            LiveAwareLocalImage(
                                uri = uri,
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
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable {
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
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        multiPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isPublishing && totalImageCount < 9,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("添加照片 ($totalImageCount/9)", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        liveDocPicker.launch(arrayOf("image/*"))
                    },
                    enabled = !isPublishing && totalImageCount < 9,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("选实况原图", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "小米等机型拍的实况照片请从「选实况原图」选择，防止系统相册剥离动态视频",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("仅自己可见", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "发布日期：$selectedDateStr",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "点击修改",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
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
                        selectedPinId
                    )
                },
                enabled = !isPublishing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(progressText ?: "发布日记")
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
private fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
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
    onDismiss: () -> Unit,
    onSubmit: (String, List<Uri>) -> Unit
) {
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
        title = { Text("写评论") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    label = { Text("想说点什么...") },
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
                        enabled = selectedUris.size < 3
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("添加图片 (${selectedUris.size}/3)")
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
                enabled = text.isNotBlank() || selectedUris.isNotEmpty()
            ) {
                Text("发送")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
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
