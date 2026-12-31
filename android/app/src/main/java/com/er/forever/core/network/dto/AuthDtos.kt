package com.er.forever.core.network.dto

import com.er.forever.core.model.BucketCategoryItem
import com.er.forever.core.model.CustomMoodItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val passwordConfirm: String,
    val nickname: String
)

@Serializable
data class SendEmailCodeRequest(
    val email: String = "",
    val purpose: String
)

@Serializable
data class SimpleOkResponse(
    val ok: Boolean = false,
    val message: String = ""
)

@Serializable
data class RegisterWithCodeRequest(
    val email: String,
    val password: String,
    val passwordConfirm: String,
    val nickname: String,
    val code: String
)

@Serializable
data class ChangePasswordWithCodeRequest(
    val code: String,
    @SerialName("new_password") val newPassword: String,
    @SerialName("new_password_confirm") val newPasswordConfirm: String
)

@Serializable
data class ChangePasswordResponse(
    val ok: Boolean = false,
    val token: String = "",
    val message: String = ""
)

@Serializable
data class LoginRequest(
    val identity: String,
    val password: String
)

@Serializable
data class UserDto(
    val id: String,
    val email: String = "",
    val nickname: String = "",
    val avatar: String = "",
    @SerialName("avatar_key") val avatarKey: String = "",
    val couple: String = "",
    val birthday: String = "",
    @SerialName("birthday_lunar") val birthdayLunar: Boolean = false,
    @SerialName("is_bot") val isBot: Boolean = false,
    @SerialName("is_pro") val isPro: Boolean = false,
    @SerialName("badge_text") val badgeText: String = "",
    @SerialName("equipped_badge") val equippedBadge: String = "",
    @SerialName("pro_badge_style") val proBadgeStyle: String = "",
    val created: String = ""
)

@Serializable
data class AuthResponse(
    val token: String,
    val record: UserDto
)

@Serializable
data class CoupleDto(
    val id: String,
    @SerialName("user_a") val userA: String = "",
    @SerialName("user_b") val userB: String = "",
    @SerialName("invite_code") val inviteCode: String = "",
    @SerialName("invite_expires") val inviteExpires: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("home_title") val homeTitle: String = "",
    @SerialName("is_bot_partner") val isBotPartner: Boolean = false,
    @SerialName("custom_moods") val customMoods: List<CustomMoodItem> = emptyList(),
    @SerialName("diary_mood_tags") val diaryMoodTags: List<String> = emptyList(),
    @SerialName("diary_weather_tags") val diaryWeatherTags: List<String> = emptyList(),
    @SerialName("bucket_categories") val bucketCategories: List<BucketCategoryItem> = emptyList()
)

@Serializable
data class UpdateCustomTagsRequest(
    @SerialName("custom_moods") val customMoods: List<CustomMoodItem>? = null,
    @SerialName("diary_mood_tags") val diaryMoodTags: List<String>? = null,
    @SerialName("diary_weather_tags") val diaryWeatherTags: List<String>? = null,
    @SerialName("bucket_categories") val bucketCategories: List<BucketCategoryItem>? = null
)

@Serializable
data class UpdateCustomTagsResponse(
    val couple: CoupleDto
)

@Serializable
data class UpdateHomeTitleRequest(
    @SerialName("home_title") val homeTitle: String
)

@Serializable
data class UpdateHomeTitleResponse(
    val couple: CoupleDto
)

@Serializable
data class PartnerSummaryDto(
    val id: String,
    val nickname: String = "",
    val email: String = "",
    val avatar: String = "",
    @SerialName("avatar_key") val avatarKey: String = "",
    val birthday: String = "",
    @SerialName("birthday_lunar") val birthdayLunar: Boolean = false,
    @SerialName("is_bot") val isBot: Boolean = false,
    @SerialName("is_pro") val isPro: Boolean = false,
    @SerialName("badge_text") val badgeText: String = "",
    @SerialName("equipped_badge") val equippedBadge: String = "",
    @SerialName("pro_badge_style") val proBadgeStyle: String = ""
)

@Serializable
data class UpdateProfileRequest(
    val nickname: String,
    val birthday: String,
    @SerialName("birthday_lunar") val birthdayLunar: Boolean,
    @SerialName("equipped_badge") val equippedBadge: String? = null,
    @SerialName("pro_badge_style") val proBadgeStyle: String? = null
)

@Serializable
data class InviteResponse(
    @SerialName("couple_id") val coupleId: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("invite_expires") val inviteExpires: String
)

@Serializable
data class JoinCoupleRequest(
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("start_date") val startDate: String = ""
)

@Serializable
data class PairBotRequest(
    val nickname: String = "",
    @SerialName("avatar_key") val avatarKey: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("bot_email") val botEmail: String = ""
)

@Serializable
data class UpdateBotRequest(
    val nickname: String? = null,
    @SerialName("avatar_key") val avatarKey: String? = null
)

@Serializable
data class UpdateBotResponse(
    val partner: PartnerSummaryDto
)

@Serializable
data class CoupleMeResponse(
    val paired: Boolean = false,
    val restored: Boolean = false,
    val couple: CoupleDto? = null,
    val partner: PartnerSummaryDto? = null,
    @SerialName("self_is_pro") val selfIsPro: Boolean? = null,
    @SerialName("self_badge_text") val selfBadgeText: String? = null,
    @SerialName("self_equipped_badge") val selfEquippedBadge: String? = null,
    @SerialName("self_pro_badge_style") val selfProBadgeStyle: String? = null,
    @SerialName("self_created") val selfCreated: String? = null,
    @SerialName("trial_notice_enabled") val trialNoticeEnabled: Boolean? = null
)

@Serializable
data class UnbindCoupleResponse(
    val ok: Boolean = true
)

@Serializable
data class PocketBaseErrorResponse(
    val code: Int = 0,
    val message: String = ""
)
