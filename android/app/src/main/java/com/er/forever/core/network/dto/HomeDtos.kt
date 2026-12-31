package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PbListResponse<T>(
    val page: Int = 1,
    val perPage: Int = 30,
    val totalItems: Int = 0,
    val items: List<T> = emptyList()
)

@Serializable
data class UpdateStartDateRequest(
    @SerialName("start_date") val startDate: String
)

@Serializable
data class UpdateStartDateResponse(
    val couple: CoupleDto
)

@Serializable
data class AnniversaryDto(
    val id: String,
    val couple: String = "",
    val title: String = "",
    val date: String = "",
    @SerialName("is_lunar") val isLunar: Boolean = false,
    val yearly: Boolean = true,
    @SerialName("count_mode") val countMode: String = "countdown",
    @SerialName("is_milestone") val isMilestone: Boolean = false,
    val pinned: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0
)

@Serializable
data class SaveAnniversaryRequest(
    val couple: String,
    val title: String,
    val date: String,
    @SerialName("is_lunar") val isLunar: Boolean,
    val yearly: Boolean,
    @SerialName("count_mode") val countMode: String = "countdown",
    @SerialName("is_milestone") val isMilestone: Boolean = false,
    val pinned: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0
)

@Serializable
data class UpdateAnniversaryOrderRequest(
    @SerialName("sort_order") val sortOrder: Int
)

@Serializable
data class MoodDto(
    val id: String,
    val couple: String = "",
    val user: String = "",
    val date: String = "",
    val mood: String = "",
    val note: String = ""
)

@Serializable
data class UpsertMoodRequest(
    val couple: String,
    val user: String,
    val date: String,
    val mood: String,
    val note: String
)

@Serializable
data class AnnouncementDto(
    val id: String,
    val title: String = "",
    val content: String = "",
    val image: String = "",
    val images: List<String>? = emptyList(),
    @SerialName("image_url") val imageUrl: String = "",
    val published: Boolean = false,
    val pinned: Boolean = false,
    val created: String = "",
    val updated: String = ""
)
