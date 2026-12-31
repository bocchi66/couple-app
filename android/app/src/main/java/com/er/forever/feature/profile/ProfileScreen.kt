package com.er.forever.feature.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.ButtonDefaults
import com.er.forever.core.i18n.AppLanguage
import com.er.forever.core.i18n.LanguagePickerDialog
import com.er.forever.core.i18n.LocalAppStrings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.R
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.dto.BackupPreviewSummary
import com.er.forever.core.ui.component.ProBadge
import com.er.forever.core.ui.component.ProBadgeStyle
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.HOME_CARD_GRADIENTS
import com.er.forever.core.ui.theme.HOME_CARD_SOLID_COLORS
import com.er.forever.core.ui.theme.HOME_CARD_TEXT_COLORS
import com.er.forever.core.ui.theme.HomeCardBackgroundLayers
import com.er.forever.core.ui.theme.HomeCardBgType
import com.er.forever.core.ui.theme.HomeCardEffect
import com.er.forever.core.ui.theme.HomeCardLayout
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.ui.theme.HomeCardTextColorMode
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import androidx.compose.material3.Slider
import com.er.forever.core.ui.theme.parseColorOrDefault
import com.er.forever.core.ui.theme.resolveCardTextColors
import com.er.forever.core.update.UpdateDialog
import com.er.forever.core.util.DateCalculator
import java.io.File
import com.er.forever.feature.album.AlbumScreen
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    isPaired: Boolean = true,
    onGoToPairing: () -> Unit = {},
    onOpenDiary: (String) -> Unit = {},
    onOpenPinOnMap: (String) -> Unit = {},
    onOpenBucket: () -> Unit = {},
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showUnbindConfirm by remember { mutableStateOf(false) }
    var showBindPrompt by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showEditBotPartner by remember { mutableStateOf(false) }
    var showEditHomeTitle by remember { mutableStateOf(false) }
    var showAlbum by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showCardStyleSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showSponsorDialog by remember { mutableStateOf(false) }
    var showFreeTrialDialog by remember { mutableStateOf(false) }
    var showPushPermissionDialog by remember { mutableStateOf(false) }
    var showPersonalization by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapAt by remember { mutableLongStateOf(0L) }

    fun requirePaired(action: () -> Unit) {
        if (isPaired) action() else showBindPrompt = true
    }

    if (showAlbum) {
        AlbumScreen(
            onBack = { showAlbum = false },
            onOpenDiary = { diaryId ->
                showAlbum = false
                onOpenDiary(diaryId)
            },
            onOpenPin = { pinId ->
                showAlbum = false
                onOpenPinOnMap(pinId)
            },
            onOpenBucket = {
                showAlbum = false
                onOpenBucket()
            }
        )
        return
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadAvatar(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshUserStatus()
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

    if (showPersonalization) {
        PersonalizationScreen(
            state = state,
            onBack = { showPersonalization = false },
            onSelectPalette = viewModel::selectThemePalette,
            onSelectThemeMode = viewModel::selectThemeMode,
            onUpdateLiquidGlassStyle = viewModel::updateLiquidGlassStyle,
            onUpdateAppBackground = viewModel::updateAppBackgroundStyle,
            onPickAppBackgroundImage = { uri ->
                viewModel.saveCustomAppBackgroundImage(uri, state.appBackgroundStyle)
            },
            onOpenCardStyle = { showCardStyleSheet = true },
            onOpenHomeTitle = { showEditHomeTitle = true },
            onToggleModule = viewModel::toggleHomeModuleVisibility,
            onMoveModule = viewModel::moveHomeModule,
            onResetLayout = viewModel::resetHomeLayout,
            onSaveCustomMoods = viewModel::saveCustomMoods,
            onSaveDiaryTags = viewModel::saveDiaryTags,
            onClearMessage = viewModel::clearMessage
        )
    } else {
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = s.profileTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (!isPaired) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = s.unpairedBannerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = s.unpairedBannerDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(onClick = onGoToPairing) {
                            Text(s.goToPair)
                        }
                    }
                }
            }

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable(enabled = !state.isUploadingAvatar) {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!state.selfAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = state.selfAvatarUrl,
                                    contentDescription = "我的头像",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = state.selfNickname.ifBlank { "我" }.take(1),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (state.isUploadingAvatar) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (!state.isUploadingAvatar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "修改头像",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.selfNickname.ifBlank { s.noNickname },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val badge = state.equippedBadgeText
                            if (badge != null) {
                                ProBadge(
                                    style = state.proBadgeStyle,
                                    text = badge
                                )
                            } else if (state.showFreeTrialBadge) {
                                FreeTrialBadge(
                                    remainingDays = state.trialRemainingDays ?: 0,
                                    onClick = { showFreeTrialDialog = true }
                                )
                            }
                        }
                        if (state.selfEmail.isNotBlank()) {
                            Text(
                                text = state.selfEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isPaired && state.partnerNickname.isNotBlank()) {
                            Text(
                                text = String.format(s.partnerPrefixFmt, state.partnerNickname),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = { showEditProfile = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "编辑个人信息",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isPaired && state.isBotPartner) {
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth())
                        .clip(MaterialTheme.shapes.large)
                        .clickable { showEditBotPartner = true },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!state.partnerAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = state.partnerAvatarUrl,
                                    contentDescription = "人机头像",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = state.partnerNickname.ifBlank { "机" }.take(1),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = state.partnerNickname.ifBlank { "小机器人" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = s.botPartnerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(onClick = { showEditBotPartner = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "修改人机伴侣信息",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (isPaired && state.partnerNickname.isNotBlank()) {
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth()),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!state.partnerAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = state.partnerAvatarUrl,
                                    contentDescription = "伴侣头像",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = state.partnerNickname.ifBlank { "TA" }.take(1),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = state.partnerNickname,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val partnerBadge = state.partnerDisplayBadgeText
                                if (partnerBadge != null) {
                                    ProBadge(
                                        style = state.partnerProBadgeStyle,
                                        text = partnerBadge
                                    )
                                }
                            }
                            if (state.partnerEmail.isNotBlank()) {
                                Text(
                                    text = state.partnerEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.partnerBirthday.isNotBlank()) {
                                Text(
                                    text = "${if (state.partnerBirthdayLunar) "农历" else "公历"}生日：${state.partnerBirthday}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "TA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth())
                    .clip(MaterialTheme.shapes.large)
                    .clickable { requirePaired { showAlbum = true } },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.ourAlbumTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = s.ourAlbumSubtitle,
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

            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth())
                    .clip(MaterialTheme.shapes.large)
                    .clickable { requirePaired { showPersonalization = true } },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "个性化设置",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "主题、卡片背景、首页布局与自定义标签",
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

            // 分组 1：通知与数据
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "消息推送通知",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "新日记、评论、打卡与用券实时提醒",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.pushEnabled,
                                onCheckedChange = { enabled ->
                                    requirePaired {
                                        viewModel.setPushEnabled(enabled)
                                        if (enabled) {
                                            showPushPermissionDialog = true
                                        }
                                    }
                                }
                            )
                        }

                        TextButton(
                            onClick = { requirePaired { viewModel.sendTestPush() } },
                            enabled = !state.isSaving
                        ) {
                            Text("发送测试推送")
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requirePaired { viewModel.clearImageCache() } }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "清理本地图片缓存",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前占用 ${state.cacheSizeText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "清理",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLanguageDialog = true }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.languageTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (state.appLanguage) {
                                    AppLanguage.SYSTEM -> s.languageSystem
                                    else -> state.appLanguage.nativeLabel
                                },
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

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requirePaired { showChangePassword = true } }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "修改密码",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "通过绑定邮箱验证码安全修改",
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

                    if (isPaired) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showUnbindConfirm = true }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "解除伴侣绑定",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "解除后可重新绑定，原伴侣重绑将自动恢复历史数据",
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

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requirePaired { showBackupSheet = true } }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "数据备份与恢复",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "导出 JSON 备份或增量恢复历史数据",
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

            // 分组 2：关于与支持
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "版本与检查更新",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前版本 ${state.versionText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val now = System.currentTimeMillis()
                                        versionTapCount = if (now - lastVersionTapAt > 2_000L) 1 else versionTapCount + 1
                                        lastVersionTapAt = now
                                        if (versionTapCount >= 5) {
                                            versionTapCount = 0
                                            showServerDialog = true
                                        }
                                    }
                                    .padding(vertical = 2.dp)
                            )
                        }
                        if (state.isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "检查更新",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { requirePaired { viewModel.checkForUpdate() } }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requirePaired { showSponsorDialog = true } }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "赞助",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "请作者喝杯奶茶，支持持续维护 💗",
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

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    val githubUrl = "https://github.com/bocchi66/couple-app"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl))
                                    )
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub 项目地址",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = githubUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(githubUrl))
                                viewModel.showMessage("已复制项目地址")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "复制地址",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("退出登录")
            }

            Spacer(modifier = Modifier.height(LocalLiquidGlassBottomPadding.current))
        }
    }
    }

    if (showUnbindConfirm) {
        val botTip = if (state.isBotPartner) s.unbindConfirmBotTip else ""
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) showUnbindConfirm = false },
            title = { Text(s.unbindConfirmTitle) },
            text = {
                Text(s.unbindConfirmBaseMsg + botTip)
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = {
                        viewModel.unbindCouple {
                            showUnbindConfirm = false
                            onGoToPairing()
                        }
                    }
                ) {
                    Text(
                        text = if (state.isSaving) s.unbinding else s.confirmUnbindBtn,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = { showUnbindConfirm = false }
                ) {
                    Text(s.cancel)
                }
            }
        )
    }

    if (showBindPrompt) {
        AlertDialog(
            onDismissRequest = { showBindPrompt = false },
            title = { Text("请先绑定另一半") },
            text = { Text("未绑定邀请码时仅支持修改个人信息，绑定后即可使用全部功能。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBindPrompt = false
                        onGoToPairing()
                    }
                ) {
                    Text("去绑定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBindPrompt = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showEditProfile) {
        ProfileEditorDialog(
            initialNickname = state.selfNickname,
            initialBirthday = state.selfBirthday,
            initialBirthdayLunar = state.selfBirthdayLunar,
            initialAvatarUrl = state.selfAvatarUrl,
            availableBadges = state.availableBadges,
            initialEquippedBadge = state.initialEquippedSelection,
            initialProBadgeStyle = state.proBadgeStyle,
            isSaving = state.isSaving,
            onDismiss = { if (!state.isSaving) showEditProfile = false },
            onSave = { nickname, birthday, birthdayLunar, avatarUri, badgeStyle, equippedBadge ->
                viewModel.updateProfile(
                    nickname = nickname,
                    birthday = birthday,
                    birthdayLunar = birthdayLunar,
                    avatarUri = avatarUri,
                    proBadgeStyle = badgeStyle,
                    equippedBadge = equippedBadge
                ) {
                    showEditProfile = false
                }
            }
        )
    }

    if (showEditBotPartner) {
        EditBotPartnerDialog(
            initialNickname = state.partnerNickname.ifBlank { "小机器人" },
            initialAvatarUrl = state.partnerAvatarUrl,
            botEmail = state.partnerEmail,
            isSaving = state.isSaving,
            onCopyEmail = { email ->
                clipboard.setText(AnnotatedString(email))
                viewModel.showMessage(s.botEmailCopiedMsg)
            },
            onDismiss = { showEditBotPartner = false },
            onSave = { nickname, avatarUri ->
                viewModel.updateBotPartner(nickname, avatarUri)
                showEditBotPartner = false
            }
        )
    }

    if (showChangePassword) {
        ChangePasswordDialog(
            email = state.selfEmail,
            countdown = state.passwordCodeCountdown,
            isSendingCode = state.isSendingPasswordCode,
            isSaving = state.isSaving,
            onSendCode = viewModel::sendChangePasswordCode,
            onDismiss = { showChangePassword = false },
            onSubmit = { code, newPwd, confirmPwd ->
                viewModel.changePassword(code, newPwd, confirmPwd) {
                    showChangePassword = false
                }
            }
        )
    }

    if (showCardStyleSheet) {
        HomeCardStyleSheet(
            style = state.homeCardStyle,
            selfNickname = state.selfNickname,
            partnerNickname = state.partnerNickname,
            isSaving = state.isSaving,
            onUpdateStyle = viewModel::updateHomeCardStyle,
            onPickImage = { uri -> viewModel.saveHomeCardImage(uri, state.homeCardStyle) },
            onResetDefault = { viewModel.updateHomeCardStyle(HomeCardStyle()) },
            onDismiss = { showCardStyleSheet = false }
        )
    }

    if (showBackupSheet) {
        BackupRestoreSheet(
            isBusy = state.isBackupBusy,
            progressText = state.backupProgressText,
            onExportJsonToUri = { uri, modules ->
                viewModel.exportBackupToUri(uri, modules) {
                    showBackupSheet = false
                }
            },
            onExportZipToUri = { uri, modules ->
                viewModel.exportBackupZipToUri(uri, modules) {
                    showBackupSheet = false
                }
            },
            onPickImportUri = { uri ->
                viewModel.parseBackupFromUri(uri)
            },
            onDismiss = { if (!state.isBackupBusy) showBackupSheet = false }
        )
    }

    if (showSponsorDialog) {
        SponsorDialog(onDismiss = { showSponsorDialog = false })
    }

    if (showFreeTrialDialog) {
        FreeTrialDialog(
            remainingDays = state.trialRemainingDays ?: 0,
            onGoSponsor = {
                showFreeTrialDialog = false
                showSponsorDialog = true
            },
            onDismiss = { showFreeTrialDialog = false }
        )
    }

    if (showPushPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPushPermissionDialog = false },
            title = { Text("开启自启动与后台运行权限") },
            text = {
                Text(
                    text = "为了确保熄屏或切换到后台后仍能及时收到对方的消息推送，请前往系统设置中开启本应用的「自启动」权限，并将省电策略设为「无限制」/允许后台运行。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPushPermissionDialog = false
                        openAppBackgroundSettings(context)
                    }
                ) {
                    Text("前往系统设置")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPushPermissionDialog = false }) {
                    Text("稍后再说")
                }
            }
        )
    }

    state.importPreview?.let { preview ->
        ImportPreviewDialog(
            preview = preview,
            isBusy = state.isBackupBusy,
            progressText = state.backupProgressText,
            onDismiss = viewModel::dismissImportPreview,
            onConfirm = {
                viewModel.confirmImportBackup {
                    showBackupSheet = false
                }
            }
        )
    }

    if (showServerDialog) {
        CurrentServerDialog(
            serverUrl = state.baseUrl,
            onDismiss = { showServerDialog = false }
        )
    }

    state.availableUpdate?.let { version ->
        UpdateDialog(
            version = version,
            updateManager = viewModel.updateManager,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }

    if (showEditHomeTitle) {
        HomeTitleEditorDialog(
            initialTitle = state.homeTitle,
            isSaving = state.isSaving,
            onDismiss = { showEditHomeTitle = false },
            onSave = { newTitle ->
                viewModel.updateHomeTitle(newTitle) {
                    showEditHomeTitle = false
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("确认退出登录？") },
            text = { Text("退出后将清除本地登录凭证与只读缓存。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text(s.logout, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(s.cancel)
                }
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = state.appLanguage,
            onSelect = viewModel::selectLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun HomeTitleEditorDialog(
    initialTitle: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改首页顶栏文字") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 20) title = it },
                label = { Text("文字（最多 20 字，留空恢复默认「我们俩」）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title) },
                enabled = !isSaving
            ) { Text(if (isSaving) "保存中..." else "保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBotPartnerDialog(
    initialNickname: String,
    initialAvatarUrl: String?,
    botEmail: String,
    isSaving: Boolean,
    onCopyEmail: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (nickname: String, avatarUri: Uri?) -> Unit
) {
    val s = LocalAppStrings.current
    var nickname by remember { mutableStateOf(initialNickname) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.editBotTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val previewModel: Any? = pickedAvatarUri ?: initialAvatarUrl
                    if (previewModel != null && previewModel.toString().isNotBlank()) {
                        AsyncImage(
                            model = previewModel,
                            contentDescription = "人机头像",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = nickname.trim().ifBlank { "机" }.take(1),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Text(
                    text = s.tapAvatarChange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it.take(40) },
                    label = { Text(s.botNicknameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (botEmail.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { onCopyEmail(botEmail) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.botEmailCredentialTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = s.tapToCopy,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = botEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nickname.trim(), pickedAvatarUri) },
                enabled = !isSaving && nickname.isNotBlank()
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorDialog(
    initialNickname: String,
    initialBirthday: String,
    initialBirthdayLunar: Boolean,
    initialAvatarUrl: String?,
    availableBadges: List<String>,
    initialEquippedBadge: String,
    initialProBadgeStyle: ProBadgeStyle,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        nickname: String,
        birthday: String,
        birthdayLunar: Boolean,
        avatarUri: Uri?,
        proBadgeStyle: ProBadgeStyle?,
        equippedBadge: String?
    ) -> Unit
) {
    val s = LocalAppStrings.current
    val hasBadge = availableBadges.isNotEmpty()
    var nickname by remember { mutableStateOf(initialNickname) }
    var birthday by remember { mutableStateOf(initialBirthday) }
    var birthdayLunar by remember { mutableStateOf(initialBirthdayLunar) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var selectedEquippedBadge by remember { mutableStateOf(initialEquippedBadge) }
    var selectedBadgeStyle by remember { mutableStateOf(initialProBadgeStyle) }
    var showDatePicker by remember { mutableStateOf(false) }

    val previewBadgeText = when {
        !hasBadge -> "PRO"
        selectedEquippedBadge == SessionManager.BADGE_EQUIPPED_NONE -> null
        selectedEquippedBadge.isNotBlank() && selectedEquippedBadge in availableBadges -> selectedEquippedBadge
        else -> availableBadges.firstOrNull()
    }
    val stylePreviewText = previewBadgeText ?: availableBadges.firstOrNull() ?: "PRO"

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑个人信息") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(76.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable(enabled = !isSaving) {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val previewModel: Any? = pickedAvatarUri ?: initialAvatarUrl
                            if (previewModel != null && previewModel.toString().isNotBlank()) {
                                AsyncImage(
                                    model = previewModel,
                                    contentDescription = "我的头像",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = nickname.trim().ifBlank { "我" }.take(1),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "修改头像",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = s.tapAvatarChange,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("昵称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = birthday,
                    onValueChange = { birthday = it },
                    label = { Text("生日（可选，YYYY-MM-DD）") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "选择生日",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("农历生日", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = birthdayLunar, onCheckedChange = { birthdayLunar = it })
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "铭牌样式",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!hasBadge) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "赞赏解锁 Pro 后生效",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 实时预览昵称 + 铭牌效果
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = nickname.trim().ifBlank { "我" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (previewBadgeText != null) {
                            ProBadge(
                                style = selectedBadgeStyle,
                                text = previewBadgeText,
                                animated = true
                            )
                        } else {
                            Text(
                                text = "（暂不佩戴铭牌）",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 若用户拥有铭牌（PRO 或后台发放的特殊铭牌），展示佩戴选择
                    if (hasBadge) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "选择佩戴铭牌",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableBadges.forEach { badgeOption ->
                                    val isChosen = selectedEquippedBadge == badgeOption
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isChosen) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                            .border(
                                                width = if (isChosen) 1.5.dp else 1.dp,
                                                color = if (isChosen) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = !isSaving) {
                                                selectedEquippedBadge = badgeOption
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = badgeOption,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isChosen) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                                val isNone = selectedEquippedBadge == SessionManager.BADGE_EQUIPPED_NONE
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isNone) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            }
                                        )
                                        .border(
                                            width = if (isNone) 1.5.dp else 1.dp,
                                            color = if (isNone) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = !isSaving) {
                                            selectedEquippedBadge = SessionManager.BADGE_EQUIPPED_NONE
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "暂不佩戴",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isNone) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 6 款样式 2 列选择器
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProBadgeStyle.entries.chunked(2).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowStyles.forEach { styleOption ->
                                    val selected = styleOption == selectedBadgeStyle
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                }
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !isSaving) {
                                                selectedBadgeStyle = styleOption
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ProBadge(
                                            style = styleOption,
                                            text = stylePreviewText,
                                            animated = false
                                        )
                                        Text(
                                            text = styleOption.label,
                                            style = MaterialTheme.typography.labelSmall,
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
                        }
                    }

                    if (!hasBadge) {
                        Text(
                            text = "当前为预览效果，赞赏解锁 Pro 后自动启用所选铭牌。",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        nickname,
                        birthday,
                        birthdayLunar,
                        pickedAvatarUri,
                        if (hasBadge) selectedBadgeStyle else null,
                        if (hasBadge) selectedEquippedBadge else null
                    )
                },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("取消")
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = DateCalculator.parseLocalDateOrNull(birthday)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            birthday = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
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
private fun ChangePasswordDialog(
    email: String,
    countdown: Int,
    isSendingCode: Boolean,
    isSaving: Boolean,
    onSendCode: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (code: String, newPassword: String, confirmPassword: String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改密码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "验证邮箱：${email.ifBlank { "未获取到邮箱" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { input -> code = input.filter { it.isDigit() }.take(6) },
                        label = { Text("邮箱验证码") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onSendCode,
                        enabled = !isSendingCode && countdown == 0
                    ) {
                        Text(
                            when {
                                isSendingCode -> "发送中"
                                countdown > 0 -> "${countdown}s"
                                else -> "发送"
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("新密码（至少 8 位）") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("确认新密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(code, newPassword, confirmPassword) },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "保存中..." else "确认修改")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun CurrentServerDialog(
    serverUrl: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("当前服务器") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "当前连接的 PocketBase 地址：",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("服务器地址") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeCardStyleSheet(
    style: HomeCardStyle,
    selfNickname: String,
    partnerNickname: String,
    isSaving: Boolean,
    onUpdateStyle: (HomeCardStyle) -> Unit,
    onPickImage: (android.net.Uri) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickImage(uri)
        }
    }
    var customColorInput by remember(style.colorHex) { mutableStateOf(style.colorHex) }

    val defaultGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer
        )
    )
    val previewColors = resolveCardTextColors(
        style = style,
        defaultPrimary = MaterialTheme.colorScheme.primary,
        defaultTitle = MaterialTheme.colorScheme.onPrimaryContainer,
        defaultSubtitle = MaterialTheme.colorScheme.onSurfaceVariant
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "自定义首页天数卡片",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 实时效果预览
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 148.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                HomeCardBackgroundLayers(
                    style = style,
                    textColors = previewColors,
                    defaultGradient = defaultGradient,
                    shape = MaterialTheme.shapes.extraLarge
                )

                val previewSelf = selfNickname.ifBlank { "我" }
                val previewPartner = partnerNickname.ifBlank { "TA" }
                when (style.layout) {
                    HomeCardLayout.CLASSIC -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = previewSelf,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColors.title,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                                )
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = previewColors.heart,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp)
                                        .size(22.dp)
                                )
                                Text(
                                    text = previewPartner,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColors.title,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Start
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "在一起第 520 天",
                                style = MaterialTheme.typography.titleLarge,
                                color = previewColors.primary
                            )
                            Text(
                                text = "始于 2024-05-20",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewColors.subtitle
                            )
                        }
                    }
                    HomeCardLayout.POSTER_STATS -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "● $previewSelf",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColors.title
                                )
                                Text(
                                    text = "✦",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColors.heart
                                )
                                Text(
                                    text = "$previewPartner ●",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColors.title
                                )
                            }
                            Text(
                                text = "在一起第 520 天",
                                style = MaterialTheme.typography.titleLarge,
                                color = previewColors.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "始于 2024-05-20",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewColors.subtitle
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = previewColors.subtitle,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf("46" to "篇日记", "18" to "个足迹", "48" to "件完成待办").forEach { (num, lbl) ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(num, style = MaterialTheme.typography.titleMedium, color = previewColors.primary)
                                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = previewColors.subtitle)
                                    }
                                }
                            }
                        }
                    }
                    HomeCardLayout.EDITORIAL -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$previewSelf & $previewPartner",
                                style = MaterialTheme.typography.labelMedium,
                                color = previewColors.subtitle
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "520",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = previewColors.primary
                                )
                                Text(
                                    text = "DAYS · 始于 2024-05-20",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewColors.subtitle,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewColors.primary.copy(alpha = 0.08f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    Icons.Outlined.AutoStories to "46 篇日记",
                                    Icons.Outlined.LocationOn to "18 个足迹",
                                    Icons.Outlined.CheckCircle to "48 待办"
                                ).forEach { (icon, label) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = previewColors.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = previewColors.title
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HomeCardLayout.COMPACT -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("在一起第 520 天", style = MaterialTheme.typography.titleLarge, color = previewColors.primary)
                                    Text("$previewSelf ♥ $previewPartner · 2024-05-20", style = MaterialTheme.typography.labelSmall, color = previewColors.subtitle)
                                }
                                Text("●●", style = MaterialTheme.typography.titleMedium, color = previewColors.heart)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("日记 46", "足迹 18", "待办 48").forEach { chip ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(previewColors.primary.copy(alpha = 0.10f))
                                            .padding(vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(chip, style = MaterialTheme.typography.labelSmall, color = previewColors.title)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 0. 排版样式选择
            Text(
                text = "排版样式",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeCardLayout.entries.forEach { layout ->
                    val selected = style.layout == layout
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onUpdateStyle(style.copy(layout = layout)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = layout.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. 背景类型选择
            Text(
                text = "背景类型",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeCardBgType.entries.forEach { bgType ->
                    val selected = style.bgType == bgType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onUpdateStyle(style.copy(bgType = bgType)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bgType.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (style.bgType) {
                HomeCardBgType.DEFAULT -> {
                    Text(
                        text = "随当前主题配色自动呈现柔和渐变。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HomeCardBgType.IMAGE -> {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isSaving) "正在处理图片..." else "从相册选择图片")
                    }
                }
                HomeCardBgType.COLOR -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HOME_CARD_SOLID_COLORS.forEach { opt ->
                            val selected = style.colorHex.equals(opt.hex, ignoreCase = true)
                            val swatch = parseColorOrDefault(opt.hex, Color.LightGray)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        customColorInput = opt.hex
                                        onUpdateStyle(style.copy(bgType = HomeCardBgType.COLOR, colorHex = opt.hex))
                                    }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customColorInput,
                            onValueChange = { customColorInput = it },
                            label = { Text("自定义 Hex 颜色（如 #FDE8EC）") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                onUpdateStyle(
                                    style.copy(
                                        bgType = HomeCardBgType.COLOR,
                                        colorHex = customColorInput.trim()
                                    )
                                )
                            }
                        ) {
                            Text("应用")
                        }
                    }
                }
                HomeCardBgType.GRADIENT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HOME_CARD_GRADIENTS.forEach { grad ->
                            val selected = style.gradientKey == grad.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onUpdateStyle(
                                            style.copy(
                                                bgType = HomeCardBgType.GRADIENT,
                                                gradientKey = grad.key
                                            )
                                        )
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(grad.colors.map { Color(it) })
                                        )
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(10.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                                Text(
                                    text = grad.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. 质感特效（单选）
            val cs = LocalAppStrings.current
            Text(
                text = cs.cardEffectTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeCardEffect.entries.forEach { effectOption ->
                    val selected = style.effect == effectOption
                    val effectLabel = when (effectOption) {
                        HomeCardEffect.NONE -> cs.effectNone
                        HomeCardEffect.BLUR -> cs.effectBlur
                        HomeCardEffect.LIQUID_GLASS -> cs.effectLiquidGlass
                        HomeCardEffect.MATTE -> cs.effectMatte
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onUpdateStyle(style.copy(effect = effectOption)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = effectLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (style.effect != HomeCardEffect.NONE) {
                val minIntensity = if (style.effect == HomeCardEffect.LIQUID_GLASS) 0f else 0.2f
                val clampedIntensity = style.effectIntensity.coerceIn(minIntensity, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cs.effectIntensity,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(clampedIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = clampedIntensity,
                        onValueChange = { onUpdateStyle(style.copy(effectIntensity = it)) },
                        valueRange = minIntensity..1.0f
                    )
                }
            }

            // 3. 文字颜色
            Text(
                text = "卡片文字颜色",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeCardTextColorMode.entries.forEach { mode ->
                    val selected = style.textColorMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onUpdateStyle(style.copy(textColorMode = mode)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (style.textColorMode == HomeCardTextColorMode.CUSTOM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HOME_CARD_TEXT_COLORS.forEach { opt ->
                        val selected = style.customTextColorHex.equals(opt.hex, ignoreCase = true)
                        val swatch = parseColorOrDefault(opt.hex, Color.Black)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateStyle(
                                        style.copy(
                                            textColorMode = HomeCardTextColorMode.CUSTOM,
                                            customTextColorHex = opt.hex
                                        )
                                    )
                                }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = opt.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onResetDefault,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("恢复默认")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("完成")
                }
            }
        }
    }
}

private val BACKUP_MODULE_OPTIONS = listOf(
    "anniversaries" to "纪念日与在一起日期",
    "moods" to "心情历史",
    "diaries" to "日记、评论与回应（私密仅本人）",
    "pins" to "地图足迹",
    "house_tasks" to "待办与家务打卡",
    "house_economy" to "积分流水、奖励与券包"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupRestoreSheet(
    isBusy: Boolean,
    progressText: String?,
    onExportJsonToUri: (android.net.Uri, List<String>) -> Unit,
    onExportZipToUri: (android.net.Uri, List<String>) -> Unit,
    onPickImportUri: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedModules by remember {
        mutableStateOf(BACKUP_MODULE_OPTIONS.map { it.first }.toSet())
    }
    var includeMediaZip by remember { mutableStateOf(false) }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportJsonToUri(uri, selectedModules.toList())
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportZipToUri(uri, selectedModules.toList())
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickImportUri(uri)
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
                text = "数据备份与恢复",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "勾选要导出的模块与导出格式；导入时自动跳过重复数据，ZIP 备份中的图片会自动上传至当前云存储。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    false to "仅图片链接 (JSON)",
                    true to "包含图片 (ZIP)"
                ).forEach { (isZip, label) ->
                    val selected = includeMediaZip == isZip
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                            .clickable(enabled = !isBusy) { includeMediaZip = isZip }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BACKUP_MODULE_OPTIONS.forEach { (key, label) ->
                    val checked = key in selectedModules
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .clickable {
                                selectedModules = if (checked) {
                                    selectedModules - key
                                } else {
                                    selectedModules + key
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (checked) "已选" else "未选",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (checked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val dateTag = java.time.LocalDate.now().toString().replace("-", "")
                    if (includeMediaZip) {
                        createZipLauncher.launch("er-backup-$dateTag.zip")
                    } else {
                        createJsonLauncher.launch("er-backup-$dateTag.json")
                    }
                },
                enabled = !isBusy && selectedModules.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        isBusy -> progressText ?: "处理中..."
                        includeMediaZip -> "导出为 ZIP 压缩包"
                        else -> "导出为 JSON 文件"
                    }
                )
            }

            OutlinedButton(
                onClick = {
                    openDocLauncher.launch(
                        arrayOf("application/json", "application/zip", "application/octet-stream", "*/*")
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("选择备份文件导入（JSON / ZIP）")
            }
        }
    }
}

@Composable
private fun ImportPreviewDialog(
    preview: BackupPreviewSummary,
    isBusy: Boolean,
    progressText: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("确认导入备份？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (preview.exportedAt.isNotBlank()) {
                    Text(
                        text = "备份时间：${preview.exportedAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "共检测到 ${preview.totalRecords} 条记录：",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                preview.moduleCounts.forEach { (name, count) ->
                    Text(
                        text = "• $name：$count 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (preview.isZip && preview.mediaCount > 0) {
                    Text(
                        text = "• 媒体文件：${preview.mediaCount} 个（导入时自动上传至当前云存储）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBusy && !progressText.isNullOrBlank()) {
                        progressText
                    } else {
                        "导入策略：增量合并，已存在的记录会自动跳过，不会覆盖当前数据。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy
            ) {
                Text(if (isBusy) "导入中..." else "确认导入")
            }
        },
        dismissButton = {
            if (!isBusy) {
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
}

@Composable
private fun SponsorDialog(
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("感谢你的赞助 💗") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("微信赞赏", "支付宝").forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { selectedTab = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            id = if (selectedTab == 0) R.drawable.qr_weixin else R.drawable.qr_alipay
                        ),
                        contentDescription = if (selectedTab == 0) "微信赞赏二维码" else "支付宝赞助二维码",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "截图保存后使用对应 App 扫一扫即可赞助，感谢支持！",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

@Composable
private fun FreeTrialBadge(
    remainingDays: Int,
    onClick: () -> Unit
) {
    val isUrgent = remainingDays <= 7
    val containerColor = if (isUrgent) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
    } else {
        Color(0xFFFFF3E0).copy(alpha = 0.92f)
    }
    val contentColor = if (isUrgent) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        Color(0xFFB45309)
    }
    val borderColor = if (isUrgent) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        Color(0xFFF59E0B).copy(alpha = 0.55f)
    }
    val label = if (remainingDays > 0) "剩余 $remainingDays 天" else "体验已到期"

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun FreeTrialDialog(
    remainingDays: Int,
    onGoSponsor: () -> Unit,
    onDismiss: () -> Unit
) {
    val titleText = if (remainingDays > 0) {
        "免费体验剩余 $remainingDays 天"
    } else {
        "免费体验已到期"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1 个月免费体验：到期未赞赏的账号可能会被不定期清理，请留意备份数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "9.9 元永久使用：赞赏 ≥ 9.9 元即可永久保留官方服务器使用权。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "须知：付款时请备注注册邮箱（微信用户请先绑定邮箱）。",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(modifier = Modifier.padding(top = 2.dp))
                Text(
                    text = "需要私人服务器代部署？联系作者：bocchi66或1158108921",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onGoSponsor) {
                Text("前往赞赏")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("暂不需要")
            }
        }
    )
}

private fun openAppBackgroundSettings(context: Context) {
    val detailIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(detailIntent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
