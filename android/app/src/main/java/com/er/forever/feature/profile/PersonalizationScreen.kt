package com.er.forever.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.er.forever.R
import com.er.forever.core.model.CustomMoodItem
import com.er.forever.core.model.HomeModuleKey
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.ui.component.EmojiPickerField
import com.er.forever.core.ui.theme.AppBackgroundLayer
import com.er.forever.core.ui.theme.AppBackgroundStyle
import com.er.forever.core.ui.theme.AppBackgroundType
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.LiquidGlassStyle
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonalizationScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onSelectPalette: (ErThemePalette) -> Unit,
    onSelectThemeMode: (ErThemeMode) -> Unit,
    onUpdateLiquidGlassStyle: (LiquidGlassStyle) -> Unit,
    onUpdateAppBackground: (AppBackgroundStyle) -> Unit,
    onPickAppBackgroundImage: (Uri) -> Unit,
    onOpenCardStyle: () -> Unit,
    onOpenHomeTitle: () -> Unit,
    onToggleModule: (String) -> Unit,
    onMoveModule: (String, Int) -> Unit,
    onResetLayout: () -> Unit,
    onSaveCustomMoods: (List<CustomMoodItem>, () -> Unit) -> Unit,
    onSaveDiaryTags: (List<String>, List<String>, () -> Unit) -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showMoodEditor by remember { mutableStateOf(false) }
    var showDiaryTagsEditor by remember { mutableStateOf(false) }
    val pickAppBgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAppBackgroundImage(uri)
        }
    }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.errorMessage ?: state.message
        if (!text.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(text)
            } finally {
                onClearMessage()
            }
        }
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
                title = { Text("个性化设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "返回"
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 外观与视觉
            Text(
                text = "外观与视觉",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "主题与外观",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ErThemePalette.entries.forEach { palette ->
                            val selected = palette == state.themePalette
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectPalette(palette) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(palette.previewColor)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    width = 2.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "当前主题",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = palette.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ErThemeMode.entries.forEach { mode ->
                            val selected = mode == state.themeMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { onSelectThemeMode(mode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.displayName,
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "液态玻璃质感",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = state.liquidGlassStyle.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateLiquidGlassStyle(state.liquidGlassStyle.copy(enabled = enabled))
                            }
                        )
                    }

                    if (state.liquidGlassStyle.enabled) {
                        val glass = state.liquidGlassStyle
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "液态玻璃效果调节",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        onUpdateLiquidGlassStyle(LiquidGlassStyle(enabled = true))
                                    }
                                ) {
                                    Text("恢复默认")
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "模糊程度",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${glass.blurDp.roundToInt()} dp",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = glass.blurDp.coerceIn(0f, 36f),
                                    onValueChange = { onUpdateLiquidGlassStyle(glass.copy(blurDp = it)) },
                                    valueRange = 0f..36f
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "折射强度",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(glass.refraction * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = glass.refraction.coerceIn(0f, 1f),
                                    onValueChange = { onUpdateLiquidGlassStyle(glass.copy(refraction = it)) },
                                    valueRange = 0f..1f
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "玻璃不透明度",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(glass.surfaceOpacity * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = glass.surfaceOpacity.coerceIn(0.12f, 0.80f),
                                    onValueChange = { onUpdateLiquidGlassStyle(glass.copy(surfaceOpacity = it)) },
                                    valueRange = 0.12f..0.80f
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "边缘色散",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = glass.chromaticAberration,
                                    onCheckedChange = {
                                        onUpdateLiquidGlassStyle(glass.copy(chromaticAberration = it))
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCardStyle)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "自定义首页天数卡片",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.homeCardStyle.summaryText(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenHomeTitle)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "首页顶栏文字",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前：${state.homeTitle}（修改后双方同步）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                val appBg = state.appBackgroundStyle
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "APP 全局背景",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "仅保存在本地，不上传云端",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppBackgroundType.entries.forEach { bgType ->
                            val selected = appBg.type == bgType
                            val customFile = appBg.customImagePath.takeIf { it.isNotBlank() }?.let(::File)
                            val hasCustomFile = customFile != null && customFile.exists()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable {
                                        if (bgType == AppBackgroundType.CUSTOM_IMAGE && !hasCustomFile) {
                                            pickAppBgLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } else {
                                            onUpdateAppBackground(appBg.copy(type = bgType))
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (bgType) {
                                        AppBackgroundType.NONE -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(MaterialTheme.colorScheme.background)
                                            )
                                        }

                                        AppBackgroundType.GRID_PAPER,
                                        AppBackgroundType.DOT_PAPER -> {
                                            AppBackgroundLayer(
                                                style = AppBackgroundStyle(type = bgType, scrimAlpha = 0.2f),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        AppBackgroundType.PRESET_1,
                                        AppBackgroundType.PRESET_2,
                                        AppBackgroundType.PRESET_3 -> {
                                            val resId = when (bgType) {
                                                AppBackgroundType.PRESET_1 -> R.drawable.app_bg_preset_1
                                                AppBackgroundType.PRESET_2 -> R.drawable.app_bg_preset_2
                                                else -> R.drawable.app_bg_preset_3
                                            }
                                            Image(
                                                painter = painterResource(id = resId),
                                                contentDescription = bgType.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        AppBackgroundType.CUSTOM_IMAGE -> {
                                            if (hasCustomFile) {
                                                AsyncImage(
                                                    model = customFile,
                                                    contentDescription = bgType.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Add,
                                                        contentDescription = "选择图片",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = bgType.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (appBg.type == AppBackgroundType.CUSTOM_IMAGE) {
                        OutlinedButton(
                            onClick = {
                                pickAppBgLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("更换相册图片")
                        }
                    }

                    if (appBg.type != AppBackgroundType.NONE) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "背景柔和度",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(appBg.scrimAlpha * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = appBg.scrimAlpha.coerceIn(0f, 1f),
                                onValueChange = { nextAlpha ->
                                    onUpdateAppBackground(appBg.copy(scrimAlpha = nextAlpha))
                                },
                                valueRange = 0f..1f
                            )
                        }
                    }
                }
            }

            // 2. 首页布局（仅本机生效）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "首页模块显示与排序（仅本机）",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onResetLayout) {
                    Text("恢复默认")
                }
            }

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "在一起天数卡片",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "固定置顶显示",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "已置顶",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    state.homeLayout.forEachIndexed { idx, module ->
                        val title = HomeModuleKey.entries.firstOrNull { it.key == module.key }?.label ?: module.key
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onMoveModule(module.key, -1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "上移",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (idx > 0) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                            IconButton(
                                onClick = { onMoveModule(module.key, 1) },
                                enabled = idx < state.homeLayout.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = "下移",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (idx < state.homeLayout.lastIndex) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = module.visible,
                                onCheckedChange = { onToggleModule(module.key) }
                            )
                        }
                    }
                }
            }

            // 3. 双人自定义标签（双方同步）
            Text(
                text = "双人自定义标签（双方同步）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMoodEditor = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "首页心情打卡选项",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前 ${state.customMoods.size}/8 个：${state.customMoods.joinToString(" ") { "${it.emoji}${it.label}" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDiaryTagsEditor = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "写日记心情与天气 Tag",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "心情 ${state.diaryMoodTags.size} 个 · 天气 ${state.diaryWeatherTags.size} 个",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp + LocalLiquidGlassBottomPadding.current))
        }
    }

    if (showMoodEditor) {
        CustomMoodsEditorDialog(
            initialMoods = state.customMoods,
            isSaving = state.isSaving,
            onDismiss = { showMoodEditor = false },
            onSave = { items ->
                onSaveCustomMoods(items) { showMoodEditor = false }
            }
        )
    }

    if (showDiaryTagsEditor) {
        DiaryTagsEditorDialog(
            initialMoods = state.diaryMoodTags,
            initialWeathers = state.diaryWeatherTags,
            isSaving = state.isSaving,
            onDismiss = { showDiaryTagsEditor = false },
            onSave = { moods, weathers ->
                onSaveDiaryTags(moods, weathers) { showDiaryTagsEditor = false }
            }
        )
    }
}

@Composable
private fun CustomMoodsEditorDialog(
    initialMoods: List<CustomMoodItem>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<CustomMoodItem>) -> Unit
) {
    var items by remember { mutableStateOf(initialMoods) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var editEmoji by remember { mutableStateOf("") }
    var editLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义心情打卡（最多 8 个）") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = item.emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                editingIndex = idx
                                editEmoji = item.emoji
                                editLabel = item.label
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "编辑", modifier = Modifier.size(16.dp))
                        }
                        if (items.size > 1) {
                            IconButton(
                                onClick = { items = items.toMutableList().apply { removeAt(idx) } },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "删除", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (items.size < 8) {
                    TextButton(
                        onClick = {
                            editingIndex = items.size
                            editEmoji = "💗"
                            editLabel = ""
                        }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新增心情（${items.size}/8）")
                    }
                }

                if (editingIndex >= 0) {
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmojiPickerField(
                            label = "心情 Emoji",
                            selectedEmoji = editEmoji,
                            onEmojiSelected = { editEmoji = it },
                            defaultCategoryIndex = 2
                        )
                        OutlinedTextField(
                            value = editLabel,
                            onValueChange = { editLabel = it.take(8) },
                            label = { Text("名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { editingIndex = -1 }) {
                            Text("取消")
                        }
                        TextButton(
                            onClick = {
                                val label = editLabel.trim()
                                val emoji = editEmoji.trim().ifBlank { "💗" }
                                if (label.isNotEmpty()) {
                                    val next = items.toMutableList()
                                    if (editingIndex < next.size) {
                                        next[editingIndex] = next[editingIndex].copy(emoji = emoji, label = label)
                                    } else if (next.size < 8) {
                                        val newKey = "custom_${System.currentTimeMillis() % 100000}"
                                        next.add(CustomMoodItem(key = newKey, emoji = emoji, label = label))
                                    }
                                    items = next
                                    editingIndex = -1
                                }
                            }
                        ) {
                            Text("确认项")
                        }
                    }
                }

                TextButton(onClick = { items = PersonalizationDefaults.DEFAULT_HOME_MOODS }) {
                    Text("恢复默认 8 项")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(items) },
                enabled = !isSaving && items.isNotEmpty()
            ) {
                Text(if (isSaving) "保存中..." else "保存并同步")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryTagsEditorDialog(
    initialMoods: List<String>,
    initialWeathers: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (moods: List<String>, weathers: List<String>) -> Unit
) {
    var moods by remember { mutableStateOf(initialMoods) }
    var weathers by remember { mutableStateOf(initialWeathers) }
    var newMood by remember { mutableStateOf("") }
    var newWeather by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义日记心情与天气 Tag") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("心情 Tag", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moods.forEachIndexed { idx, tag ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelMedium)
                            if (moods.size > 1) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "删除",
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { moods = moods.toMutableList().apply { removeAt(idx) } }
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMood,
                        onValueChange = { newMood = it.take(10) },
                        label = { Text("新增心情 Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val t = newMood.trim()
                            if (t.isNotEmpty() && t !in moods && moods.size < 16) {
                                moods = moods + t
                                newMood = ""
                            }
                        }
                    ) { Text("添加") }
                }

                HorizontalDivider()

                Text("天气 Tag", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weathers.forEachIndexed { idx, tag ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelMedium)
                            if (weathers.size > 1) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "删除",
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { weathers = weathers.toMutableList().apply { removeAt(idx) } }
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newWeather,
                        onValueChange = { newWeather = it.take(10) },
                        label = { Text("新增天气 Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val t = newWeather.trim()
                            if (t.isNotEmpty() && t !in weathers && weathers.size < 16) {
                                weathers = weathers + t
                                newWeather = ""
                            }
                        }
                    ) { Text("添加") }
                }

                TextButton(
                    onClick = {
                        moods = PersonalizationDefaults.DEFAULT_DIARY_MOOD_TAGS
                        weathers = PersonalizationDefaults.DEFAULT_DIARY_WEATHER_TAGS
                    }
                ) { Text("恢复默认 Tag") }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(moods, weathers) },
                enabled = !isSaving && moods.isNotEmpty() && weathers.isNotEmpty()
            ) {
                Text(if (isSaving) "保存中..." else "保存并同步")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
