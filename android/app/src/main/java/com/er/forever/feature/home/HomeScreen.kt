package com.er.forever.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LocationOn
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.model.HomeModuleKey
import com.er.forever.core.network.dto.ActivityItemDto
import com.er.forever.core.ui.theme.HOME_CARD_GRADIENTS
import com.er.forever.core.ui.theme.HomeCardBgType
import com.er.forever.core.ui.theme.HomeCardBackgroundLayers
import com.er.forever.core.ui.theme.HomeCardLayout
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import com.er.forever.core.ui.theme.parseColorOrDefault
import com.er.forever.core.ui.theme.resolveCardTextColors
import com.er.forever.core.util.CountdownItem
import com.er.forever.core.util.DateCalculator
import com.er.forever.feature.house.FulfillCouponDialog
import kotlinx.coroutines.delay
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

private enum class AnniversaryCategory(val label: String) {
    ALL("全部"),
    UPCOMING("即将到来"),
    MILESTONE("里程碑"),
    PAST("已过去")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateTab: (String) -> Unit = {},
    suppressAnnouncementPopup: Boolean = false,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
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
    var selectedAnniversaryCategory by remember { mutableStateOf(AnniversaryCategory.ALL) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.countdowns, draggingId) {
        if (draggingId == null) {
            localCountdowns = state.countdowns
        }
    }

    val displayedCountdowns = remember(localCountdowns, selectedAnniversaryCategory) {
        when (selectedAnniversaryCategory) {
            AnniversaryCategory.ALL -> localCountdowns
            AnniversaryCategory.UPCOMING -> localCountdowns.filter { it.daysRemaining >= 0 }
            AnniversaryCategory.MILESTONE -> localCountdowns
                .filter { it.isMilestone }
                .sortedWith(
                    compareBy<CountdownItem> { it.daysRemaining < 0 }
                        .thenBy { kotlin.math.abs(it.daysRemaining) }
                )
            AnniversaryCategory.PAST -> localCountdowns
                .filter { it.daysRemaining < 0 }
                .sortedBy { kotlin.math.abs(it.daysRemaining) }
        }
    }

    DisposableEffect(Unit) {
        viewModel.startRealtime()
        onDispose { viewModel.stopRealtime() }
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
                    val displayTitle = state.homeTitle.let {
                        if (it.isBlank() || it == "我们俩") s.appName else it
                    }
                    Text(
                        text = displayTitle,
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
                                contentDescription = s.announcementsTitle,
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
                                contentDescription = s.refresh,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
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
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 12.dp,
                end = 20.dp,
                bottom = 12.dp + LocalLiquidGlassBottomPadding.current
            ),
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
                    diaryCount = state.diaryCount,
                    pinCount = state.pinCount,
                    completedTodoCount = state.completedTodoCount,
                    onCycleMode = viewModel::cycleCounterMode,
                    onEditStartDate = { showStartDatePicker = true },
                    onClickDiaries = { onNavigateTab("diary") },
                    onClickPins = { onNavigateTab("map") },
                    onClickTodos = { onNavigateTab("diary_todo") }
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
                                onSelectMonth = viewModel::selectMoodMonth,
                                onClickTodayCheckIn = { showMoodSheet = true }
                            )
                        }
                    }

                    HomeModuleKey.BUCKET_LIST.key -> {
                        item(key = "module_bucket_list") {
                            HomeBucketListCard(
                                totalCount = state.bucketTotalCount,
                                doneCount = state.bucketDoneCount,
                                nextTitle = state.bucketNextTitle,
                                onClick = { onNavigateTab("diary_bucket") }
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

                        item(key = "module_anniversary_categories") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnniversaryCategory.entries.forEach { category ->
                                    LiquidGlassChip(
                                        selected = selectedAnniversaryCategory == category,
                                        label = category.label,
                                        onClick = { selectedAnniversaryCategory = category }
                                    )
                                }
                            }
                        }

                        if (displayedCountdowns.isEmpty()) {
                            val emptyText = when (selectedAnniversaryCategory) {
                                AnniversaryCategory.ALL -> "还没有纪念日，点击右上角「+ 添加」记录生日或重要日子。"
                                AnniversaryCategory.UPCOMING -> "暂无即将到来的纪念日。"
                                AnniversaryCategory.MILESTONE -> "暂无里程碑记录，可在添加或编辑纪念日时开启「设为里程碑」。"
                                AnniversaryCategory.PAST -> "暂无已过去的纪念日。"
                            }
                            item(key = "module_anniversary_empty") {
                                Card(
                                    modifier = erCardModifier(Modifier.fillMaxWidth()),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                                ) {
                                    Text(
                                        text = emptyText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(displayedCountdowns, key = { it.id }) { item ->
                                val isDragging = draggingId == item.id
                                val dragModifier = if (selectedAnniversaryCategory == AnniversaryCategory.ALL) {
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
                                                        if (nextItem.pinned == item.pinned) {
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
                                                        if (prevItem.pinned == item.pinned) {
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
                                                        .filter { it.pinned == item.pinned }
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
            onSave = { title, date, isLunar, yearly, isMilestone, pinned ->
                viewModel.saveAnniversary(
                    existingId = target?.id,
                    title = title,
                    date = date,
                    isLunar = isLunar,
                    yearly = yearly,
                    isMilestone = isMilestone,
                    pinned = pinned,
                    sortOrder = target?.sortOrder ?: 0
                ) {
                    showCreateAnniversary = false
                    editingAnniversary = null
                }
            },
            onDelete = target?.let { item ->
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
    diaryCount: Int,
    pinCount: Int,
    completedTodoCount: Int,
    onCycleMode: () -> Unit,
    onEditStartDate: () -> Unit,
    onClickDiaries: () -> Unit,
    onClickPins: () -> Unit,
    onClickTodos: () -> Unit
) {
    val s = LocalAppStrings.current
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

    val selfName = selfNickname.ifBlank { "我" }
    val partnerName = partnerNickname.ifBlank { s.partnerFallback }
    val counterMainText = when {
        startDate == null -> s.setStartDateHint
        mode == CounterDisplayMode.DAYS -> {
            val days = DateCalculator.daysTogether(startDate, now.toLocalDate())
            "${s.togetherDaysPrefix} $days ${s.togetherDaysSuffix}"
        }
        mode == CounterDisplayMode.YMD -> {
            val (years, months, days) = DateCalculator.ymdTogether(startDate, now.toLocalDate())
            buildString {
                if (years > 0) append("$years${s.unitYear}")
                if (months > 0 || years > 0) append("$months${s.unitMonth}")
                append("$days${s.unitDay}")
            }
        }
        else -> {
            val live = DateCalculator.liveDuration(startDate, now)
            "%d %s %02d:%02d:%02d".format(
                live.days,
                s.togetherDaysSuffix,
                live.hours,
                live.minutes,
                live.seconds
            )
        }
    }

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

            when (cardStyle.layout) {
                HomeCardLayout.CLASSIC -> {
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
                                AvatarBadge(name = selfName, avatarUrl = selfAvatarUrl)
                                Text(
                                    text = selfName,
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
                                    text = partnerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                AvatarBadge(name = partnerName, avatarUrl = partnerAvatarUrl)
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = counterMainText,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = when {
                                    startDate == null -> 22.sp
                                    mode == CounterDisplayMode.DAYS -> 32.sp
                                    mode == CounterDisplayMode.YMD -> 30.sp
                                    else -> 28.sp
                                }
                            ),
                            color = textColors.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onEditStartDate)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (startDateStr.isNotBlank()) String.format(s.sinceDateFmt, startDateStr) else s.setStartDateHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.subtitle
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = s.clickToEdit,
                                tint = textColors.subtitle,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                HomeCardLayout.POSTER_STATS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AvatarBadge(name = selfName, avatarUrl = selfAvatarUrl, size = 64.dp)
                                Text(
                                    text = selfName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "我",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.subtitle
                                )
                            }

                            Box(
                                modifier = Modifier.padding(bottom = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = textColors.heart.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = heartScale
                                            scaleY = heartScale
                                        }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AvatarBadge(name = partnerName, avatarUrl = partnerAvatarUrl, size = 64.dp)
                                Text(
                                    text = partnerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "TA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.subtitle
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = counterMainText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = when {
                                    startDate == null -> 20.sp
                                    mode == CounterDisplayMode.DAYS -> 24.sp
                                    else -> 22.sp
                                }
                            ),
                            color = textColors.primary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onEditStartDate)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (startDateStr.isNotBlank()) String.format(s.sinceDateFmt, startDateStr) else s.setStartDateHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.subtitle
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = s.clickToEdit,
                                tint = textColors.subtitle,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(diaryCount.toString(), "篇日记", onClickDiaries),
                                Triple(pinCount.toString(), "个足迹", onClickPins),
                                Triple(completedTodoCount.toString(), "件完成待办", onClickTodos)
                            ).forEach { (num, label, action) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = action)
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = num,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp
                                        ),
                                        color = textColors.primary
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColors.subtitle
                                    )
                                }
                            }
                        }
                    }
                }

                HomeCardLayout.EDITORIAL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.width(56.dp).height(34.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                    ) {
                                        AvatarBadge(name = selfName, avatarUrl = selfAvatarUrl, size = 34.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 22.dp)
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                    ) {
                                        AvatarBadge(name = partnerName, avatarUrl = partnerAvatarUrl, size = 34.dp)
                                    }
                                }
                                Text(
                                    text = "$selfName & $partnerName",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = textColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = textColors.heart,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                    }
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (startDate != null && mode == CounterDisplayMode.DAYS) {
                                val days = DateCalculator.daysTogether(startDate, now.toLocalDate())
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = days.toString(),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 46.sp
                                        ),
                                        color = textColors.primary
                                    )
                                    Text(
                                        text = "DAYS TOGETHER",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColors.subtitle,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = counterMainText,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (startDate == null) 22.sp else 28.sp
                                    ),
                                    color = textColors.primary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onEditStartDate)
                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = if (startDateStr.isNotBlank()) String.format(s.sinceDateFmt, startDateStr) else s.setStartDateHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColors.subtitle
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = s.clickToEdit,
                                    tint = textColors.subtitle,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(textColors.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple(Icons.Outlined.AutoStories, "$diaryCount 篇日记", onClickDiaries),
                                Triple(Icons.Outlined.LocationOn, "$pinCount 个足迹", onClickPins),
                                Triple(Icons.Outlined.CheckCircle, "$completedTodoCount 待办", onClickTodos)
                            ).forEach { (icon, text, action) ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = action)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = textColors.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColors.title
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
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = counterMainText,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (mode == CounterDisplayMode.LIVE) 20.sp else 24.sp
                                    ),
                                    color = textColors.primary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onEditStartDate)
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (startDateStr.isNotBlank()) "$selfName ♥ $partnerName · $startDateStr" else s.setStartDateHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textColors.subtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = s.clickToEdit,
                                        tint = textColors.subtitle,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(modifier = Modifier.width(68.dp).height(42.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                ) {
                                    AvatarBadge(name = selfName, avatarUrl = selfAvatarUrl, size = 42.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .offset(x = 26.dp)
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                ) {
                                    AvatarBadge(name = partnerName, avatarUrl = partnerAvatarUrl, size = 42.dp)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("日记 $diaryCount", onClickDiaries, "日记"),
                                Triple("足迹 $pinCount", onClickPins, "足迹"),
                                Triple("待办 $completedTodoCount", onClickTodos, "待办")
                            ).forEach { (label, action, _) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(textColors.primary.copy(alpha = 0.10f))
                                        .clickable(onClick = action)
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColors.title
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
private fun AvatarBadge(
    name: String,
    avatarUrl: String?,
    size: Dp = 30.dp
) {
    Box(
        modifier = Modifier
            .size(size)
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
                style = if (size >= 48.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge,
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
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MoodTileCard(
            ownerLabel = "${selfNickname.ifBlank { "我" }}的心情",
            mood = myMood,
            moodOptions = moodOptions,
            emptyHint = "点这里打卡今日心情",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onClickMyMood)
        )
        MoodTileCard(
            ownerLabel = "${partnerNickname.ifBlank { "TA" }}的心情",
            mood = partnerMood,
            moodOptions = moodOptions,
            emptyHint = "今天还没有打卡",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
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
    onSelectMonth: (YearMonth) -> Unit,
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

    var isExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(today) }
    val currentExpanded by rememberUpdatedState(isExpanded)

    LaunchedEffect(yearMonth) {
        if (YearMonth.from(selectedDate) != yearMonth) {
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
    }

    val currentWeekStart = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    }
    val selectedWeekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    }
    val canStepNext = if (isExpanded) {
        yearMonth.isBefore(currentMonth)
    } else {
        selectedWeekStart.isBefore(currentWeekStart)
    }

    val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
    val weeks = (0 until totalCells).chunked(7)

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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (isExpanded) {
                                onPrevMonth()
                            } else {
                                val prevDate = selectedDate.minusWeeks(1)
                                selectedDate = prevDate
                                val targetYm = YearMonth.from(prevDate)
                                if (targetYm != yearMonth) onSelectMonth(targetYm)
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "上一周/月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${yearMonth.year}年${yearMonth.monthValue}月",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isExpanded = !isExpanded }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "今天",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedDate = today
                                if (yearMonth != currentMonth) onSelectMonth(currentMonth)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    IconButton(
                        onClick = {
                            if (isExpanded) {
                                onNextMonth()
                            } else {
                                val nextDate = selectedDate.plusWeeks(1).let {
                                    if (it.isAfter(today)) today else it
                                }
                                selectedDate = nextDate
                                val targetYm = YearMonth.from(nextDate)
                                if (targetYm != yearMonth) onSelectMonth(targetYm)
                            }
                        },
                        enabled = canStepNext,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "下一周/月",
                            tint = if (canStepNext) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                }
            }

            // 周日 ~ 周六表头 + 日历格子 + 底部把手
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("日", "一", "二", "三", "四", "五", "六").forEach { weekLabel ->
                        Text(
                            text = weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedContent(
                    targetState = isExpanded,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)))
                            .using(
                                SizeTransform(
                                    clip = true,
                                    sizeAnimationSpec = { _, _ ->
                                        tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                    }
                                )
                            )
                    },
                    label = "moodCalendarExpand"
                ) { expanded ->
                    if (!expanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (0..6).forEach { offset ->
                                val date = selectedWeekStart.plusDays(offset.toLong())
                                MoodCalendarDayCell(
                                    date = date,
                                    today = today,
                                    isSelected = date == selectedDate,
                                    record = moodsByDate[date.toString()],
                                    moodOptions = moodOptions,
                                    onClick = {
                                        selectedDate = date
                                        val targetYm = YearMonth.from(date)
                                        if (targetYm != yearMonth && !targetYm.isAfter(currentMonth)) {
                                            onSelectMonth(targetYm)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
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
                                            MoodCalendarDayCell(
                                                date = date,
                                                today = today,
                                                isSelected = date == selectedDate,
                                                record = moodsByDate[date.toString()],
                                                moodOptions = moodOptions,
                                                onClick = { selectedDate = date },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 底部下拉/收起把手（仅按住此处上下拖动或点击切换展开/收起）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            var dragSum = 0f
                            var toggled = false
                            detectVerticalDragGestures(
                                onDragStart = {
                                    dragSum = 0f
                                    toggled = false
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragSum += dragAmount
                                    if (!currentExpanded && !toggled && dragSum > 36f) {
                                        toggled = true
                                        isExpanded = true
                                    } else if (currentExpanded && !toggled && dragSum < -36f) {
                                        toggled = true
                                        isExpanded = false
                                    }
                                }
                            )
                        }
                        .clickable { isExpanded = !isExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                }
            }

            selectedDate.let { date ->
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
private fun MoodCalendarDayCell(
    date: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    record: MoodDayRecord?,
    moodOptions: List<MoodOption>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val myEmoji = record?.myMood?.let { MoodCatalog.find(it.mood, moodOptions)?.emoji ?: "💗" }
    val partnerEmoji = record?.partnerMood?.let { MoodCatalog.find(it.mood, moodOptions)?.emoji ?: "💗" }
    val isToday = date == today
    val isFuture = date.isAfter(today)

    Box(
        modifier = modifier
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
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = date.dayOfMonth.toString(),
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

@Composable
private fun MoodCalendarDetailRow(
    ownerName: String,
    mood: MoodEntity?,
    moodOptions: List<MoodOption>
) {
    val option = mood?.let { MoodCatalog.find(it.mood, moodOptions) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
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
            }
        }
        if (mood != null && mood.note.isNotBlank()) {
            Text(
                text = mood.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            modifier = erCardModifier(Modifier.fillMaxWidth()),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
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
                            text = DateCalculator.formatUtcToLocalDate(item.created),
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
        modifier = erCardModifier(modifier),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
        modifier = erCardModifier(baseModifier),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (item.daysRemaining == 0L) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                erCardContainerColor()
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
                    }
                    if (item.isLunar) {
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
                .verticalScroll(rememberScrollState())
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
                onValueChange = { if (it.length <= 120) note = it },
                label = { Text("想对 TA 说的一句话（可选）") },
                minLines = 2,
                maxLines = 4,
                supportingText = {
                    Text(
                        text = "${note.length}/120",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                },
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
    onSave: (title: String, date: String, isLunar: Boolean, yearly: Boolean, isMilestone: Boolean, pinned: Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var dateText by remember { mutableStateOf(initialItem?.rawDate ?: LocalDate.now().toString()) }
    var isLunar by remember { mutableStateOf(initialItem?.isLunar ?: false) }
    var yearly by remember { mutableStateOf(initialItem?.yearly ?: true) }
    var isMilestone by remember { mutableStateOf(initialItem?.isMilestone ?: false) }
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
                    label = { Text("纪念日名称") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("设为里程碑", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isMilestone, onCheckedChange = { isMilestone = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(title, dateText, isLunar, yearly, isMilestone, pinned)
                },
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
    val s = LocalAppStrings.current
    val imageList = remember(announcement) {
        announcement.imageUrls.ifEmpty {
            if (announcement.imageUrl.isNotBlank()) listOf(announcement.imageUrl) else emptyList()
        }
    }
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = s.systemAnnouncementLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (announcement.pinned) {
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
                }
                Text(
                    text = announcement.title.ifBlank { s.latestNoticeFallback },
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
                if (imageList.size == 1) {
                    AsyncImage(
                        model = imageList.first(),
                        contentDescription = announcement.title,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { previewIndex = 0 }
                    )
                } else if (imageList.size > 1) {
                    val pagerState = rememberPagerState(pageCount = { imageList.size })
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                AsyncImage(
                                    model = imageList[page],
                                    contentDescription = "${announcement.title} ${page + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { previewIndex = page }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${imageList.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(imageList.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }
                    }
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
                        text = String.format(
                            s.publishedAtFmt,
                            DateCalculator.formatUtcToLocalDate(announcement.created)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (isUnread) {
                Button(onClick = onMarkRead) {
                    Text(s.markAsRead)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(s.close)
                }
            }
        },
        dismissButton = {
            if (isUnread) {
                TextButton(onClick = onDismiss) {
                    Text(s.later)
                }
            }
        }
    )

    previewIndex?.let { startIndex ->
        AnnouncementImagePreviewDialog(
            imageUrls = imageList,
            initialPage = startIndex,
            onDismiss = { previewIndex = null }
        )
    }
}

@Composable
private fun AnnouncementImagePreviewDialog(
    imageUrls: List<String>,
    initialPage: Int = 0,
    onDismiss: () -> Unit
) {
    if (imageUrls.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, imageUrls.lastIndex),
        pageCount = { imageUrls.size }
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageUrls[page],
                        contentDescription = "公告大图 ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
            }
            if (imageUrls.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 22.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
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
    val s = LocalAppStrings.current
    var selectedTab by remember { mutableStateOf(0) } // 0: 未读(含置顶), 1: 历史
    var selectedAnnouncement by remember { mutableStateOf<AnnouncementItem?>(null) }
    val unreadList = remember(announcements, readIds) { announcements.filter { it.id !in readIds } }
    val pinnedList = remember(announcements) { announcements.filter { it.pinned } }
    val unreadTabItems = remember(pinnedList, unreadList) {
        pinnedList + unreadList.filter { !it.pinned }
    }
    val historyList = remember(announcements, readIds) { announcements.filter { it.id in readIds } }
    val displayList = if (selectedTab == 0) unreadTabItems else historyList

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.announcementsTitle, style = MaterialTheme.typography.titleMedium)
                if (unreadList.isNotEmpty()) {
                    TextButton(onClick = onMarkAllRead) {
                        Text(s.markAllRead)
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
                        text = { Text("${s.tabUnread} (${unreadList.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("${s.tabHistory} (${historyList.size})") }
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
                            text = if (selectedTab == 0) s.noUnreadAnnouncements else s.noHistoryAnnouncements,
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
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (item.pinned) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "置顶",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Text(
                                                text = item.title.ifBlank { s.systemAnnouncementLabel },
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        if (item.created.length >= 10) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = DateCalculator.formatUtcToLocalDate(item.created),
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
                                            if (item.imageUrl.isNotBlank()) s.imageAnnouncementTag else s.tapForDetail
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
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            ) {
                                                AsyncImage(
                                                    model = item.imageUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (item.imageUrls.size > 1) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .background(Color.Black.copy(alpha = 0.6f))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = "${item.imageUrls.size}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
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

@Composable
private fun HomeBucketListCard(
    totalCount: Int,
    doneCount: Int,
    nextTitle: String,
    onClick: () -> Unit
) {
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth())
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Text(text = "🎯", fontSize = 18.sp)
                    Text(
                        text = "恋爱清单",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (totalCount == 0) "去添加目标" else "已达成 $doneCount / $totalCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (totalCount > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }

            val subtitle = when {
                totalCount == 0 -> "从 28 项浪漫模板或自定义愿望开始，记录一起完成的里程碑 ✨"
                nextTitle.isNotBlank() -> "下一个约定：$nextTitle"
                else -> "当前恋爱清单已全部达成 🎉 点进去再添加新约定吧"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
