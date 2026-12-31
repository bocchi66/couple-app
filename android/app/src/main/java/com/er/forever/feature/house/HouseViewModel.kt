package com.er.forever.feature.house

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.ChoreTemplateEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.PointsLedgerEntity
import com.er.forever.core.database.entity.RewardEntity
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.data.repository.AuthRepository
import com.er.forever.data.repository.HouseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HouseUiState(
    val selfId: String = "",
    val selfNickname: String = "我",
    val partnerId: String = "",
    val partnerNickname: String = "TA",
    val myPoints: Int = 0,
    val partnerPoints: Int = 0,
    val pendingTodos: List<TodoEntity> = emptyList(),
    val completedTodos: List<TodoEntity> = emptyList(),
    val choreTemplates: List<ChoreTemplateEntity> = emptyList(),
    val pendingConfirmLogs: List<ChoreLogEntity> = emptyList(),
    val recentChoreLogs: List<ChoreLogEntity> = emptyList(),
    val ledgerItems: List<PointsLedgerEntity> = emptyList(),
    val rewards: List<RewardEntity> = emptyList(),
    val pendingFulfillCoupons: List<CouponEntity> = emptyList(),
    val myCoupons: List<CouponEntity> = emptyList(),
    val isRefreshing: Boolean = false,
    val isBusy: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class HouseControlState(
    val isRefreshing: Boolean = false,
    val isBusy: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

private data class HouseUsersInfo(
    val selfId: String,
    val selfName: String,
    val partnerId: String,
    val partnerName: String
)

private data class HouseCollectionsBundle(
    val todos: List<TodoEntity>,
    val templates: List<ChoreTemplateEntity>,
    val logs: List<ChoreLogEntity>,
    val ledger: List<PointsLedgerEntity>,
    val rewards: List<RewardEntity>,
    val coupons: List<CouponEntity>
)

@HiltViewModel
class HouseViewModel @Inject constructor(
    private val houseRepository: HouseRepository,
    authRepository: AuthRepository
) : ViewModel() {

    private val controlState = MutableStateFlow(HouseControlState())

    private val usersFlow = combine(
        authRepository.sessionFlow,
        houseRepository.selfUserFlow,
        houseRepository.partnerUserFlow
    ) { session, selfUser, partnerUser ->
        HouseUsersInfo(
            selfId = session.userId,
            selfName = selfUser?.nickname?.ifBlank { session.nickname } ?: session.nickname.ifBlank { "我" },
            partnerId = partnerUser?.id.orEmpty(),
            partnerName = partnerUser?.nickname?.ifBlank { "TA" } ?: "TA"
        )
    }

    private val collectionsFirstHalf = combine(
        houseRepository.todosFlow,
        houseRepository.choreTemplatesFlow,
        houseRepository.choreLogsFlow
    ) { todos, templates, logs ->
        Triple(todos, templates, logs)
    }

    private val collectionsSecondHalf = combine(
        houseRepository.pointsLedgerFlow,
        houseRepository.rewardsFlow,
        houseRepository.couponsFlow
    ) { ledger, rewards, coupons ->
        Triple(ledger, rewards, coupons)
    }

    private val collectionsFlow = combine(
        collectionsFirstHalf,
        collectionsSecondHalf
    ) { first, second ->
        HouseCollectionsBundle(
            todos = first.first,
            templates = first.second,
            logs = first.third,
            ledger = second.first,
            rewards = second.second,
            coupons = second.third
        )
    }

    val uiState: StateFlow<HouseUiState> = combine(
        usersFlow,
        collectionsFlow,
        controlState
    ) { users, data, ctrl ->
        val myPts = data.ledger.filter { it.user == users.selfId }.sumOf { it.delta }
        val partnerPts = data.ledger.filter { it.user != users.selfId }.sumOf { it.delta }

        val pendingConfirm = data.logs.filter { it.status == "pending" && it.user != users.selfId }
        val pendingFulfill = data.coupons.filter {
            it.status == "requested" && it.owner != users.selfId
        }
        val myCoupons = data.coupons.filter { it.owner == users.selfId }

        HouseUiState(
            selfId = users.selfId,
            selfNickname = users.selfName,
            partnerId = users.partnerId,
            partnerNickname = users.partnerName,
            myPoints = myPts,
            partnerPoints = partnerPts,
            pendingTodos = data.todos.filter { !it.done },
            completedTodos = data.todos.filter { it.done },
            choreTemplates = data.templates,
            pendingConfirmLogs = pendingConfirm,
            recentChoreLogs = data.logs,
            ledgerItems = data.ledger,
            rewards = data.rewards,
            pendingFulfillCoupons = pendingFulfill,
            myCoupons = myCoupons,
            isRefreshing = ctrl.isRefreshing,
            isBusy = ctrl.isBusy,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HouseUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            houseRepository.realtimeEvents
                .debounce(400)
                .collect {
                    houseRepository.refreshAll()
                }
        }
    }

    fun startRealtime() {
        houseRepository.startRealtime()
    }

    fun stopRealtime() {
        houseRepository.stopRealtime()
    }

    fun refresh() {
        viewModelScope.launch {
            controlState.update { it.copy(isRefreshing = true, errorMessage = null) }
            houseRepository.refreshAll()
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

    fun createTodo(
        title: String,
        assignee: String,
        due: String,
        endTime: String = "",
        choreTemplateId: String,
        onDone: () -> Unit
    ) {
        if (title.isBlank()) {
            controlState.update { it.copy(errorMessage = "请输入待办内容") }
            return
        }
        runBusyAction(successMsg = "已添加待办", onSuccess = onDone) {
            houseRepository.createTodo(title, assignee, due, endTime, choreTemplateId).getOrThrow()
        }
    }

    fun toggleTodo(todo: TodoEntity) {
        viewModelScope.launch {
            houseRepository.toggleTodoDone(todo)
                .onSuccess {
                    if (!todo.done && todo.choreTemplate.isNotBlank()) {
                        controlState.update { it.copy(message = "待办已完成，并已自动提交家务打卡") }
                    }
                }
                .onFailure { throwable ->
                    controlState.update { it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable)) }
                }
        }
    }

    fun updateTodo(
        id: String,
        title: String,
        assignee: String,
        due: String,
        endTime: String = "",
        choreTemplateId: String,
        onDone: () -> Unit
    ) {
        if (title.isBlank()) {
            controlState.update { it.copy(errorMessage = "请输入待办内容") }
            return
        }
        runBusyAction(successMsg = "已更新待办", onSuccess = onDone) {
            houseRepository.updateTodo(id, title, assignee, due, endTime, choreTemplateId).getOrThrow()
        }
    }

    fun deleteTodo(id: String) {
        runBusyAction(successMsg = "已删除待办") {
            houseRepository.deleteTodo(id).getOrThrow()
        }
    }

    fun deleteCompletedTodos() {
        val ids = uiState.value.completedTodos.map { it.id }
        if (ids.isEmpty()) return
        runBusyAction(successMsg = "已清空已完成待办") {
            houseRepository.deleteTodos(ids).getOrThrow()
        }
    }

    fun createChoreTemplate(name: String, icon: String, points: Int, onDone: () -> Unit) {
        if (name.isBlank() || points <= 0) {
            controlState.update { it.copy(errorMessage = "请填写家务名称和大于 0 的积分") }
            return
        }
        runBusyAction(successMsg = "已添加家务项目", onSuccess = onDone) {
            houseRepository.createChoreTemplate(name, icon, points).getOrThrow()
        }
    }

    fun seedDefaultChores() {
        runBusyAction(successMsg = "已导入常用家务清单") {
            houseRepository.seedDefaultChores().getOrThrow()
        }
    }

    fun deleteChoreTemplate(id: String) {
        runBusyAction(successMsg = "已删除家务项目") {
            houseRepository.deleteChoreTemplate(id).getOrThrow()
        }
    }

    fun submitChoreLog(
        template: ChoreTemplateEntity,
        note: String,
        photoUri: Uri?,
        onDone: () -> Unit
    ) {
        runBusyAction(successMsg = "已打卡，等待对方确认后入账", onSuccess = onDone) {
            houseRepository.submitChoreLog(template, note, photoUri).getOrThrow()
        }
    }

    fun confirmChore(logId: String, approve: Boolean, bonus: Int) {
        val msg = if (approve) "已确认，积分已到账" else "已驳回该打卡"
        runBusyAction(successMsg = msg) {
            houseRepository.confirmChore(logId, approve, bonus).getOrThrow()
        }
    }

    fun withdrawChoreLog(logId: String) {
        runBusyAction(successMsg = "已撤回该条打卡记录") {
            houseRepository.withdrawChoreLog(logId).getOrThrow()
        }
    }

    fun createReward(
        name: String,
        icon: String,
        cost: Int,
        performerId: String,
        validDays: Int,
        onDone: () -> Unit
    ) {
        if (name.isBlank() || cost <= 0) {
            controlState.update { it.copy(errorMessage = "请填写奖励名称和大于 0 的所需积分") }
            return
        }
        runBusyAction(successMsg = "已上架奖励", onSuccess = onDone) {
            houseRepository.createReward(name, icon, cost, performerId, validDays).getOrThrow()
        }
    }

    fun seedDefaultRewards() {
        runBusyAction(successMsg = "已导入示例奖励") {
            houseRepository.seedDefaultRewards().getOrThrow()
        }
    }

    fun deleteReward(id: String) {
        runBusyAction(successMsg = "已下架奖励") {
            houseRepository.deleteReward(id).getOrThrow()
        }
    }

    fun redeemReward(rewardId: String) {
        runBusyAction(successMsg = "兑换成功，已放入我的券包") {
            houseRepository.redeemReward(rewardId).getOrThrow()
        }
    }

    fun useCoupon(couponId: String, useNote: String, onDone: () -> Unit) {
        runBusyAction(successMsg = "已递出券，等待对方确认兑现", onSuccess = onDone) {
            houseRepository.useCoupon(couponId, useNote).getOrThrow()
        }
    }

    fun cancelCouponUse(couponId: String) {
        runBusyAction(successMsg = "已撤回使用，券已恢复为可使用") {
            houseRepository.cancelCouponUse(couponId).getOrThrow()
        }
    }

    fun fulfillCoupon(couponId: String, approve: Boolean, replyNote: String, onDone: () -> Unit) {
        val msg = if (approve) "已确认兑现完成" else "已暂缓退回给对方"
        runBusyAction(successMsg = msg, onSuccess = onDone) {
            houseRepository.fulfillCoupon(couponId, approve, replyNote).getOrThrow()
        }
    }

    fun clearMessage() {
        controlState.update { it.copy(message = null, errorMessage = null) }
    }

    private fun runBusyAction(
        successMsg: String,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            controlState.update { it.copy(isBusy = true, errorMessage = null, message = null) }
            runCatching { block() }
                .onSuccess {
                    controlState.update { it.copy(isBusy = false, message = successMsg) }
                    onSuccess?.invoke()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }
}
