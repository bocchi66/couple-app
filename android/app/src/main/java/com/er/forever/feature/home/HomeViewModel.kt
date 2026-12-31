package com.er.forever.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.MoodEntity
import com.er.forever.core.model.HomeModuleConfig
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.core.network.dto.ActivityItemDto
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.util.AvatarUtils
import com.er.forever.core.util.CountdownItem
import com.er.forever.core.util.DateCalculator
import com.er.forever.data.repository.AnnouncementItem
import com.er.forever.data.repository.AuthRepository
import com.er.forever.data.repository.BucketRepository
import com.er.forever.data.repository.DiaryRepository
import com.er.forever.data.repository.HomeRepository
import com.er.forever.data.repository.HouseRepository
import com.er.forever.data.repository.PinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class CounterDisplayMode {
    DAYS,
    YMD,
    LIVE
}

data class MoodDayRecord(
    val date: String,
    val myMood: MoodEntity? = null,
    val partnerMood: MoodEntity? = null
)

data class HomeUiState(
    val homeTitle: String = "我们俩",
    val selfNickname: String = "",
    val partnerNickname: String = "",
    val selfAvatarUrl: String? = null,
    val partnerAvatarUrl: String? = null,
    val startDate: String = "",
    val counterMode: CounterDisplayMode = CounterDisplayMode.DAYS,
    val homeCardStyle: HomeCardStyle = HomeCardStyle(),
    val diaryCount: Int = 0,
    val pinCount: Int = 0,
    val completedTodoCount: Int = 0,
    val bucketTotalCount: Int = 0,
    val bucketDoneCount: Int = 0,
    val bucketNextTitle: String = "",
    val homeLayout: List<HomeModuleConfig> = PersonalizationDefaults.DEFAULT_HOME_LAYOUT,
    val moodOptions: List<MoodOption> = MoodCatalog.options,
    val myMood: MoodEntity? = null,
    val partnerMood: MoodEntity? = null,
    val selectedMoodMonth: YearMonth = YearMonth.now(),
    val moodsByDate: Map<String, MoodDayRecord> = emptyMap(),
    val countdowns: List<CountdownItem> = emptyList(),
    val pendingFulfillCoupons: List<CouponEntity> = emptyList(),
    val recentActivities: List<ActivityItemDto> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val readAnnouncementIds: Set<String> = emptySet(),
    val unreadAnnouncementCount: Int = 0,
    val pendingPopupAnnouncement: AnnouncementItem? = null,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class HomeControlState(
    val counterMode: CounterDisplayMode = CounterDisplayMode.DAYS,
    val selectedMoodMonth: YearMonth = YearMonth.now(),
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
    private val houseRepository: HouseRepository,
    private val diaryRepository: DiaryRepository,
    private val pinRepository: PinRepository,
    private val bucketRepository: BucketRepository,
    authRepository: AuthRepository
) : ViewModel() {

    private val controlState = MutableStateFlow(HomeControlState())
    private val announcementsFlow = MutableStateFlow<List<AnnouncementItem>>(emptyList())
    private val dismissedPopupIdsFlow = MutableStateFlow<Set<String>>(emptySet())

    private data class HomeUsersSummary(
        val selfId: String,
        val selfName: String,
        val partnerName: String,
        val selfAvatarUrl: String?,
        val partnerAvatarUrl: String?,
        val homeCardStyle: HomeCardStyle,
        val homeLayout: List<HomeModuleConfig>,
        val readAnnouncementIds: Set<String>
    )

    private val userSummaryFlow = combine(
        authRepository.sessionFlow,
        homeRepository.selfUserFlow,
        homeRepository.partnerUserFlow
    ) { session, selfUser, partnerUser ->
        HomeUsersSummary(
            selfId = session.userId,
            selfName = selfUser?.nickname?.ifBlank { session.nickname } ?: session.nickname,
            partnerName = partnerUser?.nickname.orEmpty(),
            selfAvatarUrl = AvatarUtils.buildAvatarUrl(
                baseUrl = session.baseUrl,
                userId = selfUser?.id ?: session.userId,
                avatar = selfUser?.avatar.orEmpty(),
                avatarKey = selfUser?.avatarKey.orEmpty()
            ),
            partnerAvatarUrl = AvatarUtils.buildAvatarUrl(
                baseUrl = session.baseUrl,
                userId = partnerUser?.id.orEmpty(),
                avatar = partnerUser?.avatar.orEmpty(),
                avatarKey = partnerUser?.avatarKey.orEmpty()
            ),
            homeCardStyle = session.homeCardStyle,
            homeLayout = PersonalizationDefaults.decodeHomeLayout(session.homeLayoutJson),
            readAnnouncementIds = session.readAnnouncementIds
        )
    }

    private val dataFlow = combine(
        userSummaryFlow,
        homeRepository.coupleFlow,
        homeRepository.anniversariesFlow,
        homeRepository.allMoodsFlow,
        homeRepository.couponsFlow
    ) { users, couple, anniversaries, allMoods, coupons ->
        val selfId = users.selfId
        val startDateStr = couple?.startDate.orEmpty()
        val startDate = DateCalculator.parseLocalDateOrNull(startDateStr)
        val today = LocalDate.now()

        val customCountdowns = anniversaries.mapNotNull {
            DateCalculator.resolveAnniversary(
                id = it.id,
                title = it.title,
                rawDate = it.date,
                isLunar = it.isLunar,
                yearly = it.yearly,
                countMode = it.countMode,
                isMilestone = it.isMilestone,
                pinned = it.pinned,
                sortOrder = it.sortOrder,
                today = today
            )
        }.sortedWith(
            compareByDescending<CountdownItem> { it.pinned }
                .thenBy { if (it.sortOrder > 0) 0 else 1 }
                .thenBy { it.sortOrder }
                .thenBy { it.daysRemaining < 0 }
                .thenBy { kotlin.math.abs(it.daysRemaining) }
        )
        val milestones = emptyList<CountdownItem>()

        val sortedCountdowns = customCountdowns + milestones

        val moodsByDate = allMoods
            .groupBy { it.date }
            .mapValues { (date, list) ->
                MoodDayRecord(
                    date = date,
                    myMood = list.firstOrNull { it.user == selfId },
                    partnerMood = list.firstOrNull { it.user != selfId }
                )
            }
        val todayStr = today.toString()
        val myMood = moodsByDate[todayStr]?.myMood
        val partnerMood = moodsByDate[todayStr]?.partnerMood
        val pendingCoupons = coupons.filter { it.status == "requested" && it.owner != selfId }
        val customMoods = PersonalizationDefaults.decodeCustomMoods(couple?.customMoodsJson.orEmpty())
        val moodOptions = PersonalizationDefaults.toMoodOptions(customMoods)

        HomeUiState(
            homeTitle = couple?.homeTitle?.ifBlank { "我们俩" } ?: "我们俩",
            selfNickname = users.selfName,
            partnerNickname = users.partnerName,
            selfAvatarUrl = users.selfAvatarUrl,
            partnerAvatarUrl = users.partnerAvatarUrl,
            startDate = startDateStr,
            homeCardStyle = users.homeCardStyle,
            homeLayout = users.homeLayout,
            moodOptions = moodOptions,
            myMood = myMood,
            partnerMood = partnerMood,
            moodsByDate = moodsByDate,
            countdowns = sortedCountdowns,
            pendingFulfillCoupons = pendingCoupons,
            readAnnouncementIds = users.readAnnouncementIds
        )
    }

    private data class HomeStatsSummary(
        val diaryCount: Int,
        val pinCount: Int,
        val completedTodoCount: Int,
        val bucketTotalCount: Int,
        val bucketDoneCount: Int,
        val bucketNextTitle: String
    )

    private val statsFlow = combine(
        diaryRepository.diariesFlow,
        pinRepository.pinsFlow,
        houseRepository.todosFlow,
        bucketRepository.itemsFlow
    ) { diaries, pins, todos, buckets ->
        val nextTitle = buckets.firstOrNull { !it.done }?.let { item ->
            "${item.icon.ifBlank { "🎯" }} ${item.title}"
        }.orEmpty()
        HomeStatsSummary(
            diaryCount = diaries.size,
            pinCount = pins.size,
            completedTodoCount = todos.count { it.done },
            bucketTotalCount = buckets.size,
            bucketDoneCount = buckets.count { it.done },
            bucketNextTitle = nextTitle
        )
    }

    private val fullDataFlow = combine(
        dataFlow,
        statsFlow
    ) { data, stats ->
        data.copy(
            diaryCount = stats.diaryCount,
            pinCount = stats.pinCount,
            completedTodoCount = stats.completedTodoCount,
            bucketTotalCount = stats.bucketTotalCount,
            bucketDoneCount = stats.bucketDoneCount,
            bucketNextTitle = stats.bucketNextTitle
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        fullDataFlow,
        homeRepository.recentActivitiesFlow,
        announcementsFlow,
        dismissedPopupIdsFlow,
        controlState
    ) { data, recentActivities, announcements, dismissedIds, ctrl ->
        val unread = announcements.filter { it.id !in data.readAnnouncementIds }
        val popup = unread.firstOrNull { it.id !in dismissedIds }
        data.copy(
            counterMode = ctrl.counterMode,
            selectedMoodMonth = ctrl.selectedMoodMonth,
            recentActivities = recentActivities,
            announcements = announcements,
            unreadAnnouncementCount = unread.size,
            pendingPopupAnnouncement = popup,
            isRefreshing = ctrl.isRefreshing,
            isSaving = ctrl.isSaving,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            homeRepository.realtimeEvents
                .debounce(400)
                .collect {
                    homeRepository.refreshHomeData()
                }
        }
    }

    fun startRealtime() {
        homeRepository.startRealtime()
    }

    fun stopRealtime() {
        homeRepository.stopRealtime()
    }

    fun cycleCounterMode() {
        controlState.update { state ->
            val next = when (state.counterMode) {
                CounterDisplayMode.DAYS -> CounterDisplayMode.YMD
                CounterDisplayMode.YMD -> CounterDisplayMode.LIVE
                CounterDisplayMode.LIVE -> CounterDisplayMode.DAYS
            }
            state.copy(counterMode = next)
        }
    }

    fun changeMoodMonth(deltaMonths: Long) {
        selectMoodMonth(controlState.value.selectedMoodMonth.plusMonths(deltaMonths))
    }

    fun selectMoodMonth(target: YearMonth) {
        if (target.isAfter(YearMonth.now())) return
        controlState.update { it.copy(selectedMoodMonth = target) }
        viewModelScope.launch {
            homeRepository.refreshMoodsForMonth(target)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            controlState.update { it.copy(isRefreshing = true, errorMessage = null) }
            launch { refreshAnnouncements() }
            launch { runCatching { diaryRepository.refreshDiaries() } }
            launch { runCatching { pinRepository.refreshPins() } }
            launch { runCatching { houseRepository.refreshAll() } }
            homeRepository.refreshHomeData()
                .onSuccess {
                    controlState.update { it.copy(isRefreshing = false) }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun refreshAnnouncements() {
        viewModelScope.launch {
            homeRepository.fetchAnnouncements()
                .onSuccess { list -> announcementsFlow.value = list }
        }
    }

    fun markAnnouncementRead(id: String) {
        dismissedPopupIdsFlow.update { it + id }
        viewModelScope.launch {
            homeRepository.markAnnouncementsRead(listOf(id))
        }
    }

    fun markAllAnnouncementsRead() {
        val ids = announcementsFlow.value.map { it.id }
        if (ids.isEmpty()) return
        dismissedPopupIdsFlow.update { it + ids }
        viewModelScope.launch {
            homeRepository.markAnnouncementsRead(ids)
            controlState.update { it.copy(message = "已将全部公告设为已读") }
        }
    }

    fun dismissAnnouncementPopup(id: String) {
        dismissedPopupIdsFlow.update { it + id }
    }

    fun updateStartDate(startDate: String) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            homeRepository.updateStartDate(startDate)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "已更新在一起的日期") }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun saveMood(moodKey: String, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            homeRepository.checkInMood(moodKey, note)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "今日心情已记录") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun saveAnniversary(
        existingId: String?,
        title: String,
        date: String,
        isLunar: Boolean,
        yearly: Boolean,
        countMode: String = DateCalculator.COUNT_MODE_COUNTDOWN,
        isMilestone: Boolean = false,
        pinned: Boolean,
        sortOrder: Int,
        onDone: () -> Unit
    ) {
        if (title.isBlank()) {
            controlState.update { it.copy(errorMessage = "请输入纪念日名称") }
            return
        }
        if (DateCalculator.parseLocalDateOrNull(date) == null) {
            controlState.update { it.copy(errorMessage = "日期格式需为 YYYY-MM-DD") }
            return
        }

        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            homeRepository.saveAnniversary(existingId, title, date, isLunar, yearly, countMode, isMilestone, pinned, sortOrder)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "纪念日已保存") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun reorderGroup(orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        viewModelScope.launch {
            homeRepository.reorderAnniversaries(orderedIds)
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun deleteAnniversary(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            homeRepository.deleteAnniversary(id)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "已删除纪念日") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun handleCoupon(couponId: String, approve: Boolean, replyNote: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, message = null) }
            houseRepository.fulfillCoupon(couponId, approve, replyNote)
                .onSuccess {
                    val msg = if (approve) "已确认兑现完成" else "已暂缓退回给对方"
                    controlState.update { it.copy(isSaving = false, message = msg) }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun clearMessage() {
        controlState.update { it.copy(message = null, errorMessage = null) }
    }
}
