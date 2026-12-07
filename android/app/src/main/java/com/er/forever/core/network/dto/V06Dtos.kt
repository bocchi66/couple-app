package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterPushRequest(
    @SerialName("registration_id") val registrationId: String,
    val brand: String = "",
    val enabled: Boolean = true
)

@Serializable
data class RegisterPushResponse(
    val ok: Boolean = false,
    val id: String = "",
    @SerialName("registration_id") val registrationId: String = "",
    val enabled: Boolean = true
)

@Serializable
data class TestPushResponse(
    val ok: Boolean = false,
    val detail: String = ""
)

@Serializable
data class AppVersionDto(
    val id: String = "",
    @SerialName("version_code") val versionCode: Int = 0,
    @SerialName("version_name") val versionName: String = "",
    @SerialName("apk_url") val apkUrl: String = "",
    val changelog: String = "",
    val force: Boolean = false,
    val created: String = ""
)

@Serializable
data class ActivityItemDto(
    val id: String = "",
    val type: String = "",
    val title: String = "",
    val summary: String = "",
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("target_tab") val targetTab: String = "home",
    val created: String = ""
)

@Serializable
data class RecentActivityResponse(
    val items: List<ActivityItemDto> = emptyList()
)
