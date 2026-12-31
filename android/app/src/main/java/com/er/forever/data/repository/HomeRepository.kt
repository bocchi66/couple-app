package com.er.forever.data.repository

import android.content.Context
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.HomeDao
import com.er.forever.core.database.dao.HouseDao
import com.er.forever.core.database.entity.AnniversaryEntity
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.CoupleEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.MoodEntity
import com.er.forever.core.database.entity.UserEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.PocketBaseSseClient
import com.er.forever.core.network.dto.ActivityItemDto
import com.er.forever.core.network.dto.SaveAnniversaryRequest
import com.er.forever.core.network.dto.UpdateAnniversaryOrderRequest
import com.er.forever.core.network.dto.UpdateStartDateRequest
import com.er.forever.core.network.dto.UpsertMoodRequest
import com.er.forever.core.util.DateCalculator
import com.er.forever.widget.WidgetSnapshot
import com.er.forever.widget.WidgetSnapshotStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    private val sseClient: PocketBaseSseClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val homeDao: HomeDao,
    private val houseDao: HouseDao
) {
    val coupleFlow: Flow<CoupleEntity?> = coupleDao.observeCouple()
    val selfUserFlow: Flow<UserEntity?> = coupleDao.observeSelfUser()
    val partnerUserFlow: Flow<UserEntity?> = coupleDao.observePartnerUser()
    val anniversariesFlow: Flow<List<AnniversaryEntity>> = homeDao.observeAnniversaries()
    val allMoodsFlow: Flow<List<MoodEntity>> = homeDao.observeAllMoods()
    val couponsFlow: Flow<List<CouponEntity>> = houseDao.observeCoupons()
    val realtimeEvents = sseClient.events

    private val _recentActivitiesFlow = MutableStateFlow<List<ActivityItemDto>>(emptyList())
    val recentActivitiesFlow: StateFlow<List<ActivityItemDto>> = _recentActivitiesFlow.asStateFlow()

    fun observeTodayMoods(date: String = LocalDate.now().toString()): Flow<List<MoodEntity>> {
        return homeDao.observeMoodsByDate(date)
    }

    fun startRealtime() {
        sseClient.connect(listOf("anniversaries", "moods", "couples", "coupons", "chore_logs"))
    }

    fun stopRealtime() {
        sseClient.disconnect()
    }

    suspend fun refreshHomeData(): Result<Unit> = runCatching {
        val todayStr = LocalDate.now().toString()
        coroutineScope {
            val meDeferred = async { api.getCoupleMe() }
            val annDeferred = async { api.listAnniversaries() }
            val moodDeferred = async { api.listMoods(filter = null, perPage = 500, sort = "-date") }
            val couponDeferred = async { api.listCoupons() }
            val choreLogsDeferred = async { api.listChoreLogs(perPage = 50) }
            val recentDeferred = async { runCatching { api.getRecentActivities().items }.getOrDefault(emptyList()) }

            val me = meDeferred.await()
            val anns = annDeferred.await().items
            val moods = moodDeferred.await().items
            val coupons = couponDeferred.await().items
            val choreLogs = choreLogsDeferred.await().items
            _recentActivitiesFlow.value = recentDeferred.await()

            val couple = me.couple
            if (!me.paired || couple == null) {
                sessionManager.updateCoupleId("")
                coupleDao.clearCouples()
                coupleDao.clearPartnerUser()
                homeDao.clearAnniversaries()
                homeDao.clearMoods()
                WidgetSnapshotStore.clearAndRefresh(context)
                return@coroutineScope
            }
            sessionManager.updateCoupleId(couple.id)
            coupleDao.upsertCouple(
                CoupleEntity(
                    id = couple.id,
                    userA = couple.userA,
                    userB = couple.userB,
                    startDate = couple.startDate,
                    inviteCode = couple.inviteCode,
                    inviteExpires = couple.inviteExpires,
                    paired = me.paired,
                    homeTitle = couple.homeTitle,
                    isBotPartner = couple.isBotPartner,
                    customMoodsJson = PersonalizationDefaults.encodeCustomMoods(couple.customMoods),
                    diaryMoodTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryMoodTags),
                    diaryWeatherTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryWeatherTags)
                )
            )
            val partner = me.partner
            if (partner != null) {
                coupleDao.upsertUsers(
                    listOf(
                        UserEntity(
                            id = partner.id,
                            email = partner.email,
                            nickname = partner.nickname,
                            avatar = partner.avatar,
                            avatarKey = partner.avatarKey,
                            birthday = partner.birthday,
                            birthdayLunar = partner.birthdayLunar,
                            isBot = partner.isBot,
                            isSelf = false
                        )
                    )
                )
            }

            homeDao.replaceAnniversaries(
                anns.map {
                    AnniversaryEntity(
                        id = it.id,
                        couple = it.couple,
                        title = it.title,
                        date = it.date,
                        isLunar = it.isLunar,
                        yearly = it.yearly,
                        countMode = it.countMode.ifBlank { DateCalculator.COUNT_MODE_COUNTDOWN },
                        isMilestone = it.isMilestone,
                        pinned = it.pinned,
                        sortOrder = it.sortOrder
                    )
                }
            )
            homeDao.clearMoods()
            if (moods.isNotEmpty()) {
                homeDao.upsertMoods(
                    moods.map {
                        MoodEntity(
                            id = it.id,
                            couple = it.couple,
                            user = it.user,
                            date = it.date,
                            mood = it.mood,
                            note = it.note
                        )
                    }
                )
            }
            houseDao.clearCoupons()
            if (coupons.isNotEmpty()) {
                houseDao.insertCoupons(
                    coupons.map {
                        CouponEntity(
                            id = it.id,
                            couple = it.couple,
                            owner = it.owner,
                            performer = it.performer,
                            reward = it.reward,
                            rewardName = it.rewardName,
                            rewardIcon = it.rewardIcon,
                            cost = it.cost,
                            status = it.status,
                            expiresAt = it.expiresAt,
                            useNote = it.useNote,
                            replyNote = it.replyNote,
                            fulfilledAt = it.fulfilledAt,
                            created = it.created
                        )
                    }
                )
            }
            houseDao.clearChoreLogs()
            if (choreLogs.isNotEmpty()) {
                houseDao.insertChoreLogs(
                    choreLogs.map {
                        ChoreLogEntity(
                            id = it.id,
                            couple = it.couple,
                            user = it.user,
                            template = it.template,
                            templateName = it.templateName,
                            points = it.points,
                            photo = it.photo,
                            note = it.note,
                            status = it.status,
                            bonus = it.bonus,
                            confirmedBy = it.confirmedBy,
                            created = it.created
                        )
                    }
                )
            }
        }
        syncWidgetSnapshot()
    }

    suspend fun refreshMoodsForMonth(yearMonth: YearMonth): Result<Unit> = runCatching {
        val start = yearMonth.atDay(1).toString()
        val end = yearMonth.atEndOfMonth().toString()
        val moods = api.listMoods(
            filter = "date >= '$start' && date <= '$end'",
            perPage = 100,
            sort = "-date"
        ).items
        if (moods.isNotEmpty()) {
            homeDao.upsertMoods(
                moods.map {
                    MoodEntity(
                        id = it.id,
                        couple = it.couple,
                        user = it.user,
                        date = it.date,
                        mood = it.mood,
                        note = it.note
                    )
                }
            )
        }
    }

    suspend fun updateStartDate(startDate: String): Result<Unit> = runCatching {
        val response = api.updateStartDate(UpdateStartDateRequest(startDate = startDate))
        val couple = response.couple
        coupleDao.upsertCouple(
            CoupleEntity(
                id = couple.id,
                userA = couple.userA,
                userB = couple.userB,
                startDate = couple.startDate,
                inviteCode = couple.inviteCode,
                inviteExpires = couple.inviteExpires,
                paired = couple.userA.isNotBlank() && couple.userB.isNotBlank(),
                homeTitle = couple.homeTitle,
                customMoodsJson = PersonalizationDefaults.encodeCustomMoods(couple.customMoods),
                diaryMoodTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryMoodTags),
                diaryWeatherTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryWeatherTags)
            )
        )
        runCatching {
            val anns = api.listAnniversaries().items
            homeDao.replaceAnniversaries(
                anns.map {
                    AnniversaryEntity(
                        id = it.id,
                        couple = it.couple,
                        title = it.title,
                        date = it.date,
                        isLunar = it.isLunar,
                        yearly = it.yearly,
                        countMode = it.countMode.ifBlank { DateCalculator.COUNT_MODE_COUNTDOWN },
                        isMilestone = it.isMilestone,
                        pinned = it.pinned,
                        sortOrder = it.sortOrder
                    )
                }
            )
        }
        syncWidgetSnapshot()
    }

    suspend fun saveAnniversary(
        existingId: String?,
        title: String,
        date: String,
        isLunar: Boolean,
        yearly: Boolean,
        countMode: String = DateCalculator.COUNT_MODE_COUNTDOWN,
        isMilestone: Boolean = false,
        pinned: Boolean,
        sortOrder: Int
    ): Result<Unit> = runCatching {
        val coupleId = resolveCoupleId()
        val normalizedMode = if (countMode == DateCalculator.COUNT_MODE_COUNTUP) {
            DateCalculator.COUNT_MODE_COUNTUP
        } else {
            DateCalculator.COUNT_MODE_COUNTDOWN
        }
        val effectiveYearly = yearly
        val existingList = homeDao.observeAnniversaries().first()
        val oldItem = existingId?.let { id -> existingList.firstOrNull { it.id == id } }
        val resolvedSortOrder = if (oldItem != null && oldItem.pinned == pinned && sortOrder > 0) {
            sortOrder
        } else {
            val maxInGroup = existingList.filter { it.pinned == pinned }.maxOfOrNull { it.sortOrder } ?: 0
            maxInGroup + 1
        }

        val request = SaveAnniversaryRequest(
            couple = coupleId,
            title = title.trim(),
            date = date.trim(),
            isLunar = isLunar,
            yearly = effectiveYearly,
            countMode = normalizedMode,
            isMilestone = isMilestone,
            pinned = pinned,
            sortOrder = resolvedSortOrder
        )
        val saved = if (existingId.isNullOrBlank()) {
            api.createAnniversary(request)
        } else {
            api.updateAnniversary(existingId, request)
        }
        homeDao.insertAnniversaries(
            listOf(
                AnniversaryEntity(
                    id = saved.id,
                    couple = saved.couple,
                    title = saved.title,
                    date = saved.date,
                    isLunar = saved.isLunar,
                    yearly = saved.yearly,
                    countMode = saved.countMode.ifBlank { normalizedMode },
                    isMilestone = saved.isMilestone,
                    pinned = saved.pinned,
                    sortOrder = saved.sortOrder
                )
            )
        )
        syncWidgetSnapshot()
    }

    suspend fun reorderAnniversaries(orderedIds: List<String>): Result<Unit> = runCatching {
        orderedIds.forEachIndexed { index, id ->
            homeDao.updateAnniversarySortOrder(id, index + 1)
        }
        orderedIds.forEachIndexed { index, id ->
            api.updateAnniversaryOrder(id, UpdateAnniversaryOrderRequest(sortOrder = index + 1))
        }
        syncWidgetSnapshot()
    }

    suspend fun deleteAnniversary(id: String): Result<Unit> = runCatching {
        val response = api.deleteAnniversary(id)
        if (!response.isSuccessful) {
            throw IllegalStateException("删除失败（${response.code()}）")
        }
        homeDao.deleteAnniversaryById(id)
        syncWidgetSnapshot()
    }

    suspend fun checkInMood(moodKey: String, note: String): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()
        val todayStr = LocalDate.now().toString()
        val existingToday = homeDao.observeMoodsByDate(todayStr).first()
            .firstOrNull { it.user == session.userId }

        val req = UpsertMoodRequest(
            couple = coupleId,
            user = session.userId,
            date = todayStr,
            mood = moodKey,
            note = note.trim()
        )
        val saved = if (existingToday == null) {
            api.createMood(req)
        } else {
            api.updateMood(existingToday.id, req)
        }
        homeDao.upsertMoods(
            listOf(
                MoodEntity(
                    id = saved.id,
                    couple = saved.couple,
                    user = saved.user,
                    date = saved.date,
                    mood = saved.mood,
                    note = saved.note
                )
            )
        )
    }

    private suspend fun resolveCoupleId(): String {
        val sessionCouple = sessionManager.sessionFlow.first().coupleId
        if (sessionCouple.isNotBlank()) return sessionCouple
        return coupleDao.observeCouple().first()?.id
            ?: throw IllegalStateException("尚未完成伴侣绑定")
    }

    private suspend fun syncWidgetSnapshot() {
        val today = LocalDate.now()
        val selfUser = coupleDao.observeSelfUser().first()
        val partnerUser = coupleDao.observePartnerUser().first()
        val couple = coupleDao.observeCouple().first()
        val anniversaries = homeDao.observeAnniversaries().first()

        val startDateStr = couple?.startDate.orEmpty()
        val startDate = DateCalculator.parseLocalDateOrNull(startDateStr)

        val customItems = anniversaries.mapNotNull {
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
        }
        val nextEvent = customItems
            .filter { it.daysRemaining >= 0 }
            .minByOrNull { it.daysRemaining }

        WidgetSnapshotStore.saveAndRefresh(
            context = context,
            snapshot = WidgetSnapshot(
                selfNickname = selfUser?.nickname.orEmpty(),
                partnerNickname = partnerUser?.nickname.orEmpty(),
                startDate = startDateStr,
                nextEventTitle = nextEvent?.title.orEmpty(),
                nextEventDate = nextEvent?.nextSolarDate?.toString().orEmpty()
            )
        )
    }

    suspend fun fetchAnnouncements(): Result<List<AnnouncementItem>> = runCatching {
        val baseUrl = sessionManager.sessionFlow.first().baseUrl
        api.listAnnouncements().items.map { dto ->
            val merged = buildList {
                dto.imageUrl
                    .split(Regex("(?=https?://)", RegexOption.IGNORE_CASE))
                    .flatMap { chunk -> chunk.split(Regex("""[\r\n,，;；\s"'<>\[\]]+""")) }
                    .map { it.trim().trimEnd(',', '，', ';', '；') }
                    .filter {
                        it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true)
                    }
                    .forEach { add(it) }
                if (dto.image.isNotBlank()) {
                    add("${baseUrl}api/files/announcements/${dto.id}/${dto.image}")
                }
                dto.images.orEmpty().forEach { fileName ->
                    if (fileName.isNotBlank()) {
                        add("${baseUrl}api/files/announcements/${dto.id}/$fileName")
                    }
                }
            }.distinct()
            AnnouncementItem(
                id = dto.id,
                title = dto.title,
                content = dto.content,
                imageUrl = merged.firstOrNull().orEmpty(),
                imageUrls = merged,
                pinned = dto.pinned,
                created = dto.created
            )
        }.sortedWith(compareByDescending<AnnouncementItem> { it.pinned }.thenByDescending { it.created })
    }

    suspend fun markAnnouncementsRead(ids: Collection<String>) {
        sessionManager.markAnnouncementsRead(ids)
    }
}

data class AnnouncementItem(
    val id: String,
    val title: String,
    val content: String,
    val imageUrl: String,
    val imageUrls: List<String> = emptyList(),
    val pinned: Boolean = false,
    val created: String
)
