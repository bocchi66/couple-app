package com.er.forever.feature.bucket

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.er.forever.core.model.BucketCategoryItem
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.ui.component.EmojiPickerField
import com.er.forever.core.ui.component.LiveAwareAsyncImage
import com.er.forever.core.ui.component.LiveAwareLocalImage
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun BucketListSection(
    state: BucketUiState,
    onSelectStatus: (BucketStatusFilter) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenTemplates: () -> Unit,
    onAddCustom: () -> Unit,
    onAchieve: (BucketItemUi) -> Unit,
    onEdit: (BucketItemUi) -> Unit,
    onReopen: (BucketItemUi) -> Unit,
    onDelete: (BucketItemUi) -> Unit,
    onPreviewGallery: (List<String>, Int) -> Unit
) {
    var confirmReopenItem by remember { mutableStateOf<BucketItemUi?>(null) }
    var confirmDeleteItem by remember { mutableStateOf<BucketItemUi?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 状态筛选（全部 / 待实现 / 已完成）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BucketStatusFilter.entries.forEach { filter ->
                LiquidGlassChip(
                    selected = state.statusFilter == filter,
                    label = filter.label,
                    onClick = { onSelectStatus(filter) }
                )
            }
        }

        // 主题分类筛选
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassChip(
                selected = state.categoryFilterKey == null,
                label = "全部主题",
                onClick = { onSelectCategory(null) }
            )
            state.categories.forEach { cat ->
                val selected = state.categoryFilterKey?.equals(cat.key, ignoreCase = true) == true
                LiquidGlassChip(
                    selected = selected,
                    label = "${cat.emoji} ${cat.label}",
                    onClick = {
                        onSelectCategory(if (selected) null else cat.key)
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 8.dp,
                end = 20.dp,
                bottom = 84.dp + LocalLiquidGlassBottomPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "bucket_progress") {
                BucketProgressCard(
                    doneCount = state.doneCount,
                    totalCount = state.totalCount
                )
            }

            if (state.totalCount == 0) {
                item(key = "bucket_empty_onboarding") {
                    Card(
                        modifier = erCardModifier(Modifier.fillMaxWidth()),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = "🎯", fontSize = 36.sp)
                            Text(
                                text = "开启你们的恋爱清单",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "记录那些不限日期、值得一起完成的小事与大梦想，每实现一件就传张合影打卡纪念吧。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenTemplates,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("从精选模板库挑选 (${CURATED_BUCKET_TEMPLATES.size} 项)")
                            }
                            OutlinedButton(
                                onClick = onAddCustom,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("自定义添加目标")
                            }
                        }
                    }
                }
            } else if (state.filteredItems.isEmpty()) {
                item(key = "bucket_filtered_empty") {
                    Card(
                        modifier = erCardModifier(Modifier.fillMaxWidth()),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                    ) {
                        Text(
                            text = "当前筛选下暂无清单目标",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.filteredItems, key = { it.id }) { item ->
                    BucketItemCard(
                        item = item,
                        onAchieve = { onAchieve(item) },
                        onEdit = { onEdit(item) },
                        onReopen = { confirmReopenItem = item },
                        onDelete = { confirmDeleteItem = item },
                        onPreviewImage = { idx -> onPreviewGallery(item.images, idx) }
                    )
                }
            }
        }
    }

    confirmReopenItem?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmReopenItem = null },
            title = { Text("恢复为待实现？") },
            text = { Text("将会取消「${target.title}」的完成状态并清空关联的纪念照片，确定继续吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReopenItem = null
                        onReopen(target)
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReopenItem = null }) { Text("取消") }
            }
        )
    }

    confirmDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteItem = null },
            title = { Text("删除清单目标") },
            text = { Text("确定要删除「${target.title}」吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteItem = null
                        onDelete(target)
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteItem = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun BucketProgressCard(
    doneCount: Int,
    totalCount: Int
) {
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
    val percent = (progress * 100).toInt()
    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "已完成 $doneCount / $totalCount 件事",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (totalCount == 0) {
                        "一起写下属于你们的愿望吧"
                    } else if (doneCount == totalCount) {
                        "太棒了，当前清单已全部达成 🎉"
                    } else {
                        "完成度 $percent%，还有 ${totalCount - doneCount} 个约定在路上"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun BucketItemCard(
    item: BucketItemUi,
    onAchieve: () -> Unit,
    onEdit: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
    onPreviewImage: (Int) -> Unit
) {
    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (item.done) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = item.icon, fontSize = 22.sp)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.done) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "✨ 已达成",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${item.categoryEmoji} ${item.categoryLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.done && item.doneAt.isNotBlank()) {
                            Text(
                                text = "· 达成于 ${item.doneAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!item.done) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onAchieve)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "去打卡",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            if (item.done && item.doneNote.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.doneNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (item.images.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(item.images) { idx, url ->
                        LiveAwareAsyncImage(
                            imageUrl = url,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onPreviewImage(idx) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.done) {
                    TextButton(
                        onClick = onAchieve,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("改纪念照/感言", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onReopen,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("撤回", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "编辑",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BucketTemplatePickerSheet(
    existingTitlesLower: Set<String>,
    isSaving: Boolean,
    progressText: String?,
    onDismiss: () -> Unit,
    onImport: (List<BucketTemplate>) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<BucketCategory?>(null) }
    var pickedTitles by remember { mutableStateOf<Set<String>>(emptySet()) }

    val visibleTemplates = remember(selectedCategory) {
        if (selectedCategory == null) CURATED_BUCKET_TEMPLATES
        else CURATED_BUCKET_TEMPLATES.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "精选恋爱清单模板库",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "勾选喜欢的约定一键加入你们的清单",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allSelected = selectedCategory == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (allSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { selectedCategory = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "全部 (${CURATED_BUCKET_TEMPLATES.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BucketCategory.entries.forEach { cat ->
                    val sel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (sel) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${cat.emoji} ${cat.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleTemplates, key = { it.title }) { tpl ->
                    val alreadyAdded = tpl.title.trim().lowercase() in existingTitlesLower
                    val checked = tpl.title in pickedTitles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    alreadyAdded -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    checked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                            )
                            .border(
                                width = if (checked) 1.5.dp else 0.dp,
                                color = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = !alreadyAdded && !isSaving) {
                                pickedTitles = if (checked) pickedTitles - tpl.title else pickedTitles + tpl.title
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = tpl.icon, fontSize = 22.sp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (alreadyAdded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (alreadyAdded) {
                            Text(
                                text = "已添加",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (checked) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (checked) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val selectedList = CURATED_BUCKET_TEMPLATES.filter { it.title in pickedTitles }
                    onImport(selectedList)
                },
                enabled = !isSaving && pickedTitles.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(progressText ?: "一键加入所选 (${pickedTitles.size})")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BucketItemEditorDialog(
    categories: List<BucketCategoryItem>,
    initialItem: BucketItemUi? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, categoryKey: String, icon: String) -> Unit
) {
    val safeCategories = categories.ifEmpty { PersonalizationDefaults.DEFAULT_BUCKET_CATEGORIES }
    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialItem?.description.orEmpty()) }
    var categoryKey by remember {
        mutableStateOf(
            initialItem?.categoryKey?.takeIf { key ->
                safeCategories.any { it.key.equals(key, ignoreCase = true) }
            } ?: safeCategories.first().key
        )
    }
    var icon by remember { mutableStateOf(initialItem?.icon ?: "💕") }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (initialItem == null) "新增恋爱目标" else "编辑恋爱目标") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("想一起完成的事") },
                    placeholder = { Text("例如：养第一只宠物、一起看海边日出") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 200) description = it },
                    label = { Text("补充细节（可选）") },
                    placeholder = { Text("写下期待或小计划...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("主题分类", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        safeCategories.forEach { cat ->
                            val sel = cat.key.equals(categoryKey, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (sel) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    )
                                    .border(
                                        width = if (sel) 1.dp else 0.dp,
                                        color = if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { categoryKey = cat.key }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${cat.emoji} ${cat.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                EmojiPickerField(
                    label = "选择图标",
                    selectedEmoji = icon,
                    onEmojiSelected = { icon = it },
                    defaultCategoryIndex = 4
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, description, categoryKey, icon) },
                enabled = !isSaving && title.isNotBlank()
            ) {
                Text(if (isSaving) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        }
    )
}

@Composable
fun BucketCategoriesManageDialog(
    categories: List<BucketCategoryItem>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<BucketCategoryItem>) -> Unit
) {
    var items by remember {
        mutableStateOf(categories.ifEmpty { PersonalizationDefaults.DEFAULT_BUCKET_CATEGORIES })
    }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("自定义主题分类")
                TextButton(
                    onClick = { items = PersonalizationDefaults.DEFAULT_BUCKET_CATEGORIES },
                    enabled = !isSaving
                ) {
                    Text("恢复默认", style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "可自由修改、删除或新增主题（双人云端同步，最多 12 个）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = item.emoji.ifBlank { "✨" }, fontSize = 20.sp)
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { editingIndex = idx },
                                enabled = !isSaving,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "编辑分类",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (items.size > 1) {
                                        items = items.toMutableList().apply { removeAt(idx) }
                                    }
                                },
                                enabled = !isSaving && items.size > 1,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "删除分类",
                                    tint = if (items.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    enabled = !isSaving && items.size < 12,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (items.size >= 12) "已达上限 (12 个)" else "新增主题分类")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(items) },
                enabled = !isSaving && items.isNotEmpty()
            ) {
                Text(if (isSaving) "同步中..." else "保存并同步")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        }
    )

    val activeEditIdx = editingIndex
    if (activeEditIdx != null && activeEditIdx in items.indices) {
        val current = items[activeEditIdx]
        var label by remember(activeEditIdx) { mutableStateOf(current.label) }
        var emoji by remember(activeEditIdx) { mutableStateOf(current.emoji.ifBlank { "✨" }) }
        AlertDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("编辑主题分类") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { if (it.length <= 12) label = it },
                        label = { Text("分类名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EmojiPickerField(
                        label = "选择主题图标",
                        selectedEmoji = emoji,
                        onEmojiSelected = { emoji = it },
                        defaultCategoryIndex = 4
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = label.trim()
                        if (trimmed.isNotBlank()) {
                            items = items.toMutableList().apply {
                                set(activeEditIdx, current.copy(label = trimmed, emoji = emoji))
                            }
                            editingIndex = null
                        }
                    },
                    enabled = label.isNotBlank()
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { editingIndex = null }) { Text("取消") }
            }
        )
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("✨") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("新增主题分类") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { if (it.length <= 12) label = it },
                        label = { Text("分类名称") },
                        placeholder = { Text("例如：心愿美食、周年特别") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EmojiPickerField(
                        label = "选择主题图标",
                        selectedEmoji = emoji,
                        onEmojiSelected = { emoji = it },
                        defaultCategoryIndex = 4
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = label.trim()
                        if (trimmed.isNotBlank()) {
                            val newKey = "custom_${System.currentTimeMillis().toString(36)}"
                            items = items + BucketCategoryItem(key = newKey, emoji = emoji, label = trimmed)
                            showAddDialog = false
                        }
                    },
                    enabled = label.isNotBlank()
                ) { Text("添加") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BucketAchieveDialog(
    item: BucketItemUi,
    isSaving: Boolean,
    progressText: String?,
    onDismiss: () -> Unit,
    onConfirm: (doneAt: String, doneNote: String, existingImages: List<String>, newUris: List<Uri>) -> Unit
) {
    val today = LocalDate.now()
    var doneAt by remember(item.id) {
        mutableStateOf(item.doneAt.takeIf { it.length == 10 } ?: today.toString())
    }
    var doneNote by remember(item.id) { mutableStateOf(item.doneNote) }
    var existingImages by remember(item.id) { mutableStateOf(item.images) }
    var newUris by remember(item.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val totalCount = existingImages.size + newUris.size
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (3 - existingImages.size).coerceAtLeast(0)
            newUris = (newUris + uris).distinct().take(remaining)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = item.icon, fontSize = 22.sp)
                Text(text = "达成这份约定！", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                // 达成日期
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable(enabled = !isSaving) { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        Text("达成日期：$doneAt", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("修改", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }

                // 纪念感言
                OutlinedTextField(
                    value = doneNote,
                    onValueChange = { if (it.length <= 500) doneNote = it },
                    label = { Text("纪念感言（可选）") },
                    placeholder = { Text("记录下这一刻的心情与故事...") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )

                // 纪念照片（最多 3 张）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "纪念照片 ($totalCount/3)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable(enabled = !isSaving) {
                                            existingImages = existingImages - url
                                        },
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
                        newUris.forEach { uri ->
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
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable(enabled = !isSaving) {
                                            newUris = newUris - uri
                                        },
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
                        if (totalCount < 3) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable(enabled = !isSaving) {
                                        picker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = "上传纪念照",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(doneAt, doneNote, existingImages, newUris) },
                enabled = !isSaving
            ) {
                Text(progressText ?: if (item.done) "保存修改" else "确认达成 🎉")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        }
    )

    if (showDatePicker) {
        val todayMaxUtc = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val initialMillis = runCatching {
            LocalDate.parse(doneAt)
                .let { if (it.isAfter(today)) today else it }
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMaxUtc
                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            doneAt = (if (picked.isAfter(today)) today else picked).toString()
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
