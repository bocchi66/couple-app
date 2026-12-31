package com.er.forever.feature.house

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stars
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.ChoreTemplateEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.RewardEntity
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LiquidGlassFab
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.LocalLiquidGlassEnabled
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import com.er.forever.core.ui.component.EmojiPickerField
import com.er.forever.core.util.DateCalculator
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val houseSubTabs = listOf("家务", "商店", "券包")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseScreen(
    viewModel: HouseViewModel = hiltViewModel()
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { houseSubTabs.size })
    val coroutineScope = rememberCoroutineScope()

    var showLedgerSheet by remember { mutableStateOf(false) }
    var showAddChoreTemplate by remember { mutableStateOf(false) }
    var deletingChoreTemplate by remember { mutableStateOf<ChoreTemplateEntity?>(null) }
    var checkingInTemplate by remember { mutableStateOf<ChoreTemplateEntity?>(null) }
    var confirmingLog by remember { mutableStateOf<ChoreLogEntity?>(null) }
    var withdrawingLog by remember { mutableStateOf<ChoreLogEntity?>(null) }
    var showAddReward by remember { mutableStateOf(false) }
    var usingCoupon by remember { mutableStateOf<CouponEntity?>(null) }
    var fulfillingCoupon by remember { mutableStateOf<CouponEntity?>(null) }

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
                    Text(
                        text = s.houseTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                actions = {
                    val pointsPillShape = RoundedCornerShape(16.dp)
                    val isGlass = LocalLiquidGlassEnabled.current
                    Row(
                        modifier = erCardModifier(Modifier, pointsPillShape)
                            .clip(pointsPillShape)
                            .background(
                                if (isGlass) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                            .clickable { showLedgerSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Stars,
                            contentDescription = "积分明细",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${state.myPoints} 分",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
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
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                windowInsets = WindowInsets(0)
            )
        },
        floatingActionButton = {
            if (pagerState.currentPage != 2) {
                LiquidGlassFab(
                    onClick = {
                        when (pagerState.currentPage) {
                            0 -> showAddChoreTemplate = true
                            1 -> showAddReward = true
                        }
                    },
                    icon = Icons.Outlined.Add,
                    contentDescription = "新建",
                    modifier = Modifier.padding(bottom = LocalLiquidGlassBottomPadding.current)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val tabTitles = listOf(s.houseTabChore, s.houseTabStore, s.houseTabCoupon)
            if (LocalLiquidGlassEnabled.current) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        LiquidGlassChip(
                            selected = pagerState.currentPage == index,
                            label = title,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                PrimaryTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            text = { Text(title) }
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> ChoresTab(
                        state = state,
                        onSeedDefaults = viewModel::seedDefaultChores,
                        onClickTemplate = { checkingInTemplate = it },
                        onDeleteTemplate = { deletingChoreTemplate = it },
                        onClickConfirmLog = { confirmingLog = it },
                        onRequestWithdrawLog = { withdrawingLog = it }
                    )
                    1 -> StoreTab(
                        state = state,
                        onSeedDefaults = viewModel::seedDefaultRewards,
                        onRedeem = viewModel::redeemReward,
                        onDeleteReward = viewModel::deleteReward
                    )
                    else -> CouponsTab(
                        state = state,
                        onClickUse = { usingCoupon = it },
                        onCancelUse = { viewModel.cancelCouponUse(it.id) },
                        onClickFulfill = { fulfillingCoupon = it }
                    )
                }
            }
        }
    }

    if (showLedgerSheet) {
        PointsLedgerSheet(
            state = state,
            onDismiss = { showLedgerSheet = false }
        )
    }

    withdrawingLog?.let { targetLog ->
        AlertDialog(
            onDismissRequest = { withdrawingLog = null },
            title = { Text("撤回打卡记录？") },
            text = { Text("确认撤回「${targetLog.templateName}」这条待确认的打卡吗？撤回后对方将不再看到确认提醒。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        withdrawingLog = null
                        viewModel.withdrawChoreLog(targetLog.id)
                    }
                ) {
                    Text("撤回", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { withdrawingLog = null }) {
                    Text("取消")
                }
            }
        )
    }

    deletingChoreTemplate?.let { targetTpl ->
        AlertDialog(
            onDismissRequest = { deletingChoreTemplate = null },
            title = { Text("删除家务项目？") },
            text = { Text("确认删除家务「${targetTpl.icon} ${targetTpl.name}」吗？删除后不会影响已有的打卡记录。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingChoreTemplate = null
                        viewModel.deleteChoreTemplate(targetTpl.id)
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingChoreTemplate = null }) {
                    Text("取消")
                }
            }
        )
    }

    if (showAddChoreTemplate) {
        AddChoreTemplateDialog(
            isBusy = state.isBusy,
            onDismiss = { showAddChoreTemplate = false },
            onSave = { name, icon, points ->
                viewModel.createChoreTemplate(name, icon, points) {
                    showAddChoreTemplate = false
                }
            }
        )
    }

    checkingInTemplate?.let { tpl ->
        ChoreCheckInDialog(
            template = tpl,
            isBusy = state.isBusy,
            onDismiss = { checkingInTemplate = null },
            onSubmit = { note, photoUri ->
                viewModel.submitChoreLog(tpl, note, photoUri) {
                    checkingInTemplate = null
                }
            }
        )
    }

    confirmingLog?.let { log ->
        ConfirmChoreDialog(
            log = log,
            partnerNickname = state.partnerNickname,
            isBusy = state.isBusy,
            onDismiss = { confirmingLog = null },
            onConfirm = { bonus ->
                viewModel.confirmChore(log.id, approve = true, bonus = bonus)
                confirmingLog = null
            },
            onReject = {
                viewModel.confirmChore(log.id, approve = false, bonus = 0)
                confirmingLog = null
            }
        )
    }

    if (showAddReward) {
        AddRewardDialog(
            state = state,
            isBusy = state.isBusy,
            onDismiss = { showAddReward = false },
            onSave = { name, icon, cost, performerId, validDays ->
                viewModel.createReward(name, icon, cost, performerId, validDays) {
                    showAddReward = false
                }
            }
        )
    }

    usingCoupon?.let { coupon ->
        UseCouponDialog(
            coupon = coupon,
            isBusy = state.isBusy,
            onDismiss = { usingCoupon = null },
            onConfirm = { useNote ->
                viewModel.useCoupon(coupon.id, useNote) {
                    usingCoupon = null
                }
            }
        )
    }

    fulfillingCoupon?.let { coupon ->
        FulfillCouponDialog(
            coupon = coupon,
            partnerNickname = state.partnerNickname,
            isBusy = state.isBusy,
            onDismiss = { fulfillingCoupon = null },
            onConfirm = { replyNote ->
                viewModel.fulfillCoupon(coupon.id, approve = true, replyNote = replyNote) {
                    fulfillingCoupon = null
                }
            },
            onReturn = { replyNote ->
                viewModel.fulfillCoupon(coupon.id, approve = false, replyNote = replyNote) {
                    fulfillingCoupon = null
                }
            }
        )
    }
}

@Composable
private fun HouseSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val searchShape = RoundedCornerShape(14.dp)
    val searchContainer = erCardContainerColor()
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "搜索",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "清空",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = searchShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = searchContainer,
            unfocusedContainerColor = searchContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = erCardModifier(modifier.fillMaxWidth(), searchShape)
    )
}

@Composable
private fun TodosTab(
    state: HouseUiState,
    onToggle: (TodoEntity) -> Unit,
    onEdit: (TodoEntity) -> Unit,
    onRequestDelete: (TodoEntity) -> Unit,
    onRequestClearCompleted: () -> Unit
) {
    if (state.pendingTodos.isEmpty() && state.completedTodos.isEmpty()) {
        EmptyHintCard("还没有待办事项，点右下角「+」添加购物清单、约会计划或家务待办。")
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var completedCollapsed by remember { mutableStateOf(false) }

    val templateNames = remember(state.choreTemplates) {
        state.choreTemplates.associate { it.id to it.name }
    }
    val q = searchQuery.trim()
    val filteredPending = remember(state.pendingTodos, q, templateNames) {
        if (q.isBlank()) state.pendingTodos
        else state.pendingTodos.filter { todo ->
            todo.title.contains(q, ignoreCase = true) ||
                todo.due.contains(q, ignoreCase = true) ||
                templateNames[todo.choreTemplate]?.contains(q, ignoreCase = true) == true
        }
    }
    val filteredCompleted = remember(state.completedTodos, q, templateNames) {
        if (q.isBlank()) state.completedTodos
        else state.completedTodos.filter { todo ->
            todo.title.contains(q, ignoreCase = true) ||
                todo.due.contains(q, ignoreCase = true) ||
                templateNames[todo.choreTemplate]?.contains(q, ignoreCase = true) == true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 16.dp,
            end = 20.dp,
            bottom = 16.dp + LocalLiquidGlassBottomPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HouseSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "搜索待办标题、截止日期、关联家务..."
            )
        }

        if (filteredPending.isEmpty() && filteredCompleted.isEmpty()) {
            item {
                EmptyHintCard("没有找到匹配的待办事项。")
            }
        }

        if (filteredPending.isNotEmpty()) {
            item {
                Text(
                    text = "待完成（${filteredPending.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(filteredPending, key = { it.id }) { todo ->
                TodoRowCard(
                    todo = todo,
                    state = state,
                    onToggle = { onToggle(todo) },
                    onEdit = { onEdit(todo) },
                    onDelete = { onRequestDelete(todo) }
                )
            }
        }

        if (filteredCompleted.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { completedCollapsed = !completedCollapsed }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "已完成（${filteredCompleted.size}）",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (completedCollapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                            contentDescription = if (completedCollapsed) "展开" else "折叠",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    TextButton(
                        onClick = onRequestClearCompleted,
                        enabled = !state.isBusy
                    ) {
                        Text(LocalAppStrings.current.clearCompleted, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (!completedCollapsed) {
                items(filteredCompleted, key = { it.id }) { todo ->
                    TodoRowCard(
                        todo = todo,
                        state = state,
                        onToggle = { onToggle(todo) },
                        onEdit = { onEdit(todo) },
                        onDelete = { onRequestDelete(todo) }
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun TodoRowCard(
    todo: TodoEntity,
    state: HouseUiState,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val assigneeName = when (todo.assignee) {
        state.selfId -> state.selfNickname
        state.partnerId -> state.partnerNickname
        else -> ""
    }
    val linkedTemplate = state.choreTemplates.firstOrNull { it.id == todo.choreTemplate }

    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth())
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (todo.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = "切换完成",
                    tint = if (todo.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val isOverdue = !todo.done &&
                todo.due.isNotBlank() &&
                (DateCalculator.parseLocalDateOrNull(todo.due)?.isBefore(LocalDate.now()) == true)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (todo.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (todo.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOverdue) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = LocalAppStrings.current.overdueTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                val meta = buildList {
                    if (assigneeName.isNotBlank()) add("负责：$assigneeName")
                    if (todo.due.isNotBlank()) add("截止：${todo.due}")
                    if (linkedTemplate != null) add("完成自动打卡「${linkedTemplate.name}」+${linkedTemplate.points}分")
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ChoresTab(
    state: HouseUiState,
    onSeedDefaults: () -> Unit,
    onClickTemplate: (ChoreTemplateEntity) -> Unit,
    onDeleteTemplate: (ChoreTemplateEntity) -> Unit,
    onClickConfirmLog: (ChoreLogEntity) -> Unit,
    onRequestWithdrawLog: (ChoreLogEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim()
    val filteredTemplates = remember(state.choreTemplates, q) {
        if (q.isBlank()) state.choreTemplates
        else state.choreTemplates.filter { it.name.contains(q, ignoreCase = true) }
    }
    val filteredLogs = remember(state.recentChoreLogs, q) {
        if (q.isBlank()) state.recentChoreLogs
        else state.recentChoreLogs.filter {
            it.templateName.contains(q, ignoreCase = true) ||
                it.note.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 16.dp,
            end = 20.dp,
            bottom = 16.dp + LocalLiquidGlassBottomPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HouseSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "搜索家务项目或打卡记录..."
            )
        }
        if (state.pendingConfirmLogs.isNotEmpty()) {
            item {
                Text(
                    text = "待你确认（${state.pendingConfirmLogs.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(state.pendingConfirmLogs, key = { "confirm_${it.id}" }) { log ->
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth())
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onClickConfirmLog(log) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (LocalLiquidGlassEnabled.current) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${state.partnerNickname} 完成了「${log.templateName}」",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "基础 +${log.points} 分 · 点击确认或加分",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (log.photo.isNotBlank()) {
                            AsyncImage(
                                model = log.photo,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "点一下快速打卡",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (state.choreTemplates.isEmpty()) {
            item {
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth()),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "还没有家务项目，可以一键导入常用家务（洗碗、做饭、买菜等），或点右下角自定义。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onSeedDefaults, enabled = !state.isBusy) {
                            Text("一键导入常用家务")
                        }
                    }
                }
            }
        } else if (filteredTemplates.isEmpty()) {
            item {
                EmptyHintCard("没有找到匹配的家务项目。")
            }
        } else {
            val rows = filteredTemplates.chunked(2)
            items(rows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { tpl ->
                        Card(
                            modifier = erCardModifier(Modifier.weight(1f))
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onClickTemplate(tpl) },
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "${tpl.icon} ${tpl.name}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "+${tpl.points} 分",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteTemplate(tpl) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (filteredLogs.isNotEmpty()) {
            item {
                Text(
                    text = "最近打卡记录",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(filteredLogs, key = { it.id }) { log ->
                val who = if (log.user == state.selfId) state.selfNickname else state.partnerNickname
                val statusLabel = when (log.status) {
                    "pending" -> "待确认"
                    "confirmed" -> "已确认 +${log.points + log.bonus}"
                    "auto" -> "自动入账 +${log.points}"
                    "rejected" -> "已驳回"
                    else -> log.status
                }
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth()),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$who · ${log.templateName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DateCalculator.formatUtcToLocalDateTime(log.created),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (log.status == "rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            if (log.status == "pending" && log.user == state.selfId) {
                                TextButton(
                                    onClick = { onRequestWithdrawLog(log) },
                                    enabled = !state.isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("撤回", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun StoreTab(
    state: HouseUiState,
    onSeedDefaults: () -> Unit,
    onRedeem: (String) -> Unit,
    onDeleteReward: (String) -> Unit
) {
    if (state.rewards.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "奖励商店还是空的，可以一键导入奶茶券、按摩券等示例奖励，或点右下角自定义。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onSeedDefaults, enabled = !state.isBusy) {
                        Text("一键导入示例奖励")
                    }
                }
            }
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var pendingDeactivateReward by remember { mutableStateOf<RewardEntity?>(null) }
    val q = searchQuery.trim()
    val filteredRewards = remember(state.rewards, q) {
        if (q.isBlank()) state.rewards
        else state.rewards.filter { reward ->
            reward.name.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 16.dp,
            end = 20.dp,
            bottom = 16.dp + LocalLiquidGlassBottomPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HouseSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "搜索奖励名称..."
            )
        }
        if (filteredRewards.isEmpty()) {
            item { EmptyHintCard("没有找到匹配的奖励。") }
        }
        items(filteredRewards, key = { it.id }) { reward ->
            val performerName = when (reward.performer) {
                state.selfId -> state.selfNickname
                state.partnerId -> state.partnerNickname
                else -> "双方均可"
            }
            val canAfford = state.myPoints >= reward.cost
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = reward.icon.ifBlank { "🎁" }, fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = reward.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val validText = if (reward.validDays > 0) "有效期 ${reward.validDays} 天" else "长期有效"
                        Text(
                            text = "由 $performerName 履行 · $validText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = { onRedeem(reward.id) },
                            enabled = canAfford && !state.isBusy,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("${reward.cost} 分兑换")
                        }
                        Text(
                            text = "下架",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { pendingDeactivateReward = reward }
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    pendingDeactivateReward?.let { reward ->
        AlertDialog(
            onDismissRequest = { pendingDeactivateReward = null },
            title = { Text("确认下架商品？") },
            text = {
                Text("确定要下架「${reward.name}」吗？下架后将不再显示在商店中，已兑换的券不受影响。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeactivateReward = null
                        onDeleteReward(reward.id)
                    }
                ) {
                    Text("下架")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeactivateReward = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun CouponsTab(
    state: HouseUiState,
    onClickUse: (CouponEntity) -> Unit,
    onCancelUse: (CouponEntity) -> Unit,
    onClickFulfill: (CouponEntity) -> Unit
) {
    if (state.pendingFulfillCoupons.isEmpty() && state.myCoupons.isEmpty()) {
        EmptyHintCard("券包还是空的，去「商店」用积分兑换一张奖励券吧。")
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim()
    val filteredPendingFulfill = remember(state.pendingFulfillCoupons, q) {
        if (q.isBlank()) state.pendingFulfillCoupons
        else state.pendingFulfillCoupons.filter {
            it.rewardName.contains(q, ignoreCase = true) ||
                it.useNote.contains(q, ignoreCase = true)
        }
    }
    val filteredMyCoupons = remember(state.myCoupons, q) {
        if (q.isBlank()) state.myCoupons
        else state.myCoupons.filter {
            it.rewardName.contains(q, ignoreCase = true) ||
                it.useNote.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 16.dp,
            end = 20.dp,
            bottom = 16.dp + LocalLiquidGlassBottomPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HouseSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "搜索券名或使用备注..."
            )
        }

        if (filteredPendingFulfill.isEmpty() && filteredMyCoupons.isEmpty()) {
            item { EmptyHintCard("没有找到匹配的奖励券。") }
        }

        if (filteredPendingFulfill.isNotEmpty()) {
            item {
                Text(
                    text = "待我兑现（${filteredPendingFulfill.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(filteredPendingFulfill, key = { "fulfill_${it.id}" }) { coupon ->
                Card(
                    modifier = erCardModifier(Modifier.fillMaxWidth())
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onClickFulfill(coupon) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (LocalLiquidGlassEnabled.current) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = coupon.rewardIcon.ifBlank { "🎫" }, fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${state.partnerNickname} 正在使用「${coupon.rewardName}」",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (coupon.useNote.isNotBlank()) "使用备注：${coupon.useNote}" else "点击确认已兑现或暂缓退回",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onClickFulfill(coupon) },
                            enabled = !state.isBusy
                        ) {
                            Text("处理")
                        }
                    }
                }
            }
        }

        if (filteredMyCoupons.isNotEmpty()) {
            item {
                Text(
                    text = "我的券包（${filteredMyCoupons.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        items(filteredMyCoupons, key = { it.id }) { coupon ->
            val statusText = when (coupon.status) {
                "unused" -> "可使用"
                "requested" -> "已递出，等待对方确认"
                "fulfilled" -> "已兑现"
                "expired" -> "已过期"
                else -> coupon.status
            }
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth()),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = coupon.rewardIcon.ifBlank { "🎫" }, fontSize = 26.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = coupon.rewardName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val exp = if (coupon.expiresAt.isNotBlank()) " · 有效期至 ${coupon.expiresAt.take(10)}" else ""
                        val fulfilledTime = if (coupon.fulfilledAt.isNotBlank()) " · ${DateCalculator.formatUtcToLocalDate(coupon.fulfilledAt)}" else ""
                        Text(
                            text = "$statusText$exp$fulfilledTime",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (coupon.status == "requested") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (coupon.useNote.isNotBlank() && coupon.status == "requested") {
                            Text(
                                text = "我的备注：${coupon.useNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (coupon.replyNote.isNotBlank()) {
                            Text(
                                text = "TA 的回复：${coupon.replyNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    when (coupon.status) {
                        "unused" -> {
                            OutlinedButton(
                                onClick = { onClickUse(coupon) },
                                enabled = !state.isBusy
                            ) {
                                Text("使用")
                            }
                        }
                        "requested" -> {
                            TextButton(
                                onClick = { onCancelUse(coupon) },
                                enabled = !state.isBusy
                            ) {
                                Text("撤回")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UseCouponDialog(
    coupon: CouponEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (useNote: String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("使用「${coupon.rewardName}」") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "递出后对方将在首页和「家 → 券包」看到你的兑现请求。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("附带一句话备注（可选，如三分糖少冰）") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note) }, enabled = !isBusy) {
                Text(if (isBusy) "提交中..." else "确认使用")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
internal fun FulfillCouponDialog(
    coupon: CouponEntity,
    partnerNickname: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (replyNote: String) -> Unit,
    onReturn: (replyNote: String) -> Unit
) {
    var replyNote by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${coupon.rewardIcon.ifBlank { "🎫" }} $partnerNickname 想使用「${coupon.rewardName}」") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (coupon.useNote.isNotBlank()) {
                    Text(
                        text = "对方备注：${coupon.useNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = replyNote,
                    onValueChange = { if (it.length <= 120) replyNote = it },
                    label = { Text("回复一句话（可选，如已买好 / 明晚补上）") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(replyNote) }, enabled = !isBusy) {
                Text("确认已兑现")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onReturn(replyNote) }, enabled = !isBusy) {
                    Text("暂缓退回", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun EmptyHintCard(text: String) {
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
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PointsLedgerSheet(
    state: HouseUiState,
    onDismiss: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "积分账本",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(14.dp)
                ) {
                    Column {
                        Text(state.selfNickname, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${state.myPoints} 分",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp)
                ) {
                    Column {
                        Text(state.partnerNickname, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${state.partnerPoints} 分",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (state.ledgerItems.isEmpty()) {
                Text(
                    text = "暂无积分流水记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.ledgerItems, key = { it.id }) { item ->
                        val who = if (item.user == state.selfId) state.selfNickname else state.partnerNickname
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$who · ${item.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = DateCalculator.formatUtcToLocalDateTime(item.created),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (item.delta >= 0) "+${item.delta}" else "${item.delta}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.delta >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TodoEditorDialog(
    initialTodo: TodoEntity? = null,
    state: HouseUiState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, assignee: String, due: String, templateId: String) -> Unit
) {
    var title by remember(initialTodo?.id) { mutableStateOf(initialTodo?.title.orEmpty()) }
    var assignee by remember(initialTodo?.id) { mutableStateOf(initialTodo?.assignee.orEmpty()) }
    var due by remember(initialTodo?.id) { mutableStateOf(initialTodo?.due.orEmpty()) }
    var selectedTemplateId by remember(initialTodo?.id) { mutableStateOf(initialTodo?.choreTemplate.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTodo == null) "新建待办" else "修改待办") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("待办内容") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("截止日期（可选）") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "选日期")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val todayStr = LocalDate.now().toString()
                    val tomorrowStr = LocalDate.now().plusDays(1).toString()
                    listOf("今天" to todayStr, "明天" to tomorrowStr).forEach { (label, dateVal) ->
                        val selected = due == dateVal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { due = dateVal }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (due.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { due = "" }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("清除", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("负责人", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("" to "都可以", state.selfId to state.selfNickname, state.partnerId to state.partnerNickname)
                        .filter { it.second.isNotBlank() }
                        .forEach { (id, label) ->
                            val selected = assignee == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { assignee = id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                }
                if (state.choreTemplates.isNotEmpty()) {
                    Text("关联家务（完成时自动打卡）", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.choreTemplates.forEach { tpl ->
                            val selected = selectedTemplateId == tpl.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        selectedTemplateId = if (selected) "" else tpl.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("${tpl.icon} ${tpl.name}+${tpl.points}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, assignee, due, selectedTemplateId) }, enabled = !isBusy) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (showDatePicker) {
        val initialMillis = (DateCalculator.parseLocalDateOrNull(due) ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val chosenMillis = pickerState.selectedDateMillis ?: initialMillis
                    due = Instant.ofEpochMilli(chosenMillis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun AddChoreTemplateDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, points: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🧹") }
    var pointsStr by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加家务项目") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称（如 擦桌子）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                EmojiPickerField(
                    label = "图标 Emoji",
                    selectedEmoji = icon,
                    onEmojiSelected = { icon = it },
                    defaultCategoryIndex = 0
                )
                OutlinedTextField(
                    value = pointsStr,
                    onValueChange = { pointsStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("分值") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, icon, pointsStr.toIntOrNull() ?: 0) },
                enabled = !isBusy
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun ChoreCheckInDialog(
    template: ChoreTemplateEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (note: String, photoUri: Uri?) -> Unit
) {
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("打卡 · ${template.icon} ${template.name}（+${template.points}分）") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri == null) "拍照/选图凭证（可选）" else "重新选图")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(note, photoUri) }, enabled = !isBusy) {
                Text(if (isBusy) "提交中..." else "提交打卡")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun ConfirmChoreDialog(
    log: ChoreLogEntity,
    partnerNickname: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (bonus: Int) -> Unit,
    onReject: () -> Unit
) {
    var bonus by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认 $partnerNickname 的打卡") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("家务：${log.templateName}（基础 +${log.points} 分）")
                if (log.note.isNotBlank()) {
                    Text("备注：${log.note}", style = MaterialTheme.typography.bodySmall)
                }
                if (log.photo.isNotBlank()) {
                    AsyncImage(
                        model = log.photo,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
                Text("额外夸夸奖励：", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 20).forEach { b ->
                        val selected = bonus == b
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { bonus = b }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("+$b", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(bonus) }, enabled = !isBusy) {
                Text("确认入账 +${log.points + bonus}")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReject, enabled = !isBusy) {
                    Text("驳回", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun AddRewardDialog(
    state: HouseUiState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, cost: Int, performerId: String, validDays: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🎁") }
    var costStr by remember { mutableStateOf("30") }
    var validDaysStr by remember { mutableStateOf("30") }
    var performerId by remember { mutableStateOf(state.partnerId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("上架新奖励") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("奖励名称（如 按摩券）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                EmojiPickerField(
                    label = "奖励图标 Emoji",
                    selectedEmoji = icon,
                    onEmojiSelected = { icon = it },
                    defaultCategoryIndex = 1
                )
                OutlinedTextField(
                    value = costStr,
                    onValueChange = { costStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("所需积分") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = validDaysStr,
                    onValueChange = { validDaysStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("有效天数（0 表示长期有效）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("由谁履行", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(state.partnerId to state.partnerNickname, state.selfId to state.selfNickname, "" to "双方均可")
                        .filter { it.second.isNotBlank() }
                        .forEach { (id, label) ->
                            val selected = performerId == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { performerId = id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        name,
                        icon,
                        costStr.toIntOrNull() ?: 0,
                        performerId,
                        validDaysStr.toIntOrNull() ?: 0
                    )
                },
                enabled = !isBusy
            ) { Text("上架") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
