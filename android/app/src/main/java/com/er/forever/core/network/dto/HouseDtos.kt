package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChoreTemplateDto(
    val id: String,
    val couple: String = "",
    val name: String = "",
    val icon: String = "",
    val points: Int = 0
)

@Serializable
data class CreateChoreTemplateRequest(
    val couple: String,
    val name: String,
    val icon: String,
    val points: Int
)

@Serializable
data class TodoDto(
    val id: String,
    val couple: String = "",
    val title: String = "",
    val assignee: String = "",
    val due: String = "",
    @SerialName("end_time") val endTime: String = "",
    val done: Boolean = false,
    @SerialName("done_by") val doneBy: String = "",
    @SerialName("chore_template") val choreTemplate: String = "",
    val created: String = ""
)

@Serializable
data class CreateTodoRequest(
    val couple: String,
    val title: String,
    val assignee: String = "",
    val due: String = "",
    @SerialName("end_time") val endTime: String = "",
    val done: Boolean = false,
    @SerialName("chore_template") val choreTemplate: String = ""
)

@Serializable
data class UpdateTodoDoneRequest(
    val done: Boolean,
    @SerialName("done_by") val doneBy: String
)

@Serializable
data class UpdateTodoRequest(
    val title: String,
    val assignee: String = "",
    val due: String = "",
    @SerialName("end_time") val endTime: String = "",
    @SerialName("chore_template") val choreTemplate: String = ""
)

@Serializable
data class ChoreLogDto(
    val id: String,
    val couple: String = "",
    val user: String = "",
    val template: String = "",
    @SerialName("template_name") val templateName: String = "",
    val points: Int = 0,
    val photo: String = "",
    val note: String = "",
    val status: String = "pending",
    val bonus: Int = 0,
    @SerialName("confirmed_by") val confirmedBy: String = "",
    val created: String = ""
)

@Serializable
data class CreateChoreLogRequest(
    val couple: String,
    val user: String,
    val template: String = "",
    @SerialName("template_name") val templateName: String,
    val points: Int,
    val photo: String = "",
    val note: String = "",
    val status: String = "pending"
)

@Serializable
data class ConfirmChoreRequest(
    @SerialName("log_id") val logId: String,
    val action: String,
    val bonus: Int = 0
)

@Serializable
data class ConfirmChoreResponse(
    val status: String = "",
    @SerialName("points_awarded") val pointsAwarded: Int = 0
)

@Serializable
data class WithdrawChoreRequest(
    @SerialName("log_id") val logId: String
)

@Serializable
data class WithdrawChoreResponse(
    val ok: Boolean = true,
    val id: String = ""
)

@Serializable
data class PointsLedgerDto(
    val id: String,
    val couple: String = "",
    val user: String = "",
    val delta: Int = 0,
    val reason: String = "",
    @SerialName("ref_type") val refType: String = "",
    @SerialName("ref_id") val refId: String = "",
    val created: String = ""
)

@Serializable
data class RewardDto(
    val id: String,
    val couple: String = "",
    val name: String = "",
    val icon: String = "",
    val cost: Int = 0,
    val performer: String = "",
    @SerialName("valid_days") val validDays: Int = 0,
    val active: Boolean = true
)

@Serializable
data class CreateRewardRequest(
    val couple: String,
    val name: String,
    val icon: String,
    val cost: Int,
    val performer: String = "",
    @SerialName("valid_days") val validDays: Int = 0,
    val active: Boolean = true
)

@Serializable
data class CouponDto(
    val id: String,
    val couple: String = "",
    val owner: String = "",
    val performer: String = "",
    val reward: String = "",
    @SerialName("reward_name") val rewardName: String = "",
    @SerialName("reward_icon") val rewardIcon: String = "",
    val cost: Int = 0,
    val status: String = "unused",
    @SerialName("expires_at") val expiresAt: String = "",
    @SerialName("use_note") val useNote: String = "",
    @SerialName("reply_note") val replyNote: String = "",
    @SerialName("fulfilled_at") val fulfilledAt: String = "",
    val created: String = ""
)

@Serializable
data class RedeemRewardRequest(
    @SerialName("reward_id") val rewardId: String
)

@Serializable
data class CouponActionRequest(
    @SerialName("coupon_id") val couponId: String
)

@Serializable
data class UseCouponRequest(
    @SerialName("coupon_id") val couponId: String,
    @SerialName("use_note") val useNote: String = ""
)

@Serializable
data class FulfillCouponRequest(
    @SerialName("coupon_id") val couponId: String,
    val action: String = "fulfill",
    @SerialName("reply_note") val replyNote: String = ""
)

@Serializable
data class RedeemRewardResponse(
    val balance: Int = 0
)

@Serializable
data class CouponStatusResponse(
    val status: String = ""
)
