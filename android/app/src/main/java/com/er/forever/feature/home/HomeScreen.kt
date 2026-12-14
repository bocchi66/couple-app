package com.er.forever.feature.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.er.forever.data.repository.AnnouncementItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.MoodEntity
import com.er.forever.core.model.HomeModuleKey
import com.er.forever.core.network.dto.ActivityItemDto
import com.er.forever.core.ui.theme.HOME_CARD_GRADIENTS
import com.er.forever.core.ui.theme.HomeCardBgType
import com.er.forever.core.ui.theme.HomeCardBackgroundLayers
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.ui.theme.parseColorOrDefault
import com.er.forever.core.ui.theme.resolveCardTextColors
import com.er.forever.core.util.CountdownItem
import com.er.forever.core.util.DateCalculator
import com.er.forever.feature.house.FulfillCouponDialog
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateTab: (String) -> Unit = {},
    suppressAnnouncementPopup: Boolean = false,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showMoodSheet by remember { mutableStateOf(false) }
    var editingAnniversary by remember { mutableStateOf<CountdownItem?>(null) }
    var showCreateAnniversary by remember { mutableStateOf(false) }
    var handlingCoupon by remember { mutableStateOf<CouponEntity?>(null) }
    var showAnnouncementsDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    var localCountdowns by remember { mutableStateOf(state.countdowns) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.countdowns, draggingId) {
        if (draggingId == null) {
            localCountdowns = state.countdowns
        }
    }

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.homeTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.refreshAnnouncements()
                        showAnnouncementsDialog = true
                    }) {
                        BadgedBox(
                            badge = {
                                if (state.unreadAnnouncementCount > 0) {
                                    Badge {
                                        Text(
                                            text = if (state.unreadAnnouncementCount > 99) "99+" else state.unreadAnnouncementCount.toString()
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "系统公告",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets(0)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                TogetherCounterCard(
                    selfNickname = state.selfNickname,
                    partnerNickname = state.partnerNickname,
                    selfAvatarUrl = state.selfAvatarUrl,
                    partnerAvatarUrl = state.partnerAvatarUrl,
                    startDateStr = state.startDate,
                    mode = state.counterMode,
                    cardStyle = state.homeCardStyle,
                    onCycleMode = viewModel::cycleCounterMode,
                    onEditStartDate = { showStartDatePicker = true }
                )
            }

            if (state.pendingFulfillCoupons.isNotEmpty()) {
                items(state.pendingFulfillCoupons, key = { "home_coupon_${it.id}" }) { coupon ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { handlingCoupon = coupon },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = coupon.rewardIcon.ifBlank { "🎫" }, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${state.partnerNickname.ifBlank { "TA" }} 向你递出了一张「${coupon.rewardName}」",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val sub = if (coupon.useNote.isNotBlank()) "备注：${coupon.useNote}" else "点击确认已兑现或暂缓退回"
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "处理",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            state.homeLayout.filter { it.visible }.forEach { module ->
                when (module.key) {
                    HomeModuleKey.TODAY_MOOD.key -> {
                        item(key = "module_today_mood") {
                            TodayMoodSection(
                                selfNickname = state.selfNickname,
                                partnerNickname = state.partnerNickname,
                                myMood = state.myMood,
                                partnerMood = state.partnerMood,
                                moodOptions = state.moodOptions,
                                onClickMyMood = { showMoodSheet = true }
                            )
                        }
                    }

                    HomeModuleKey.MOOD_CALENDAR.key -> {
                        item(key = "module_mood_calendar") {
                            MoodCalendarCard(
                                yearMonth = state.selectedMoodMonth,
                                moodsByDate = state.moodsByDate,
                                moodOptions = state.moodOptions,
                                selfNickname = state.selfNickname,
                                partnerNickname = state.partnerNickname,
                                onPrevMonth = { viewModel.changeMoodMonth(-1) },
                                onNextMonth = { viewModel.changeMoodMonth(1) },
                                onClickTodayCheckIn = { showMoodSheet = true }
                            )
                        }
                    }

                    HomeModuleKey.ANNIVERSARIES.key -> {
                        item(key = "module_anniversary_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "纪念日",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                TextButton(onClick = { showCreateAnniversary = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("添加")
                                }
                            }
                        }

                        if (localCountdowns.isEmpty()) {
                            item(key = "module_anniversary_empty") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = "还没有纪念日，点击右上角「+ 添加」记录生日或重要日子。",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(localCountdowns, key = { it.id }) { item ->
                                val isDragging = draggingId == item.id
                                val dragModifier = if (!item.isMilestone) {
                                    Modifier
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationY = draggingOffsetY
                                                scaleX = 1.02f
                                                scaleY = 1.02f
                                                shadowElevation = 16f
                                            }
                                        }
                                        .pointerInput(item.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggingId = item.id
                                                    draggingOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    draggingOffsetY += dragAmount.y

                                                    val currentIdx = localCountdowns.indexOfFirst { it.id == item.id }
                                                    if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                                                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                                                    val currentInfo = visibleItems.firstOrNull { it.key == item.id }
                                                        ?: return@detectDragGesturesAfterLongPress
                                                    val currentCenter = currentInfo.offset + draggingOffsetY + currentInfo.size / 2f

                                                    val nextIdx = currentIdx + 1
                                                    if (nextIdx < localCountdowns.size) {
                                                        val nextItem = localCountdowns[nextIdx]
                                                        if (!nextItem.isMilestone && nextItem.pinned == item.pinned) {
                                                            val nextInfo = visibleItems.firstOrNull { it.key == nextItem.id }
                                                            if (nextInfo != null) {
                                                                val nextCenter = nextInfo.offset + nextInfo.size / 2f
                                                                if (currentCenter > nextCenter) {
                                                                    val mutable = localCountdowns.toMutableList()
                                                                    mutable[currentIdx] = nextItem
                                                                    mutable[nextIdx] = item
                                                                    localCountdowns = mutable
                                                                    draggingOffsetY -= (nextInfo.offset - currentInfo.offset)
                                                                    return@detectDragGesturesAfterLongPress
                                                                }
                                                            }
                                                        }
                                                    }

                                                    val prevIdx = currentIdx - 1
                                                    if (prevIdx >= 0) {
                                                        val prevItem = localCountdowns[prevIdx]
                                                        if (!prevItem.isMilestone && prevItem.pinned == item.pinned) {
                                                            val prevInfo = visibleItems.firstOrNull { it.key == prevItem.id }
                                                            if (prevInfo != null) {
                                                                val prevCenter = prevInfo.offset + prevInfo.size / 2f
                                                                if (currentCenter < prevCenter) {
                                                                    val mutable = localCountdowns.toMutableList()
                                                                    mutable[currentIdx] = prevItem
                                                                    mutable[prevIdx] = item
                                                                    localCountdowns = mutable
                                                                    draggingOffsetY += (currentInfo.offset - prevInfo.offset)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    val groupIds = localCountdowns
                                                        .filter { !it.isMilestone && it.pinned == item.pinned }
                                                        .map { it.id }
                                                    draggingId = null
                                                    draggingOffsetY = 0f
                                                    viewModel.reorderGroup(groupIds)
                                                },
                                                onDragCancel = {
                                                    draggingId = null
                                                    draggingOffsetY = 0f
                                                    localCountdowns = state.countdowns
                                                }
                                            )
                                        }
                                } else {
                                    Modifier
                                }

                                CountdownRowCard(
                                    item = item,
                                    isDragging = isDragging,
                                    modifier = dragModifier,
                                    onClick = {
                                        editingAnniversary = item
                                    }
                                )
                            }
                        }
                    }

                    HomeModuleKey.RECENT_ACTIVITY.key -> {
                        if (state.recentActivities.isNotEmpty()) {
                            item(key = "module_recent_activity") {
                                RecentActivitySection(
                                    items = state.recentActivities,
                                    onItemClick = { item ->
                                        onNavigateTab(item.targetTab)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showStartDatePicker) {
        val initialMillis = DateCalculator.parseLocalDateOrNull(state.startDate)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            viewModel.updateStartDate(picked)
                        }
                        showStartDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showMoodSheet) {
        MoodCheckInSheet(
            initialMood = state.myMood,
            moodOptions = state.moodOptions,
            isSaving = state.isSaving,
            onDismiss = { showMoodSheet = false },
            onSave = { moodKey, note ->
                viewModel.saveMood(moodKey, note) {
                    showMoodSheet = false
                }
            }
        )
    }

    if (showCreateAnniversary || editingAnniversary != null) {
        val target = editingAnniversary
        AnniversaryEditorDialog(
            initialItem = target,
            isSaving = state.isSaving,
            onDismiss = {
                showCreateAnniversary = false
                editingAnniversary = null
            },
            onSave = { title, date, isLunar, yearly, pinned ->
                viewModel.saveAnniversary(
                    existingId = target?.takeIf { !it.isMilestone }?.id,
                    title = title,
                    date = date,
                    isLunar = isLunar,
                    yearly = yearly,
                    pinned = pinned,
                    sortOrder = target?.takeIf { !it.isMilestone }?.sortOrder ?: 0
                ) {
                    showCreateAnniversary = false
                    editingAnniversary = null
                }
            },
            onDelete = target?.takeIf { !it.isMilestone }?.let { item ->
                {
                    viewModel.deleteAnniversary(item.id) {
                        editingAnniversary = null
                    }
                }
            }
        )
    }

    handlingCoupon?.let { coupon ->
        FulfillCouponDialog(
            coupon = coupon,
            partnerNickname = state.partnerNickname.ifBlank { "TA" },
            isBusy = state.isSaving,
            onDismiss = { handlingCoupon = null },
            onConfirm = { replyNote ->
                viewModel.handleCoupon(coupon.id, approve = true, replyNote = replyNote) {
                    handlingCoupon = null
                }
            },
            onReturn = { replyNote ->
                viewModel.handleCoupon(coupon.id, approve = false, replyNote = replyNote) {
                    handlingCoupon = null
                }
            }
        )
    }

    state.pendingPopupAnnouncement?.let { popup ->
        if (!showAnnouncementsDialog && !suppressAnnouncementPopup) {
            AnnouncementDetailDialog(
                announcement = popup,
                isUnread = true,
                onMarkRead = { viewModel.markAnnouncementRead(popup.id) },
                onDismiss = { viewModel.dismissAnnouncementPopup(popup.id) }
            )
        }
    }

    if (showAnnouncementsDialog) {
        AnnouncementsListDialog(
            announcements = state.announcements,
            readIds = state.readAnnouncementIds,
            onMarkRead = { id -> viewModel.markAnnouncementRead(id) },
            onMarkAllRead = { viewModel.markAllAnnouncementsRead() },
            onDismiss = { showAnnouncementsDialog = false }
        )
    }
}

@Composable
private fun TogetherCounterCard(
    selfNickname: String,
    partnerNickname: String,
    selfAvatarUrl: String?,
    partnerAvatarUrl: String?,
    startDateStr: String,
    mode: CounterDisplayMode,
    cardStyle: HomeCardStyle,
    onCycleMode: () -> Unit,
    onEditStartDate: () -> Unit
) {
    val startDate = DateCalculator.parseLocalDateOrNull(startDateStr)
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(mode) {
        if (mode == CounterDisplayMode.LIVE) {
            while (true) {
                now = LocalDateTime.now()
                delay(1000L)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "heartbeat")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1350
                1.00f at 0
                1.24f at 140
                1.02f at 280
                1.16f at 420
                1.00f at 620
                1.00f at 1350
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_scale"
    )

    val defaultGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer
        )
    )
    val textColors = resolveCardTextColors(
        style = cardStyle,
        defaultPrimary = MaterialTheme.colorScheme.primary,
        defaultTitle = MaterialTheme.colorScheme.onPrimaryContainer,
        defaultSubtitle = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onCycleMode),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            HomeCardBackgroundLayers(
                style = cardStyle,
                textColors = textColors,
                defaultGradient = defaultGradient,
                shape = MaterialTheme.shapes.extraLarge
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        AvatarBadge(name = selfNickname.ifBlank { "我" }, avatarUrl = selfAvatarUrl)
                        Text(
                            text = selfNickname.ifBlank { "我" },
                            style = MaterialTheme.typography.titleMedium,
                            color = textColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = textColors.heart,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    scaleX = heartScale
                                    scaleY = heartScale
                                }
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start)
                    ) {
                        Text(
                            text = partnerNickname.ifBlank { "TA" },
                            style = MaterialTheme.typography.titleMedium,
                            color = textColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AvatarBadge(name = partnerNickname.ifBlank { "TA" }, avatarUrl = partnerAvatarUrl)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (startDate == null) {
                    Text(
                        text = "已配对",
                        style = MaterialTheme.typography.headlineLarge,
                        color = textColors.primary
                    )
                } else {
                    when (mode) {
                        CounterDisplayMode.DAYS -> {
                            val days = DateCalculator.daysTogether(startDate, now.toLocalDate())
                            Text(
                                text = "在一起第 $days 天",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                                color = textColors.primary
                            )
                        }
                        CounterDisplayMode.YMD -> {
                            val (years, months, days) = DateCalculator.ymdTogether(startDate, now.toLocalDate())
                            val text = buildString {
                                if (years > 0) append("${years}年 ")
                                if (months > 0 || years > 0) append("${months}个月 ")
                                append("${days}天")
                            }
                            Text(
                                text = text,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                                color = textColors.primary
                            )
                        }
                        CounterDisplayMode.LIVE -> {
                            val live = DateCalculator.liveDuration(startDate, now)
                            Text(
                                text = "%d 天 %02d:%02d:%02d".format(
                                    live.days,
                                    live.hours,
                                    live.minutes,
                                    live.seconds
                                ),
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                                color = textColors.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditStartDate)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (startDateStr.isNotBlank()) "始于 $startDateStr" else "设置在一起的日期",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.subtitle
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "修改日期",
                        tint = textColors.subtitle,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarBadge(
    name: String,
    avatarUrl: String?
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name.take(1),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TodayMoodSection(
    selfNickname: String,
    partnerNickname: String,
    myMood: MoodEntity?,
    partnerMood: MoodEntity?,
    moodOptions: List<MoodOption>,
    onClickMyMood: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MoodTileCard(
            ownerLabel = "${selfNickname.ifBlank { "我" }}的心情",
            mood = myMood,
            moodOptions = moodOptions,
            emptyHint = "点这里打卡今日心情",
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onClickMyMood)
        )
        MoodTileCard(
            ownerLabel = "${partnerNickname.ifBlank { "TA" }}的心情",
            mood = partnerMood,
            moodOptions = moodOptions,
            emptyHint = "今天还没有打卡",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MoodCalendarCard(
    yearMonth: YearMonth,
    moodsByDate: Map<String, MoodDayRecord>,
    moodOptions: List<MoodOption>,
    selfNickname: String,
    partnerNickname: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onClickTodayCheckIn: () -> Unit
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.now()
    val monthPrefix = yearMonth.toString()
    val checkedDaysCount = remember(yearMonth, moodsByDate) {
        moodsByDate.entries.count { (date, rec) ->
            date.startsWith(monthPrefix) && (rec.myMood != null || rec.partnerMood != null)
        }
    }

    var selectedDate by remember { mutableStateOf<LocalDate?>(today) }
    LaunchedEffect(yearMonth) {
        selectedDate = if (yearMonth == currentMonth) {
            today
        } else {
            val firstWithMood = (1..yearMonth.lengthOfMonth())
                .map { yearMonth.atDay(it) }
                .firstOrNull { date ->
                    val rec = moodsByDate[date.toString()]
                    rec != null && (rec.myMood != null || rec.partnerMood != null)
                }
            firstWithMood ?: yearMonth.atDay(1)
        }
    }

    val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
    val weeks = (0 until totalCells).chunked(7)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "心情日历",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "本月已记 $checkedDaysCount 天",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "上个月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${yearMonth.year}年${yearMonth.monthValue}月",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = onNextMonth,
                        enabled = yearMonth.isBefore(currentMonth),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "下个月",
                            tint = if (yearMonth.isBefore(currentMonth)) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekLabel ->
                    Text(
                        text = weekLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cellIndex ->
                            val dayNumber = cellIndex - firstDayOffset + 1
                            if (dayNumber !in 1..daysInMonth) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                )
                            } else {
                                val date = yearMonth.atDay(dayNumber)
                                val record = moodsByDate[date.toString()]
                                val myEmoji = record?.myMood?.let { MoodCatalog.find(it.mood, moodOptions)?.emoji ?: "💗" }
                                val partnerEmoji = record?.partnerMood?.let { MoodCatalog.find(it.mood, moodOptions)?.emoji ?: "💗" }
                                val isToday = date == today
                                val isSelected = date == selectedDate
                                val isFuture = date.isAfter(today)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                            }
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedDate = date }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = dayNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isToday -> MaterialTheme.colorScheme.primary
                                                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        when {
                                            myEmoji != null && partnerEmoji != null -> {
                                                Text(
                                                    text = "$myEmoji$partnerEmoji",
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            myEmoji != null || partnerEmoji != null -> {
                                                Text(
                                                    text = myEmoji ?: partnerEmoji.orEmpty(),
                                                    fontSize = 14.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            else -> {
                                                Spacer(modifier = Modifier.height(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            selectedDate?.let { date ->
                val record = moodsByDate[date.toString()]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${date.monthValue}月${date.dayOfMonth}日",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (date == today) {
                            Text(
                                text = if (record?.myMood == null) "打卡" else "修改",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onClickTodayCheckIn)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (record == null || (record.myMood == null && record.partnerMood == null)) {
                        Text(
                            text = "这一天还没有心情记录",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MoodCalendarDetailRow(
                            ownerName = selfNickname.ifBlank { "我" },
                            mood = record.myMood,
                            moodOptions = moodOptions
                        )
                        MoodCalendarDetailRow(
                            ownerName = partnerNickname.ifBlank { "TA" },
                            mood = record.partnerMood,
                            moodOptions = moodOptions
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodCalendarDetailRow(
    ownerName: String,
    mood: MoodEntity?,
    moodOptions: List<MoodOption>
) {
    val option = mood?.let { MoodCatalog.find(it.mood, moodOptions) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$ownerName：",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (mood == null) {
            Text(
                text = "未打卡",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        } else {
            Text(
                text = "${option?.emoji ?: "💗"} ${option?.label ?: mood.mood}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (mood.note.isNotBlank()) {
                Text(
                    text = "· ${mood.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RecentActivitySection(
    items: List<ActivityItemDto>,
    onItemClick: (ActivityItemDto) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "最近动态",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                items.forEachIndexed { index, item ->
                    val iconEmoji = when (item.type) {
                        "diary" -> "📖"
                        "comment" -> "💬"
                        "chore" -> "✨"
                        "coupon" -> "🎫"
                        "pin" -> "📍"
                        "todo" -> "✅"
                        else -> "💗"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemClick(item) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = iconEmoji, fontSize = 20.sp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${item.actorName.ifBlank { "TA" }} · ${item.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = item.created.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    if (index < items.lastIndex) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(0.5.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTileCard(
    ownerLabel: String,
    mood: MoodEntity?,
    moodOptions: List<MoodOption>,
    emptyHint: String,
    modifier: Modifier = Modifier
) {
    val option = mood?.let { MoodCatalog.find(it.mood, moodOptions) }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = ownerLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (mood == null) {
                Text(
                    text = "🫧",
                    fontSize = 26.sp
                )
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option?.emoji ?: "💗",
                        fontSize = 26.sp
                    )
                    Text(
                        text = option?.label ?: mood.mood,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = mood.note.ifBlank { "记下了今天的心情" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CountdownRowCard(
    item: CountdownItem,
    isDragging: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .let {
            if (item.pinned || isDragging) {
                it.border(
                    width = if (isDragging) 1.5.dp else 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDragging) 0.8f else 0.35f),
                    shape = MaterialTheme.shapes.large
                )
            } else {
                it
            }
        }
        .clickable(onClick = onClick)

    Card(
        modifier = baseModifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (item.daysRemaining == 0L) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.pinned) {
                        TagPill(text = "置顶")
                    }
                    if (item.isMilestone) {
                        TagPill(text = "里程碑")
                    } else if (item.isLunar) {
                        TagPill(text = "农历")
                    }
                }
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            when {
                item.daysRemaining == 0L -> {
                    Text(
                        text = "就是今天",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item.daysRemaining > 0L -> {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${item.daysRemaining}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "天后",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    Text(
                        text = "已过 ${-item.daysRemaining} 天",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TagPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodCheckInSheet(
    initialMood: MoodEntity?,
    moodOptions: List<MoodOption>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (moodKey: String, note: String) -> Unit
) {
    val options = moodOptions.ifEmpty { MoodCatalog.options }
    var selectedKey by remember { mutableStateOf(initialMood?.mood ?: options.first().key) }
    var note by remember { mutableStateOf(initialMood?.note.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "今天的心情怎么样？",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            val rows = options.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            val selected = item.key == selectedKey
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.medium
                                    )
                                    .clickable { selectedKey = item.key }
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = item.emoji, fontSize = 22.sp)
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 60) note = it },
                label = { Text("想对 TA 说的一句话（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(selectedKey, note) },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (isSaving) "保存中..." else "保存今日心情")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnniversaryEditorDialog(
    initialItem: CountdownItem?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, date: String, isLunar: Boolean, yearly: Boolean, pinned: Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var dateText by remember { mutableStateOf(initialItem?.rawDate ?: LocalDate.now().toString()) }
    var isLunar by remember { mutableStateOf(initialItem?.isLunar ?: false) }
    var yearly by remember { mutableStateOf(initialItem?.yearly ?: true) }
    var pinned by remember { mutableStateOf(initialItem?.pinned ?: false) }
    var showInnerDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (initialItem == null) "添加纪念日" else "编辑纪念日")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "置顶",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("名称（如 她的生日、第一次见面）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(if (isLunar) "农历日期（YYYY-MM-DD）" else "公历日期（YYYY-MM-DD）") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showInnerDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "选择日期",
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
                    Text("按农历计算", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isLunar, onCheckedChange = { isLunar = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("每年重复", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = yearly, onCheckedChange = { yearly = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, dateText, isLunar, yearly, pinned) },
                enabled = !isSaving
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, enabled = !isSaving) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )

    if (showInnerDatePicker) {
        val initialMillis = DateCalculator.parseLocalDateOrNull(dateText)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showInnerDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateText = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                        }
                        showInnerDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showInnerDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AnnouncementDetailDialog(
    announcement: AnnouncementItem,
    isUnread: Boolean,
    onMarkRead: () -> Unit,
    onDismiss: () -> Unit
) {
    var previewImageUrl by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "系统公告",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = announcement.title.ifBlank { "最新通知" },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (announcement.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = announcement.imageUrl,
                        contentDescription = announcement.title,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { previewImageUrl = announcement.imageUrl }
                    )
                }
                if (announcement.content.isNotBlank()) {
                    Text(
                        text = announcement.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (announcement.created.length >= 10) {
                    Text(
                        text = "发布于 ${announcement.created.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (isUnread) {
                Button(onClick = onMarkRead) {
                    Text("已读")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("关闭")
                }
            }
        },
        dismissButton = {
            if (isUnread) {
                TextButton(onClick = onDismiss) {
                    Text("稍后再看")
                }
            }
        }
    )

    previewImageUrl?.let { url ->
        AnnouncementImagePreviewDialog(
            imageUrl = url,
            onDismiss = { previewImageUrl = null }
        )
    }
}

@Composable
private fun AnnouncementImagePreviewDialog(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable { onDismiss() }
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "公告大图",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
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

@Composable
private fun AnnouncementsListDialog(
    announcements: List<AnnouncementItem>,
    readIds: Set<String>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: 未读, 1: 历史
    var selectedAnnouncement by remember { mutableStateOf<AnnouncementItem?>(null) }
    val unreadList = remember(announcements, readIds) { announcements.filter { it.id !in readIds } }
    val historyList = remember(announcements, readIds) { announcements.filter { it.id in readIds } }
    val displayList = if (selectedTab == 0) unreadList else historyList

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("系统通知", style = MaterialTheme.typography.titleMedium)
                if (unreadList.isNotEmpty()) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("一键全部已读")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("未读 (${unreadList.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("历史 (${historyList.size})") }
                    )
                }

                if (displayList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedTab == 0) "暂无未读公告" else "暂无历史公告",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayList, key = { it.id }) { item ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedAnnouncement = item }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.title.ifBlank { "系统公告" },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (item.created.length >= 10) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = item.created.take(10),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val previewText = item.content.ifBlank {
                                            if (item.imageUrl.isNotBlank()) "[图片公告]" else "点击查看详情"
                                        }
                                        Text(
                                            text = previewText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (item.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = item.imageUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )

    selectedAnnouncement?.let { detail ->
        val isUnread = detail.id !in readIds
        AnnouncementDetailDialog(
            announcement = detail,
            isUnread = isUnread,
            onMarkRead = {
                onMarkRead(detail.id)
                selectedAnnouncement = null
            },
            onDismiss = { selectedAnnouncement = null }
        )
    }
}
