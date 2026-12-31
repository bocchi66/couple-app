package com.er.forever.feature.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.core.i18n.AppStrings
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import com.er.forever.core.ui.component.LiveAwareAsyncImage
import com.er.forever.core.ui.component.LivePhotoFullscreenView
import com.er.forever.feature.diary.AlbumMonthGroup
import com.er.forever.feature.diary.AlbumPhotoItem
import com.er.forever.feature.diary.AlbumPhotoSource
import com.er.forever.feature.diary.DiaryViewModel

private enum class AlbumFilter {
    ALL,
    DIARY,
    PIN,
    BUCKET;

    fun label(s: AppStrings): String = when (this) {
        ALL -> s.albumFilterAll
        DIARY -> s.albumFilterDiary
        PIN -> s.albumFilterPin
        BUCKET -> "清单"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    onBack: () -> Unit,
    onOpenDiary: (String) -> Unit = {},
    onOpenPin: (String) -> Unit = {},
    onOpenBucket: (String) -> Unit = {},
    viewModel: DiaryViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var previewPhoto by remember { mutableStateOf<AlbumPhotoItem?>(null) }
    var filter by remember { mutableStateOf(AlbumFilter.ALL) }

    val filteredGroups = remember(state.albumGroups, filter) {
        if (filter == AlbumFilter.ALL) {
            state.albumGroups
        } else {
            val targetSource = when (filter) {
                AlbumFilter.DIARY -> AlbumPhotoSource.DIARY
                AlbumFilter.PIN -> AlbumPhotoSource.PIN
                AlbumFilter.BUCKET -> AlbumPhotoSource.BUCKET
                AlbumFilter.ALL -> AlbumPhotoSource.DIARY
            }
            state.albumGroups.mapNotNull { group ->
                val photos = group.photos.filter { it.sourceType == targetSource }
                if (photos.isEmpty()) null else AlbumMonthGroup(monthLabel = group.monthLabel, photos = photos)
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = s.albumTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = s.back
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                windowInsets = WindowInsets(0)
            )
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
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlbumFilter.entries.forEach { item ->
                    LiquidGlassChip(
                        selected = filter == item,
                        label = item.label(s),
                        onClick = { filter = item }
                    )
                }
            }

            if (filteredGroups.isEmpty()) {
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
                            text = s.albumEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 12.dp,
                        end = 20.dp,
                        bottom = 12.dp + LocalLiquidGlassBottomPadding.current
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(filteredGroups, key = { it.monthLabel }) { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${group.monthLabel}（${group.photos.size} 张）",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val rows = group.photos.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { rowPhotos ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowPhotos.forEach { photo ->
                                        LiveAwareAsyncImage(
                                            imageUrl = photo.url,
                                            contentDescription = photo.date,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { previewPhoto = photo }
                                        )
                                    }
                                    repeat(3 - rowPhotos.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
        }
    }

    previewPhoto?.let { photo ->
        Dialog(
            onDismissRequest = { previewPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
            ) {
                LivePhotoFullscreenView(
                    imageUrl = photo.url,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { previewPhoto = null },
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
                val canJump = photo.sourceId.isNotBlank()
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(enabled = canJump) {
                            val targetId = photo.sourceId
                            val sourceType = photo.sourceType
                            previewPhoto = null
                            onBack()
                            when (sourceType) {
                                AlbumPhotoSource.DIARY -> onOpenDiary(targetId)
                                AlbumPhotoSource.PIN -> onOpenPin(targetId)
                                AlbumPhotoSource.BUCKET -> onOpenBucket(targetId)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = listOf(photo.date, photo.sourceLabel).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        )
                        if (canJump) {
                            Text(
                                text = when (photo.sourceType) {
                                    AlbumPhotoSource.DIARY -> s.viewDiaryJump
                                    AlbumPhotoSource.PIN -> s.viewPinJump
                                    AlbumPhotoSource.BUCKET -> "查看清单 ›"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (photo.caption.isNotBlank()) {
                        Text(
                            text = photo.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
