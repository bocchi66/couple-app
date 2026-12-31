package com.er.forever.feature.diary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.ui.theme.LiquidGlassChip
import com.er.forever.core.ui.theme.LocalLiquidGlassBottomPadding
import com.er.forever.core.ui.theme.LocalLiquidGlassEnabled
import com.er.forever.core.ui.theme.erCardContainerColor
import com.er.forever.core.ui.theme.erCardModifier
import com.er.forever.core.util.DateCalculator
import com.er.forever.feature.house.HouseUiState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class TodoSubTab(val label: String) {
    SCHEDULE("日程"),
    PENDING("未完成"),
    COMPLETED("已完成")
}

@Composable
fun DiaryTodoSection(
    state: HouseUiState,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onToggleTodo: (TodoEntity) -> Unit,
    onEditTodo: (TodoEntity) -> Unit,
    onDeleteTodo: (TodoEntity) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(TodoSubTab.SCHEDULE) }
    var searchQuery by remember { mutableStateOf("") }
    var deletingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }

    val allTodos = remember(state.pendingTodos, state.completedTodos) {
        state.pendingTodos + state.completedTodos
    }
    val templateNames = remember(state.choreTemplates) {
        state.choreTemplates.associate { it.id to it.name }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 日历上方菜单：日程、未完成、已完成
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TodoSubTab.entries.forEach { tab ->
                val badge = when (tab) {
                    TodoSubTab.SCHEDULE -> tab.label
                    TodoSubTab.PENDING -> "${tab.label} (${state.pendingTodos.size})"
                    TodoSubTab.COMPLETED -> "${tab.label} (${state.completedTodos.size})"
                }
                LiquidGlassChip(
                    selected = currentTab == tab,
                    label = badge,
                    onClick = { currentTab = tab },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (currentTab) {
            TodoSubTab.SCHEDULE -> {
                ScheduleTabContent(
                    allTodos = allTodos,
                    state = state,
                    templateNames = templateNames,
                    selectedDate = selectedDate,
                    onSelectDate = onSelectDate,
                    onToggleTodo = onToggleTodo,
                    onEditTodo = onEditTodo,
                    onRequestDelete = { deletingTodo = it }
                )
            }

            TodoSubTab.PENDING -> {
                TodoFlatListContent(
                    todos = state.pendingTodos,
                    state = state,
                    templateNames = templateNames,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    emptyText = "暂无未完成待办，点右下角「+」记一条吧",
                    showClearButton = false,
                    onClearCompleted = {},
                    onToggleTodo = onToggleTodo,
                    onEditTodo = onEditTodo,
                    onRequestDelete = { deletingTodo = it }
                )
            }

            TodoSubTab.COMPLETED -> {
                TodoFlatListContent(
                    todos = state.completedTodos,
                    state = state,
                    templateNames = templateNames,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    emptyText = "还没有已完成的待办",
                    showClearButton = state.completedTodos.isNotEmpty(),
                    onClearCompleted = { showClearCompletedConfirm = true },
                    onToggleTodo = onToggleTodo,
                    onEditTodo = onEditTodo,
                    onRequestDelete = { deletingTodo = it }
                )
            }
        }
    }

    deletingTodo?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTodo = null },
            title = { Text("确认删除待办？") },
            text = { Text("确定要删除「${target.title}」吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        deletingTodo = null
                        onDeleteTodo(target)
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTodo = null }) { Text("取消") }
            }
        )
    }

    if (showClearCompletedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCompletedConfirm = false },
            title = { Text("清空已完成待办？") },
            text = { Text("确定要删除全部 ${state.completedTodos.size} 条已完成待办吗？删除后无法恢复。") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCompletedConfirm = false
                        onClearCompleted()
                    }
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompletedConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun ScheduleTabContent(
    allTodos: List<TodoEntity>,
    state: HouseUiState,
    templateNames: Map<String, String>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onToggleTodo: (TodoEntity) -> Unit,
    onEditTodo: (TodoEntity) -> Unit,
    onRequestDelete: (TodoEntity) -> Unit
) {
    val today = LocalDate.now()
    var isExpanded by remember { mutableStateOf(false) }
    var displayMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    val datesWithTodos = remember(allTodos) {
        allTodos.mapNotNull { todo ->
            val d = todo.due.trim().take(10)
            if (d.length == 10) d else null
        }.toSet()
    }

    val dayTodos = remember(allTodos, selectedDate) {
        val targetStr = selectedDate.toString()
        allTodos
            .filter { it.due.trim().take(10) == targetStr }
            .sortedWith(
                compareBy<TodoEntity> { it.done }
                    .thenBy { parseStartTime(it.due) ?: LocalTime.MAX }
                    .thenBy { it.created }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        CollapsibleTodoCalendarCard(
            selectedDate = selectedDate,
            displayMonth = displayMonth,
            isExpanded = isExpanded,
            datesWithTodos = datesWithTodos,
            onSelectDate = { date ->
                onSelectDate(date)
                displayMonth = YearMonth.from(date)
            },
            onPrev = {
                if (isExpanded) {
                    displayMonth = displayMonth.minusMonths(1)
                } else {
                    val prevWeek = selectedDate.minusWeeks(1)
                    onSelectDate(prevWeek)
                    displayMonth = YearMonth.from(prevWeek)
                }
            },
            onNext = {
                if (isExpanded) {
                    displayMonth = displayMonth.plusMonths(1)
                } else {
                    val nextWeek = selectedDate.plusWeeks(1)
                    onSelectDate(nextWeek)
                    displayMonth = YearMonth.from(nextWeek)
                }
            },
            onJumpToday = {
                onSelectDate(today)
                displayMonth = YearMonth.from(today)
            },
            onToggleExpand = { expanded ->
                isExpanded = expanded
                if (expanded) {
                    displayMonth = YearMonth.from(selectedDate)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedDate == today) "今天的安排" else "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日的安排",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${dayTodos.size} 项",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                bottom = 84.dp + LocalLiquidGlassBottomPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (dayTodos.isEmpty()) {
                item {
                    TodoEmptyCard(
                        text = if (selectedDate == today) {
                            "今天暂无日程安排，点右下角「+」添加一条吧"
                        } else {
                            "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日暂无日程安排"
                        }
                    )
                }
            } else {
                items(dayTodos, key = { "sched_${it.id}" }) { todo ->
                    ScheduleTodoCard(
                        todo = todo,
                        state = state,
                        linkedChoreName = templateNames[todo.choreTemplate].orEmpty(),
                        showDate = false,
                        onToggle = { onToggleTodo(todo) },
                        onEdit = { onEditTodo(todo) },
                        onDelete = { onRequestDelete(todo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleTodoCalendarCard(
    selectedDate: LocalDate,
    displayMonth: YearMonth,
    isExpanded: Boolean,
    datesWithTodos: Set<String>,
    onSelectDate: (LocalDate) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJumpToday: () -> Unit,
    onToggleExpand: (Boolean) -> Unit
) {
    val today = LocalDate.now()
    val cardShape = RoundedCornerShape(22.dp)
    val currentExpanded by rememberUpdatedState(isExpanded)
    val currentOnToggle by rememberUpdatedState(onToggleExpand)

    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth(), shape = cardShape),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 顶部月份与切换控制
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${displayMonth.year}年${displayMonth.monthValue}月",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleExpand(!isExpanded) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "上一周/月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "今天",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onJumpToday)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "下一周/月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 周日 ~ 周六表头（与参考图一致）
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
                label = "todoCalendarExpand"
            ) { expanded ->
                if (!expanded) {
                    // 收起状态：单行本周日期（周日开始）
                    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        (0..6).forEach { offset ->
                            val date = weekStart.plusDays(offset.toLong())
                            CalendarDayCell(
                                date = date,
                                isCurrentMonth = true,
                                isToday = date == today,
                                isSelected = date == selectedDate,
                                hasTodo = date.toString() in datesWithTodos,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // 展开状态：完整月份格子（周日开始）
                    val firstDay = displayMonth.atDay(1)
                    val firstOffset = firstDay.dayOfWeek.value % 7 // Sunday -> 0, Monday -> 1 ...
                    val daysInMonth = displayMonth.lengthOfMonth()
                    val totalCells = ((firstOffset + daysInMonth + 6) / 7) * 7
                    val weeks = (0 until totalCells).chunked(7)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        weeks.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { cellIndex ->
                                    val dayNum = cellIndex - firstOffset + 1
                                    if (dayNum !in 1..daysInMonth) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                        )
                                    } else {
                                        val date = displayMonth.atDay(dayNum)
                                        CalendarDayCell(
                                            date = date,
                                            isCurrentMonth = true,
                                            isToday = date == today,
                                            isSelected = date == selectedDate,
                                            hasTodo = date.toString() in datesWithTodos,
                                            onClick = { onSelectDate(date) },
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
                                    currentOnToggle(true)
                                } else if (currentExpanded && !toggled && dragSum < -36f) {
                                    toggled = true
                                    currentOnToggle(false)
                                }
                            }
                        )
                    }
                    .clickable { onToggleExpand(!isExpanded) },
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
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    hasTodo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.primary
                    !isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(
                    if (hasTodo) {
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                    } else {
                        Color.Transparent
                    }
                )
        )
    }
}

@Composable
private fun TodoFlatListContent(
    todos: List<TodoEntity>,
    state: HouseUiState,
    templateNames: Map<String, String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    emptyText: String,
    showClearButton: Boolean,
    onClearCompleted: () -> Unit,
    onToggleTodo: (TodoEntity) -> Unit,
    onEditTodo: (TodoEntity) -> Unit,
    onRequestDelete: (TodoEntity) -> Unit
) {
    val q = searchQuery.trim()
    val filtered = remember(todos, q, templateNames) {
        if (q.isBlank()) todos
        else todos.filter { todo ->
            todo.title.contains(q, ignoreCase = true) ||
                todo.due.contains(q, ignoreCase = true) ||
                (templateNames[todo.choreTemplate]?.contains(q, ignoreCase = true) == true)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = erCardModifier(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("搜索待办标题、日期或关联家务...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "清除",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showClearButton) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "清空已完成",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearCompleted)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                TodoEmptyCard(
                    text = if (q.isNotBlank()) "没有找到匹配的待办事项" else emptyText
                )
            }
        } else {
            items(filtered, key = { "flat_${it.id}" }) { todo ->
                ScheduleTodoCard(
                    todo = todo,
                    state = state,
                    linkedChoreName = templateNames[todo.choreTemplate].orEmpty(),
                    showDate = true,
                    onToggle = { onToggleTodo(todo) },
                    onEdit = { onEditTodo(todo) },
                    onDelete = { onRequestDelete(todo) }
                )
            }
        }
    }
}

@Composable
private fun ScheduleTodoCard(
    todo: TodoEntity,
    state: HouseUiState,
    linkedChoreName: String,
    showDate: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isOverdue = remember(todo.done, todo.due, todo.endTime) {
        isTodoOverdue(todo)
    }
    val assigneeLabel = when (todo.assignee) {
        state.selfId -> state.selfNickname
        state.partnerId -> state.partnerNickname
        else -> ""
    }
    val timeDisplay = remember(todo.due, todo.endTime, showDate) {
        formatTodoTimeLabel(todo.due, todo.endTime, showDate)
    }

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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (todo.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (todo.done) "已完成" else "未完成",
                    tint = if (todo.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (todo.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (todo.done) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOverdue) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "已过期",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                val metaParts = buildList {
                    if (timeDisplay.isNotBlank()) add(timeDisplay)
                    if (assigneeLabel.isNotBlank()) add(assigneeLabel)
                    if (linkedChoreName.isNotBlank()) add("关联：$linkedChoreName")
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TodoEmptyCard(text: String) {
    Card(
        modifier = erCardModifier(Modifier.fillMaxWidth()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = erCardContainerColor())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryTodoEditorDialog(
    initialTodo: TodoEntity?,
    defaultDate: LocalDate,
    state: HouseUiState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, assignee: String, due: String, endTime: String, choreTemplateId: String) -> Unit
) {
    val initialDateStr = initialTodo?.due?.trim()?.take(10)?.takeIf { it.length == 10 }
        ?: if (initialTodo == null) defaultDate.toString() else ""
    val initialStartStr = initialTodo?.due?.let { parseStartTimeString(it) }.orEmpty()
    val initialEndStr = initialTodo?.endTime?.trim().orEmpty()

    var title by remember(initialTodo?.id) { mutableStateOf(initialTodo?.title.orEmpty()) }
    var dateStr by remember(initialTodo?.id, defaultDate) { mutableStateOf(initialDateStr) }
    var startTimeStr by remember(initialTodo?.id) { mutableStateOf(initialStartStr) }
    var endTimeStr by remember(initialTodo?.id) { mutableStateOf(initialEndStr) }
    var assignee by remember(initialTodo?.id) { mutableStateOf(initialTodo?.assignee.orEmpty()) }
    var selectedTemplateId by remember(initialTodo?.id) { mutableStateOf(initialTodo?.choreTemplate.orEmpty()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val hasInvalidRange = remember(startTimeStr, endTimeStr) {
        val s = parseTimeOrNull(startTimeStr)
        val e = parseTimeOrNull(endTimeStr)
        s != null && e != null && e.isBefore(s)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTodo == null) "新建待办" else "编辑待办") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("待办内容") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 日期选择
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDatePicker = true }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (dateStr.isNotBlank()) "日期：$dateStr" else "日期：未安排（可点击选择）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (dateStr.isNotBlank()) {
                        Text(
                            text = "不设日期",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    dateStr = ""
                                    startTimeStr = ""
                                    endTimeStr = ""
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // 开始与结束时间（精确到几点几分）
                if (dateStr.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeSlotChip(
                            label = "开始时间",
                            timeValue = startTimeStr,
                            onClick = { pickingStartTime = true },
                            onClear = {
                                startTimeStr = ""
                                endTimeStr = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeSlotChip(
                            label = "结束时间",
                            timeValue = endTimeStr,
                            onClick = { pickingEndTime = true },
                            onClear = { endTimeStr = "" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (hasInvalidRange) {
                        Text(
                            text = "结束时间不能早于开始时间",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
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
            TextButton(
                onClick = {
                    val finalDue = when {
                        dateStr.isBlank() -> ""
                        startTimeStr.isNotBlank() -> "$dateStr $startTimeStr"
                        else -> dateStr
                    }
                    onSave(title, assignee, finalDue, endTimeStr, selectedTemplateId)
                },
                enabled = !isBusy && !hasInvalidRange
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (showDatePicker) {
        val initialMillis = (DateCalculator.parseLocalDateOrNull(dateStr) ?: defaultDate)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val chosenMillis = pickerState.selectedDateMillis ?: initialMillis
                    dateStr = Instant.ofEpochMilli(chosenMillis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = pickerState) }
    }

    if (pickingStartTime) {
        val initTime = parseTimeOrNull(startTimeStr) ?: LocalTime.now().withSecond(0).withNano(0)
        val timeState = rememberTimePickerState(
            initialHour = initTime.hour,
            initialMinute = initTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingStartTime = false },
            title = { Text("选择开始时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        startTimeStr = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                        pickingStartTime = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartTime = false }) { Text("取消") }
            }
        )
    }

    if (pickingEndTime) {
        val initTime = parseTimeOrNull(endTimeStr)
            ?: parseTimeOrNull(startTimeStr)?.plusHours(1)
            ?: LocalTime.now().plusHours(1).withSecond(0).withNano(0)
        val timeState = rememberTimePickerState(
            initialHour = initTime.hour,
            initialMinute = initTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingEndTime = false },
            title = { Text("选择结束时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        endTimeStr = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                        if (startTimeStr.isBlank()) {
                            startTimeStr = endTimeStr
                        }
                        pickingEndTime = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndTime = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun TimeSlotChip(
    label: String,
    timeValue: String,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = timeValue.ifBlank { "不限" },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (timeValue.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (timeValue.isNotBlank()) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "清除",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onClear)
            )
        }
    }
}

private fun parseStartTimeString(due: String): String {
    val trimmed = due.trim()
    return if (Regex("""^\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}""").containsMatchIn(trimmed)) {
        trimmed.substring(11, 16)
    } else {
        ""
    }
}

private fun parseStartTime(due: String): LocalTime? = parseTimeOrNull(parseStartTimeString(due))

private fun parseTimeOrNull(raw: String): LocalTime? {
    val t = raw.trim()
    if (!Regex("""^\d{2}:\d{2}$""").matches(t)) return null
    return runCatching { LocalTime.parse(t) }.getOrNull()
}

private fun formatTodoTimeLabel(due: String, endTime: String, showDate: Boolean): String {
    val datePart = due.trim().take(10).takeIf { it.length == 10 }.orEmpty()
    val startPart = parseStartTimeString(due)
    val endPart = endTime.trim()
    val range = when {
        startPart.isNotBlank() && endPart.isNotBlank() -> "$startPart–$endPart"
        startPart.isNotBlank() -> startPart
        endPart.isNotBlank() -> "截止 $endPart"
        datePart.isNotBlank() -> "全天"
        else -> ""
    }
    return when {
        showDate && datePart.isNotBlank() && range.isNotBlank() -> "$datePart $range"
        showDate && datePart.isNotBlank() -> datePart
        else -> range
    }
}

private fun isTodoOverdue(todo: TodoEntity): Boolean {
    if (todo.done || todo.due.isBlank()) return false
    val date = DateCalculator.parseLocalDateOrNull(todo.due) ?: return false
    val today = LocalDate.now()
    if (date.isBefore(today)) return true
    if (date.isAfter(today)) return false
    val compareTime = parseTimeOrNull(todo.endTime) ?: parseStartTime(todo.due) ?: return false
    return LocalDateTime.of(date, compareTime).isBefore(LocalDateTime.now())
}
