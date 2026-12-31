<script lang="ts">
export default {
  options: {
    styleIsolation: 'shared',
  },
}
</script>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { msgSecCheck } from '@/api/auth'
import {
  createChoreLog,
  createTodo,
  deleteTodo,
  listChoreTemplates,
  listTodos,
  updateTodo,
} from '@/api/house'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { ChoreTemplateRecord, TodoRecord } from '@/types/api'
import { formatDateOnly, parseDateOnly, toLocalMidnight } from '@/utils/date'
import {
  DEMO_PARTNER_ID,
  DEMO_SELF_ID,
  getDemoChoreTemplates,
  getDemoTodos,
  promptLoginOrPair,
} from '@/utils/guestDemo'

const emit = defineEmits<{
  (e: 'changed'): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()

type TodoSubTab = 'schedule' | 'pending' | 'completed'

const subTab = ref<TodoSubTab>('schedule')
const todos = ref<TodoRecord[]>([])
const choreTemplates = ref<ChoreTemplateRecord[]>([])
const searchQuery = ref('')

const todayStr = computed(() => formatDateOnly(new Date()))
const selectedDate = ref(formatDateOnly(new Date()))
const calExpanded = ref(false)
const displayYear = ref(new Date().getFullYear())
const displayMonth = ref(new Date().getMonth() + 1)

let handleStartY = 0
let handleActive = false
let handleDragged = false

// 新建 / 编辑待办弹窗
const showTodoModal = ref(false)
const editingTodo = ref<TodoRecord | null>(null)
const todoTitle = ref('')
const todoDate = ref('')
const todoStartTime = ref('')
const todoEndTime = ref('')
const todoAssignee = ref('')
const todoChoreId = ref('')
const savingTodo = ref(false)

function promptPreviewAction() {
  promptLoginOrPair({
    isLoggedIn: authStore.isLoggedIn,
    primaryColor: themeStore.activePalette.primaryDark,
    t,
  })
}

async function loadData() {
  if (!authStore.isPaired) {
    todos.value = getDemoTodos()
    choreTemplates.value = getDemoChoreTemplates()
    return
  }
  const [tRes, tplRes] = await Promise.allSettled([listTodos(), listChoreTemplates()])
  if (tRes.status === 'fulfilled') {
    todos.value = tRes.value.items || []
  }
  if (tplRes.status === 'fulfilled') {
    choreTemplates.value = tplRes.value.items || []
  }
}

function getUserName(userId: string): string {
  if (userId === DEMO_SELF_ID) return t('common.me')
  if (userId === DEMO_PARTNER_ID) return t('common.ta')
  if (userId === authStore.user?.id) return authStore.user?.nickname || t('common.me')
  if (userId === authStore.partner?.id) return authStore.partner?.nickname || t('common.ta')
  return ''
}

const templateMap = computed(() => {
  const m = new Map<string, ChoreTemplateRecord>()
  for (const tpl of choreTemplates.value) {
    m.set(tpl.id, tpl)
  }
  return m
})

function parseStartTimeStr(due?: string): string {
  const trimmed = String(due || '').trim()
  const match = /^\d{4}-\d{2}-\d{2}\s+(\d{2}:\d{2})/.exec(trimmed)
  return match ? match[1] : ''
}

function isValidHHmm(val?: string): boolean {
  return /^\d{2}:\d{2}$/.test(String(val || '').trim())
}

function toMinutes(hhmm: string): number {
  const [h, m] = hhmm.split(':').map(Number)
  return (h || 0) * 60 + (m || 0)
}

const pendingTodos = computed(() => todos.value.filter((item) => !item.done))
const completedTodos = computed(() => todos.value.filter((item) => item.done))

const datesWithTodos = computed(() => {
  const set = new Set<string>()
  for (const item of todos.value) {
    const d = String(item.due || '').trim().slice(0, 10)
    if (d.length === 10) set.add(d)
  }
  return set
})

const dayTodos = computed(() => {
  const target = selectedDate.value
  return todos.value
    .filter((item) => String(item.due || '').trim().slice(0, 10) === target)
    .slice()
    .sort((a, b) => {
      if (a.done !== b.done) return a.done ? 1 : -1
      const sa = parseStartTimeStr(a.due) || '99:99'
      const sb = parseStartTimeStr(b.due) || '99:99'
      if (sa !== sb) return sa.localeCompare(sb)
      return (a.created || '').localeCompare(b.created || '')
    })
})

const filteredPending = computed(() => filterTodoList(pendingTodos.value))
const filteredCompleted = computed(() => filterTodoList(completedTodos.value))

function filterTodoList(list: TodoRecord[]): TodoRecord[] {
  const q = searchQuery.value.trim().toLowerCase()
  if (!q) return list
  return list.filter((item) => {
    const tplName = templateMap.value.get(item.chore_template)?.name || ''
    return (
      item.title.toLowerCase().includes(q) ||
      (item.due || '').toLowerCase().includes(q) ||
      tplName.toLowerCase().includes(q)
    )
  })
}

interface CalCell {
  key: string
  day: number | null
  dateStr: string
  isToday: boolean
  outsideMonth: boolean
  hasTodo: boolean
}

const monthCells = computed<CalCell[]>(() => {
  const y = displayYear.value
  const m = displayMonth.value
  const firstDay = new Date(y, m - 1, 1)
  const offset = firstDay.getDay()
  const daysInMonth = new Date(y, m, 0).getDate()
  const total = Math.ceil((offset + daysInMonth) / 7) * 7
  const cells: CalCell[] = []
  for (let i = 0; i < total; i++) {
    const d = new Date(y, m - 1, 1 - offset + i)
    const dateStr = formatDateOnly(d)
    const outsideMonth = d.getMonth() + 1 !== m || d.getFullYear() !== y
    cells.push({
      key: `m_${dateStr}`,
      day: d.getDate(),
      dateStr,
      isToday: dateStr === todayStr.value,
      outsideMonth,
      hasTodo: datesWithTodos.value.has(dateStr),
    })
  }
  return cells
})

const todoRowCount = computed(() => Math.max(1, Math.ceil(monthCells.value.length / 7)))

const activeRowIndex = computed(() => {
  const idx = monthCells.value.findIndex((c) => c.dateStr === selectedDate.value)
  return idx >= 0 ? Math.floor(idx / 7) : 0
})

const calBodyClipStyle = computed(() => {
  const rowH = 76
  const gap = 8
  const rows = calExpanded.value ? todoRowCount.value : 1
  const h = rows * rowH + Math.max(0, rows - 1) * gap
  return `height:${h}rpx;`
})

const calGridAnimStyle = computed(() => {
  if (calExpanded.value) {
    return 'transform:translateY(0);'
  }
  const offset = activeRowIndex.value * 84
  return `transform:translateY(-${offset}rpx);`
})

function selectCalDate(dateStr: string) {
  if (!dateStr) return
  selectedDate.value = dateStr
  const parsed = parseDateOnly(dateStr)
  if (parsed) {
    displayYear.value = parsed.year
    displayMonth.value = parsed.month
  }
}

function stepCalendar(delta: -1 | 1) {
  if (calExpanded.value) {
    let y = displayYear.value
    let m = displayMonth.value + delta
    if (m < 1) {
      y -= 1
      m = 12
    } else if (m > 12) {
      y += 1
      m = 1
    }
    displayYear.value = y
    displayMonth.value = m
    return
  }
  const parsed = parseDateOnly(selectedDate.value)
  const base = parsed ? toLocalMidnight(parsed) : new Date()
  const next = new Date(base.getFullYear(), base.getMonth(), base.getDate() + delta * 7)
  selectCalDate(formatDateOnly(next))
}

function jumpToday() {
  selectCalDate(todayStr.value)
}

function onHandleTouchStart(e: unknown) {
  const touches = (e as { touches?: Array<{ clientY?: number }> })?.touches
  handleStartY = touches?.[0]?.clientY ?? 0
  handleActive = true
  handleDragged = false
}

function onHandleTouchMove(e: unknown) {
  if (!handleActive || handleDragged) return
  const touches = (e as { touches?: Array<{ clientY?: number }> })?.touches
  const y = touches?.[0]?.clientY ?? 0
  const deltaY = y - handleStartY
  if (!calExpanded.value && deltaY > 24) {
    handleDragged = true
    calExpanded.value = true
  } else if (calExpanded.value && deltaY < -24) {
    handleDragged = true
    calExpanded.value = false
  }
}

function onHandleTouchEnd() {
  handleActive = false
}

function onHandleTap() {
  if (handleDragged) {
    handleDragged = false
    return
  }
  calExpanded.value = !calExpanded.value
}

function isTodoOverdue(item: TodoRecord): boolean {
  if (item.done || !item.due) return false
  const datePart = item.due.trim().slice(0, 10)
  if (datePart.length !== 10) return false
  if (datePart < todayStr.value) return true
  if (datePart > todayStr.value) return false
  const endStr = String(item.end_time || '').trim()
  const startStr = parseStartTimeStr(item.due)
  const compare = isValidHHmm(endStr) ? endStr : startStr
  if (!isValidHHmm(compare)) return false
  const now = new Date()
  const nowHHmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
  return compare < nowHHmm
}

function formatTodoMeta(item: TodoRecord, showDate: boolean): string {
  const datePart = String(item.due || '').trim().slice(0, 10)
  const startPart = parseStartTimeStr(item.due)
  const endPart = String(item.end_time || '').trim()

  let range = ''
  if (startPart && endPart) range = `${startPart}–${endPart}`
  else if (startPart) range = startPart
  else if (endPart) range = t('todo.untilTime', { time: endPart })
  else if (datePart.length === 10) range = t('todo.allDay')

  let timeDisplay = range
  if (showDate && datePart.length === 10) {
    timeDisplay = range ? `${datePart} ${range}` : datePart
  }

  const parts: string[] = []
  if (timeDisplay) parts.push(timeDisplay)
  const assigneeName = getUserName(item.assignee)
  if (assigneeName) parts.push(assigneeName)
  const tplName = templateMap.value.get(item.chore_template)?.name
  if (tplName) parts.push(t('todo.linkedChore', { name: tplName }))
  return parts.join(' · ')
}

const selectedDayHeading = computed(() => {
  if (selectedDate.value === todayStr.value) return t('todo.todayPlan')
  const parsed = parseDateOnly(selectedDate.value)
  if (!parsed) return selectedDate.value
  return t('todo.datePlan', { month: parsed.month, day: parsed.day })
})

const hasInvalidTimeRange = computed(() => {
  if (!isValidHHmm(todoStartTime.value) || !isValidHHmm(todoEndTime.value)) return false
  return toMinutes(todoEndTime.value) < toMinutes(todoStartTime.value)
})

function openCreateTodo() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  editingTodo.value = null
  todoTitle.value = ''
  todoDate.value = selectedDate.value
  todoStartTime.value = ''
  todoEndTime.value = ''
  todoAssignee.value = ''
  todoChoreId.value = ''
  showTodoModal.value = true
}

function openEditTodo(item: TodoRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  editingTodo.value = item
  todoTitle.value = item.title
  const d = String(item.due || '').trim().slice(0, 10)
  todoDate.value = d.length === 10 ? d : ''
  todoStartTime.value = parseStartTimeStr(item.due)
  todoEndTime.value = String(item.end_time || '').trim()
  todoAssignee.value = item.assignee || ''
  todoChoreId.value = item.chore_template || ''
  showTodoModal.value = true
}

function onPickTodoDate(e: unknown) {
  const val = String((e as { detail?: { value?: string } })?.detail?.value || '').trim()
  if (val) todoDate.value = val
}

function onPickStartTime(e: unknown) {
  const val = String((e as { detail?: { value?: string } })?.detail?.value || '').trim()
  if (val) todoStartTime.value = val
}

function onPickEndTime(e: unknown) {
  const val = String((e as { detail?: { value?: string } })?.detail?.value || '').trim()
  if (val) {
    todoEndTime.value = val
    if (!todoStartTime.value) {
      todoStartTime.value = val
    }
  }
}

function clearTodoDate() {
  todoDate.value = ''
  todoStartTime.value = ''
  todoEndTime.value = ''
}

async function handleSaveTodo() {
  const title = todoTitle.value.trim()
  if (!title) {
    uni.showToast({ title: t('house.todoEnterTitle'), icon: 'none' })
    return
  }
  if (hasInvalidTimeRange.value) {
    uni.showToast({ title: t('todo.invalidRange'), icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  if (!coupleId || savingTodo.value) return

  const finalDue = !todoDate.value
    ? ''
    : todoStartTime.value
      ? `${todoDate.value} ${todoStartTime.value}`
      : todoDate.value
  const finalEndTime = todoDate.value ? todoEndTime.value : ''

  savingTodo.value = true
  try {
    const check = await msgSecCheck(title, 2)
    if (!check.passed) {
      uni.showToast({ title: t('common.secBlocked'), icon: 'none' })
      return
    }
    if (editingTodo.value) {
      const updated = await updateTodo(editingTodo.value.id, {
        title,
        assignee: todoAssignee.value,
        due: finalDue,
        end_time: finalEndTime,
        chore_template: todoChoreId.value,
      })
      todos.value = todos.value.map((item) => (item.id === updated.id ? updated : item))
    } else {
      const created = await createTodo({
        couple: coupleId,
        title,
        assignee: todoAssignee.value,
        due: finalDue,
        end_time: finalEndTime,
        chore_template: todoChoreId.value,
      })
      todos.value = [created, ...todos.value]
    }
    const wasEditing = Boolean(editingTodo.value)
    showTodoModal.value = false
    emit('changed')
    uni.showToast({ title: wasEditing ? t('todo.updated') : t('todo.added'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingTodo.value = false
  }
}

async function toggleTodoDone(item: TodoRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  const nextDone = !item.done
  const myId = authStore.user?.id || ''
  const coupleId = authStore.couple?.id || ''
  try {
    const updated = await updateTodo(item.id, {
      done: nextDone,
      done_by: nextDone ? myId : '',
    })
    todos.value = todos.value.map((x) => (x.id === item.id ? updated : x))

    if (nextDone && item.chore_template && coupleId && myId) {
      const tpl = templateMap.value.get(item.chore_template)
      if (tpl) {
        await createChoreLog({
          couple: coupleId,
          user: myId,
          template: tpl.id,
          template_name: tpl.name,
          points: tpl.points,
          note: t('house.todoAutoNote', { title: item.title }),
        })
        uni.showToast({ title: t('house.todoAutoCheckin', { name: tpl.name }), icon: 'none' })
      }
    }
    emit('changed')
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  }
}

function handleDeleteTodo(item: TodoRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.showModal({
    title: t('todo.deleteTitle'),
    content: t('todo.deleteConfirm', { title: item.title }),
    confirmColor: '#C94A54',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteTodo(item.id)
        todos.value = todos.value.filter((x) => x.id !== item.id)
        emit('changed')
        uni.showToast({ title: t('common.deleted'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function handleClearCompleted() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  if (completedTodos.value.length === 0) return
  uni.showModal({
    title: t('todo.clearTitle'),
    content: t('todo.clearConfirm', { n: completedTodos.value.length }),
    confirmColor: '#C94A54',
    success: async (res) => {
      if (!res.confirm) return
      try {
        const targets = completedTodos.value.slice()
        await Promise.all(targets.map((item) => deleteTodo(item.id)))
        const removedIds = new Set(targets.map((item) => item.id))
        todos.value = todos.value.filter((item) => !removedIds.has(item.id))
        emit('changed')
        uni.showToast({ title: t('common.deleted'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

onMounted(() => {
  loadData()
})

defineExpose({
  loadData,
  openCreateTodo,
})
</script>

<template>
  <view class="todo-section">
    <!-- 顶部子标签：日程 / 未完成 / 已完成 -->
    <view class="subtab-row">
      <view
        class="filter-pill subtab-chip"
        :class="{ active: subTab === 'schedule' }"
        @click="subTab = 'schedule'"
      >
        <text class="subtab-text">{{ t('todo.tabSchedule') }}</text>
      </view>
      <view
        class="filter-pill subtab-chip"
        :class="{ active: subTab === 'pending' }"
        @click="subTab = 'pending'"
      >
        <text class="subtab-text">{{ t('todo.tabPending', { n: pendingTodos.length }) }}</text>
      </view>
      <view
        class="filter-pill subtab-chip"
        :class="{ active: subTab === 'completed' }"
        @click="subTab = 'completed'"
      >
        <text class="subtab-text">{{ t('todo.tabCompleted', { n: completedTodos.length }) }}</text>
      </view>
    </view>

    <!-- 1. 日程视图 -->
    <template v-if="subTab === 'schedule'">
      <view class="er-card cal-card">
        <view class="cal-head">
          <text class="cal-ym">
            {{ displayYear }}-{{ String(displayMonth).padStart(2, '0') }}
          </text>
          <view class="cal-ctrls">
            <text class="cal-arrow" @click="stepCalendar(-1)">‹</text>
            <text class="cal-today" @click="jumpToday">{{ t('home.todayBtn') }}</text>
            <text class="cal-arrow" @click="stepCalendar(1)">›</text>
          </view>
        </view>

        <view class="cal-weeks">
          <text
            v-for="wk in ['home.weekSun', 'home.weekMon', 'home.weekTue', 'home.weekWed', 'home.weekThu', 'home.weekFri', 'home.weekSat']"
            :key="wk"
            class="cal-wk-label"
          >
            {{ t(wk) }}
          </text>
        </view>

        <view class="cal-body-clip" :style="calBodyClipStyle">
          <view class="cal-grid" :style="calGridAnimStyle">
            <view
              v-for="cell in monthCells"
              :key="cell.key"
              class="cal-day-cell"
              :class="{ outside: cell.outsideMonth }"
              @click="selectCalDate(cell.dateStr)"
            >
              <view
                class="cal-day-circle"
                :class="{
                  selected: cell.dateStr === selectedDate,
                  today: cell.isToday && cell.dateStr !== selectedDate,
                }"
              >
                <text class="cal-day-num">{{ cell.day }}</text>
              </view>
              <view class="cal-dot" :class="{ active: cell.hasTodo }" />
            </view>
          </view>
        </view>

        <view class="cal-handle">
          <view
            class="cal-handle-pill"
            @touchstart.stop="onHandleTouchStart"
            @touchmove.stop.prevent="onHandleTouchMove"
            @touchend.stop="onHandleTouchEnd"
            @touchcancel.stop="onHandleTouchEnd"
            @click.stop="onHandleTap"
          >
            <view class="cal-handle-bar" />
          </view>
        </view>
      </view>

      <view class="day-heading-row">
        <text class="day-heading">{{ selectedDayHeading }}</text>
        <text class="day-count">{{ t('todo.itemCount', { n: dayTodos.length }) }}</text>
      </view>

      <view v-if="dayTodos.length === 0" class="er-card empty-card">
        <text class="empty-text">
          {{ selectedDate === todayStr ? t('todo.emptyToday') : t('todo.emptyDay') }}
        </text>
      </view>

      <view v-else class="todo-stack">
        <view v-for="item in dayTodos" :key="item.id" class="er-card todo-card">
          <view class="check-circle" :class="{ checked: item.done }" @click="toggleTodoDone(item)">
            <text v-if="item.done" class="check-mark">✓</text>
          </view>
          <view class="todo-main" @click="openEditTodo(item)">
            <view class="todo-title-line">
              <text class="todo-title" :class="{ done: item.done }">{{ item.title }}</text>
              <text v-if="isTodoOverdue(item)" class="overdue-badge">{{ t('todo.overdueBadge') }}</text>
            </view>
            <text v-if="formatTodoMeta(item, false)" class="todo-meta">
              {{ formatTodoMeta(item, false) }}
            </text>
          </view>
          <text class="del-btn" @click.stop="handleDeleteTodo(item)">🗑️</text>
        </view>
      </view>
    </template>

    <!-- 2. 未完成 / 已完成平铺列表 -->
    <template v-else>
      <view class="er-card search-card">
        <text class="search-icon">🔍</text>
        <input
          v-model="searchQuery"
          class="search-input"
          type="text"
          :placeholder="t('todo.searchPlaceholder')"
        />
        <text v-if="searchQuery" class="clear-search" @click="searchQuery = ''">✕</text>
      </view>

      <view v-if="subTab === 'completed' && completedTodos.length > 0" class="clear-row">
        <text class="clear-completed-btn" @click="handleClearCompleted">
          {{ t('todo.clearCompleted') }}
        </text>
      </view>

      <view
        v-if="(subTab === 'pending' ? filteredPending : filteredCompleted).length === 0"
        class="er-card empty-card"
      >
        <text class="empty-text">
          {{
            searchQuery.trim()
              ? t('todo.searchEmpty')
              : subTab === 'pending'
                ? t('house.todoEmpty')
                : t('todo.completedEmpty')
          }}
        </text>
      </view>

      <view v-else class="todo-stack">
        <view
          v-for="item in (subTab === 'pending' ? filteredPending : filteredCompleted)"
          :key="item.id"
          class="er-card todo-card"
        >
          <view class="check-circle" :class="{ checked: item.done }" @click="toggleTodoDone(item)">
            <text v-if="item.done" class="check-mark">✓</text>
          </view>
          <view class="todo-main" @click="openEditTodo(item)">
            <view class="todo-title-line">
              <text class="todo-title" :class="{ done: item.done }">{{ item.title }}</text>
              <text v-if="isTodoOverdue(item)" class="overdue-badge">{{ t('todo.overdueBadge') }}</text>
            </view>
            <text v-if="formatTodoMeta(item, true)" class="todo-meta">
              {{ formatTodoMeta(item, true) }}
            </text>
          </view>
          <text class="del-btn" @click.stop="handleDeleteTodo(item)">🗑️</text>
        </view>
      </view>
    </template>
  </view>

  <!-- 新建 / 编辑待办弹窗（置于 .todo-section 外避免 z-index 受限，高于底栏与悬浮按钮） -->
  <wd-popup
    v-model="showTodoModal"
    position="bottom"
    :z-index="200"
    custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 28rpx 32rpx calc(36rpx + env(safe-area-inset-bottom)); background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="modal-wrap" :style="themeStore.themeStyleVars">
      <text class="modal-title">
        {{ editingTodo ? t('house.todoEditTitle') : t('house.todoNewTitle') }}
      </text>

      <scroll-view scroll-y class="modal-scroll">
        <view class="modal-body">
          <input
            v-model="todoTitle"
            class="er-input"
            type="text"
            maxlength="80"
            :placeholder="t('house.todoInputPlaceholder')"
          />

          <!-- 日期行 -->
          <view class="date-row">
            <picker mode="date" :value="todoDate || todayStr" @change="onPickTodoDate">
              <view class="date-pick-btn">
                <text class="date-pick-text">
                  📅 {{ todoDate ? t('todo.dateLabel', { date: todoDate }) : t('todo.dateUnset') }}
                </text>
              </view>
            </picker>
            <text v-if="todoDate" class="clear-link" @click="clearTodoDate">
              {{ t('todo.noDate') }}
            </text>
          </view>

          <!-- 起止时间（HH:mm） -->
          <view v-if="todoDate" class="time-row">
            <picker mode="time" :value="todoStartTime || '09:00'" @change="onPickStartTime" class="time-picker">
              <view class="time-slot">
                <view class="time-slot-info">
                  <text class="time-slot-label">{{ t('todo.startTime') }}</text>
                  <text class="time-slot-val">{{ todoStartTime || t('todo.unlimited') }}</text>
                </view>
                <text
                  v-if="todoStartTime"
                  class="time-clear"
                  @click.stop="todoStartTime = ''; todoEndTime = ''"
                >✕</text>
              </view>
            </picker>

            <picker mode="time" :value="todoEndTime || todoStartTime || '10:00'" @change="onPickEndTime" class="time-picker">
              <view class="time-slot">
                <view class="time-slot-info">
                  <text class="time-slot-label">{{ t('todo.endTime') }}</text>
                  <text class="time-slot-val">{{ todoEndTime || t('todo.unlimited') }}</text>
                </view>
                <text
                  v-if="todoEndTime"
                  class="time-clear"
                  @click.stop="todoEndTime = ''"
                >✕</text>
              </view>
            </picker>
          </view>

          <text v-if="hasInvalidTimeRange" class="error-hint">{{ t('todo.invalidRange') }}</text>

          <text class="field-label">{{ t('house.todoAssigneeLabel') }}</text>
          <view class="chip-wrap">
            <view
              v-for="opt in [
                { id: '', label: t('house.performerBoth') },
                { id: authStore.user?.id || '', label: authStore.user?.nickname || t('common.me') },
                { id: authStore.partner?.id || '', label: authStore.partner?.nickname || t('common.ta') },
              ]"
              :key="opt.id"
              class="opt-chip"
              :class="{ active: todoAssignee === opt.id }"
              @click="todoAssignee = opt.id"
            >
              <text class="opt-chip-text">{{ opt.label }}</text>
            </view>
          </view>

          <template v-if="choreTemplates.length > 0">
            <text class="field-label">{{ t('house.todoLinkChoreLabel') }}</text>
            <view class="chip-wrap">
              <view
                v-for="tpl in choreTemplates"
                :key="tpl.id"
                class="opt-chip"
                :class="{ active: todoChoreId === tpl.id }"
                @click="todoChoreId = todoChoreId === tpl.id ? '' : tpl.id"
              >
                <text class="opt-chip-text">{{ tpl.icon }} {{ tpl.name }}+{{ tpl.points }}</text>
              </view>
            </view>
          </template>
        </view>
      </scroll-view>

      <wd-button
        type="primary"
        block
        :loading="savingTodo"
        :disabled="savingTodo || hasInvalidTimeRange"
        @click="handleSaveTodo"
      >
        {{ t('common.save') }}
      </wd-button>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.todo-section {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.subtab-row {
  display: flex;
  gap: 12rpx;
}

.subtab-chip {
  flex: 1;
  text-align: center;
  padding: 14rpx 12rpx;
  border-radius: 999rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);

  &.active {
    background-color: var(--er-primary-dark);
    border-color: var(--er-primary-dark);

    .subtab-text {
      color: #ffffff;
    }
  }
}

.subtab-text {
  font-size: 24rpx;
  font-weight: 600;
  color: var(--er-text-muted);
}

.cal-card {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  padding: 26rpx 24rpx 16rpx;
}

.cal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cal-ym {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-text);
}

.cal-ctrls {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.cal-arrow {
  font-size: 34rpx;
  color: var(--er-text-muted);
  padding: 0 8rpx;
}

.cal-today {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.cal-weeks,
.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
}

.cal-wk-label {
  text-align: center;
  font-size: 22rpx;
  color: var(--er-text-muted);
  padding: 4rpx 0;
}

.cal-body-clip {
  overflow: hidden;
  transition: height 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}

.cal-grid {
  row-gap: 8rpx;
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}

.cal-day-cell {
  height: 76rpx;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4rpx;

  &.outside {
    opacity: 0.4;
  }
}

.cal-day-circle {
  width: 52rpx;
  height: 52rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  &.selected {
    background-color: var(--er-primary-dark);

    .cal-day-num {
      color: #ffffff;
      font-weight: 700;
    }
  }

  &.today {
    background-color: var(--er-pill-bg);

    .cal-day-num {
      color: var(--er-primary-dark);
      font-weight: 700;
    }
  }
}

.cal-day-num {
  font-size: 25rpx;
  color: var(--er-text);
}

.cal-dot {
  width: 8rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: transparent;

  &.active {
    background-color: var(--er-primary-dark);
  }
}

.cal-handle {
  display: flex;
  align-items: center;
  justify-content: center;
}

.cal-handle-pill {
  width: 160rpx;
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cal-handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
}

.day-heading-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.day-heading {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-text);
}

.day-count {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.search-card {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 18rpx 24rpx;
}

.search-icon {
  font-size: 26rpx;
}

.search-input {
  flex: 1;
  font-size: 26rpx;
  color: var(--er-text);
}

.clear-search {
  font-size: 24rpx;
  color: var(--er-text-muted);
  padding: 4rpx 8rpx;
}

.clear-row {
  display: flex;
  justify-content: flex-end;
}

.clear-completed-btn {
  font-size: 24rpx;
  color: #c94a54;
  padding: 4rpx 10rpx;
}

.empty-card {
  padding: 48rpx 28rpx;
  text-align: center;
}

.empty-text {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.todo-stack {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.todo-card {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 24rpx 26rpx;
}

.check-circle {
  width: 42rpx;
  height: 42rpx;
  border-radius: 999rpx;
  border: 3rpx solid var(--er-primary-dark);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.checked {
    background-color: var(--er-primary-dark);
  }
}

.check-mark {
  font-size: 24rpx;
  color: #ffffff;
  font-weight: 700;
}

.todo-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.todo-title-line {
  display: flex;
  align-items: center;
  gap: 10rpx;
  flex-wrap: wrap;
}

.todo-title {
  font-size: 29rpx;
  font-weight: 600;
  color: var(--er-text);
  word-break: break-word;

  &.done {
    color: var(--er-text-muted);
    text-decoration: line-through;
  }
}

.overdue-badge {
  font-size: 20rpx;
  color: #c94a54;
  background-color: rgba(201, 74, 84, 0.14);
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
}

.todo-meta {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.del-btn {
  font-size: 28rpx;
  padding: 8rpx;
  opacity: 0.7;
}

.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.modal-scroll {
  max-height: 56vh;
}

.modal-body {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  padding-bottom: 8rpx;
}

.modal-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--er-text);
}

.er-input {
  width: 100%;
  height: 80rpx;
  padding: 0 22rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
  font-size: 27rpx;
  color: var(--er-text);
  box-sizing: border-box;
}

.date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.date-pick-btn {
  padding: 10rpx 18rpx;
  border-radius: 16rpx;
  background-color: var(--er-bg);
}

.date-pick-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.clear-link {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.time-row {
  display: flex;
  gap: 14rpx;
}

.time-picker {
  flex: 1;
}

.time-slot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 20rpx;
  border-radius: 18rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
}

.time-slot-info {
  display: flex;
  flex-direction: column;
  gap: 2rpx;
}

.time-slot-label {
  font-size: 21rpx;
  color: var(--er-text-muted);
}

.time-slot-val {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--er-text);
}

.time-clear {
  font-size: 24rpx;
  color: var(--er-text-muted);
  padding: 4rpx 8rpx;
}

.error-hint {
  font-size: 22rpx;
  color: #c94a54;
}

.field-label {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.chip-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.opt-chip {
  padding: 10rpx 20rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);

  &.active {
    background-color: var(--er-primary-dark);
    border-color: var(--er-primary-dark);

    .opt-chip-text {
      color: #ffffff;
    }
  }
}

.opt-chip-text {
  font-size: 24rpx;
  color: var(--er-text);
}
</style>
