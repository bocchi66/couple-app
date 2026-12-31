package com.er.forever.data.repository

import android.content.Context
import android.net.Uri
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.HouseDao
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.ChoreTemplateEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.PointsLedgerEntity
import com.er.forever.core.database.entity.RewardEntity
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.database.entity.UserEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.PocketBaseSseClient
import com.er.forever.core.network.dto.ConfirmChoreRequest
import com.er.forever.core.network.dto.CouponActionRequest
import com.er.forever.core.network.dto.CreateChoreLogRequest
import com.er.forever.core.network.dto.CreateChoreTemplateRequest
import com.er.forever.core.network.dto.CreateRewardRequest
import com.er.forever.core.network.dto.CreateTodoRequest
import com.er.forever.core.network.dto.FulfillCouponRequest
import com.er.forever.core.network.dto.RedeemRewardRequest
import com.er.forever.core.network.dto.UpdateTodoDoneRequest
import com.er.forever.core.network.dto.UpdateTodoRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.network.dto.UseCouponRequest
import com.er.forever.core.network.dto.WithdrawChoreRequest
import com.er.forever.core.util.ImageUploadUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class HouseRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val sseClient: PocketBaseSseClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val houseDao: HouseDao
) {
    val todosFlow: Flow<List<TodoEntity>> = houseDao.observeTodos()
    val choreTemplatesFlow: Flow<List<ChoreTemplateEntity>> = houseDao.observeChoreTemplates()
    val choreLogsFlow: Flow<List<ChoreLogEntity>> = houseDao.observeChoreLogs()
    val pointsLedgerFlow: Flow<List<PointsLedgerEntity>> = houseDao.observePointsLedger()
    val rewardsFlow: Flow<List<RewardEntity>> = houseDao.observeRewards()
    val couponsFlow: Flow<List<CouponEntity>> = houseDao.observeCoupons()
    val selfUserFlow: Flow<UserEntity?> = coupleDao.observeSelfUser()
    val partnerUserFlow: Flow<UserEntity?> = coupleDao.observePartnerUser()
    val realtimeEvents = sseClient.events

    fun startRealtime() {
        sseClient.connect(
            listOf("todos", "chore_templates", "chore_logs", "points_ledger", "rewards", "coupons")
        )
    }

    fun stopRealtime() {
        sseClient.disconnect()
    }

    suspend fun refreshAll(): Result<Unit> = runCatching {
        coroutineScope {
            val todosDef = async { api.listTodos() }
            val templatesDef = async { api.listChoreTemplates() }
            val logsDef = async { api.listChoreLogs() }
            val ledgerDef = async { api.listPointsLedger() }
            val rewardsDef = async { api.listRewards() }
            val couponsDef = async { api.listCoupons() }

            val todos = todosDef.await().items.map {
                TodoEntity(
                    id = it.id,
                    couple = it.couple,
                    title = it.title,
                    assignee = it.assignee,
                    due = it.due,
                    endTime = it.endTime,
                    done = it.done,
                    doneBy = it.doneBy,
                    choreTemplate = it.choreTemplate,
                    created = it.created
                )
            }
            val templates = templatesDef.await().items.map {
                ChoreTemplateEntity(
                    id = it.id,
                    couple = it.couple,
                    name = it.name,
                    icon = it.icon,
                    points = it.points
                )
            }
            val logs = logsDef.await().items.map {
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
            val ledger = ledgerDef.await().items.map {
                PointsLedgerEntity(
                    id = it.id,
                    couple = it.couple,
                    user = it.user,
                    delta = it.delta,
                    reason = it.reason,
                    refType = it.refType,
                    refId = it.refId,
                    created = it.created
                )
            }
            val rewards = rewardsDef.await().items.map {
                RewardEntity(
                    id = it.id,
                    couple = it.couple,
                    name = it.name,
                    icon = it.icon,
                    cost = it.cost,
                    performer = it.performer,
                    validDays = it.validDays,
                    active = it.active
                )
            }
            val coupons = couponsDef.await().items.map {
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

            houseDao.replaceAll(todos, templates, logs, ledger, rewards, coupons)
        }
    }

    suspend fun createTodo(
        title: String,
        assignee: String,
        due: String,
        endTime: String = "",
        choreTemplateId: String
    ): Result<Unit> = runCatching {
        val coupleId = resolveCoupleId()
        val created = api.createTodo(
            CreateTodoRequest(
                couple = coupleId,
                title = title.trim(),
                assignee = assignee,
                due = due.trim(),
                endTime = endTime.trim(),
                done = false,
                choreTemplate = choreTemplateId
            )
        )
        houseDao.insertTodos(
            listOf(
                TodoEntity(
                    id = created.id,
                    couple = created.couple,
                    title = created.title,
                    assignee = created.assignee,
                    due = created.due,
                    endTime = created.endTime,
                    done = created.done,
                    doneBy = created.doneBy,
                    choreTemplate = created.choreTemplate,
                    created = created.created
                )
            )
        )
    }

    suspend fun toggleTodoDone(todo: TodoEntity): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val nextDone = !todo.done
        val updated = api.updateTodoDone(
            id = todo.id,
            body = UpdateTodoDoneRequest(
                done = nextDone,
                doneBy = if (nextDone) session.userId else ""
            )
        )
        houseDao.insertTodos(
            listOf(
                TodoEntity(
                    id = updated.id,
                    couple = updated.couple,
                    title = updated.title,
                    assignee = updated.assignee,
                    due = updated.due,
                    endTime = updated.endTime,
                    done = updated.done,
                    doneBy = updated.doneBy,
                    choreTemplate = updated.choreTemplate,
                    created = updated.created
                )
            )
        )
        // 如果由未完成变为已完成且关联了家务模板，则自动发起一条待对方确认的打卡
        if (nextDone && todo.choreTemplate.isNotBlank()) {
            val tpl = houseDao.observeChoreTemplates().first().firstOrNull { it.id == todo.choreTemplate }
            if (tpl != null) {
                submitChoreLog(
                    template = tpl,
                    note = "完成待办「${todo.title}」",
                    photoUri = null
                ).getOrThrow()
            }
        }
    }

    suspend fun updateTodo(
        id: String,
        title: String,
        assignee: String,
        due: String,
        endTime: String = "",
        choreTemplateId: String
    ): Result<Unit> = runCatching {
        val updated = api.updateTodo(
            id = id,
            body = UpdateTodoRequest(
                title = title.trim(),
                assignee = assignee,
                due = due.trim(),
                endTime = endTime.trim(),
                choreTemplate = choreTemplateId
            )
        )
        houseDao.insertTodos(
            listOf(
                TodoEntity(
                    id = updated.id,
                    couple = updated.couple,
                    title = updated.title,
                    assignee = updated.assignee,
                    due = updated.due,
                    endTime = updated.endTime,
                    done = updated.done,
                    doneBy = updated.doneBy,
                    choreTemplate = updated.choreTemplate,
                    created = updated.created
                )
            )
        )
    }

    suspend fun deleteTodo(id: String): Result<Unit> = runCatching {
        val res = api.deleteTodo(id)
        if (!res.isSuccessful) throw IllegalStateException("删除待办失败（${res.code()}）")
        houseDao.deleteTodoById(id)
    }

    suspend fun deleteTodos(ids: List<String>): Result<Unit> = runCatching {
        for (id in ids) {
            val res = api.deleteTodo(id)
            if (!res.isSuccessful) throw IllegalStateException("删除待办失败（${res.code()}）")
            houseDao.deleteTodoById(id)
        }
    }

    suspend fun createChoreTemplate(name: String, icon: String, points: Int): Result<Unit> = runCatching {
        val coupleId = resolveCoupleId()
        val created = api.createChoreTemplate(
            CreateChoreTemplateRequest(
                couple = coupleId,
                name = name.trim(),
                icon = icon.ifBlank { "🧹" },
                points = points
            )
        )
        houseDao.insertChoreTemplates(
            listOf(
                ChoreTemplateEntity(
                    id = created.id,
                    couple = created.couple,
                    name = created.name,
                    icon = created.icon,
                    points = created.points
                )
            )
        )
    }

    suspend fun seedDefaultChores(): Result<Unit> = runCatching {
        val presets = listOf(
            Triple("洗碗", "🍽️", 5),
            Triple("倒垃圾", "🗑️", 5),
            Triple("买菜", "🥬", 10),
            Triple("做饭", "🍳", 15),
            Triple("洗晒衣服", "🧺", 10),
            Triple("大扫除", "🧹", 30)
        )
        for ((name, icon, pts) in presets) {
            createChoreTemplate(name, icon, pts).getOrThrow()
        }
    }

    suspend fun deleteChoreTemplate(id: String): Result<Unit> = runCatching {
        val res = api.deleteChoreTemplate(id)
        if (!res.isSuccessful) throw IllegalStateException("删除家务失败（${res.code()}）")
        houseDao.deleteChoreTemplateById(id)
    }

    suspend fun submitChoreLog(
        template: ChoreTemplateEntity,
        note: String,
        photoUri: Uri?
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val coupleId = resolveCoupleId()

        var photoUrl = ""
        if (photoUri != null) {
            val bytes = withContext(Dispatchers.IO) {
                ImageUploadUtils.prepareImageBytesForUpload(context, photoUri)
            }
            val sign = api.signUpload(UploadSignRequest(ext = "jpg"))
            withContext(Dispatchers.IO) {
                ImageUploadUtils.uploadBytesToPresignedUrl(
                    plainClient = plainOkHttpClient,
                    uploadUrl = sign.uploadUrl,
                    bytes = bytes,
                    contentType = sign.contentType
                )
            }
            photoUrl = sign.publicUrl
        }

        val created = api.createChoreLog(
            CreateChoreLogRequest(
                couple = coupleId,
                user = session.userId,
                template = template.id,
                templateName = template.name,
                points = template.points,
                photo = photoUrl,
                note = note.trim(),
                status = "pending"
            )
        )
        houseDao.insertChoreLogs(
            listOf(
                ChoreLogEntity(
                    id = created.id,
                    couple = created.couple,
                    user = created.user,
                    template = created.template,
                    templateName = created.templateName,
                    points = created.points,
                    photo = created.photo,
                    note = created.note,
                    status = created.status,
                    bonus = created.bonus,
                    confirmedBy = created.confirmedBy,
                    created = created.created
                )
            )
        )
    }

    suspend fun confirmChore(logId: String, approve: Boolean, bonus: Int): Result<Int> = runCatching {
        val res = api.confirmChore(
            ConfirmChoreRequest(
                logId = logId,
                action = if (approve) "confirm" else "reject",
                bonus = bonus
            )
        )
        refreshAll().getOrThrow()
        res.pointsAwarded
    }

    suspend fun withdrawChoreLog(logId: String): Result<Unit> = runCatching {
        api.withdrawChoreLog(WithdrawChoreRequest(logId = logId))
        houseDao.deleteChoreLogById(logId)
        refreshAll().getOrThrow()
    }

    suspend fun createReward(
        name: String,
        icon: String,
        cost: Int,
        performerId: String,
        validDays: Int
    ): Result<Unit> = runCatching {
        val coupleId = resolveCoupleId()
        val created = api.createReward(
            CreateRewardRequest(
                couple = coupleId,
                name = name.trim(),
                icon = icon.ifBlank { "🎁" },
                cost = cost,
                performer = performerId,
                validDays = validDays,
                active = true
            )
        )
        houseDao.insertRewards(
            listOf(
                RewardEntity(
                    id = created.id,
                    couple = created.couple,
                    name = created.name,
                    icon = created.icon,
                    cost = created.cost,
                    performer = created.performer,
                    validDays = created.validDays,
                    active = created.active
                )
            )
        )
    }

    suspend fun seedDefaultRewards(): Result<Unit> = runCatching {
        val partner = coupleDao.observePartnerUser().first()
        val partnerId = partner?.id.orEmpty()
        val presets = listOf(
            Triple("奶茶券", "🧋", 20),
            Triple("按摩 20 分钟", "💆", 35),
            Triple("免洗碗一次", "✨", 25),
            Triple("指定周末吃什么", "🍲", 50)
        )
        for ((name, icon, cost) in presets) {
            createReward(name, icon, cost, partnerId, validDays = 30).getOrThrow()
        }
    }

    suspend fun deleteReward(id: String): Result<Unit> = runCatching {
        val res = api.deleteReward(id)
        if (!res.isSuccessful) throw IllegalStateException("删除奖励失败（${res.code()}）")
        houseDao.deleteRewardById(id)
    }

    suspend fun redeemReward(rewardId: String): Result<Int> = runCatching {
        val res = api.redeemReward(RedeemRewardRequest(rewardId = rewardId))
        refreshAll().getOrThrow()
        res.balance
    }

    suspend fun useCoupon(couponId: String, useNote: String): Result<Unit> = runCatching {
        api.useCoupon(UseCouponRequest(couponId = couponId, useNote = useNote.trim()))
        refreshAll().getOrThrow()
    }

    suspend fun cancelCouponUse(couponId: String): Result<Unit> = runCatching {
        api.cancelCouponUse(CouponActionRequest(couponId = couponId))
        refreshAll().getOrThrow()
    }

    suspend fun fulfillCoupon(
        couponId: String,
        approve: Boolean,
        replyNote: String
    ): Result<Unit> = runCatching {
        api.fulfillCoupon(
            FulfillCouponRequest(
                couponId = couponId,
                action = if (approve) "fulfill" else "return",
                replyNote = replyNote.trim()
            )
        )
        refreshAll().getOrThrow()
    }

    private suspend fun resolveCoupleId(): String {
        val sessionCouple = sessionManager.sessionFlow.first().coupleId
        if (sessionCouple.isNotBlank()) return sessionCouple
        return coupleDao.observeCouple().first()?.id
            ?: throw IllegalStateException("尚未完成伴侣绑定")
    }
}
