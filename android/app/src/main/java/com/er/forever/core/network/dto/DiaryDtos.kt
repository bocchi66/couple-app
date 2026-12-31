package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UploadSignRequest(
    val ext: String = "jpg"
)

@Serializable
data class UploadSignResponse(
    val key: String,
    @SerialName("upload_url") val uploadUrl: String,
    @SerialName("public_url") val publicUrl: String,
    @SerialName("content_type") val contentType: String = "image/jpeg"
)

@Serializable
data class DiaryDto(
    val id: String,
    val couple: String = "",
    val author: String = "",
    val content: String = "",
    val mood: String = "",
    val weather: String = "",
    val images: List<String>? = emptyList(),
    val visibility: String = "couple",
    @SerialName("diary_date") val diaryDate: String = "",
    val pin: String = "",
    val pinned: Boolean = false,
    @SerialName("voice_url") val voiceUrl: String = "",
    @SerialName("voice_duration") val voiceDuration: Int = 0,
    val created: String = "",
    val updated: String = ""
)

@Serializable
data class CreateDiaryRequest(
    val couple: String,
    val author: String,
    val content: String,
    val mood: String,
    val weather: String,
    val images: List<String>,
    val visibility: String,
    @SerialName("diary_date") val diaryDate: String,
    val pin: String = "",
    val pinned: Boolean = false,
    @SerialName("voice_url") val voiceUrl: String = "",
    @SerialName("voice_duration") val voiceDuration: Int = 0
)

@Serializable
data class UpdateDiaryRequest(
    val content: String,
    val mood: String,
    val weather: String,
    val images: List<String>,
    val visibility: String,
    @SerialName("diary_date") val diaryDate: String,
    val pin: String = "",
    val pinned: Boolean = false,
    @SerialName("voice_url") val voiceUrl: String = "",
    @SerialName("voice_duration") val voiceDuration: Int = 0
)

@Serializable
data class DiaryCommentDto(
    val id: String,
    val couple: String = "",
    val diary: String = "",
    val author: String = "",
    val content: String = "",
    val images: List<String>? = emptyList(),
    @SerialName("reply_to_name") val replyToName: String = "",
    val created: String = ""
)

@Serializable
data class CreateDiaryCommentRequest(
    val couple: String,
    val diary: String,
    val author: String,
    val content: String,
    val images: List<String> = emptyList(),
    @SerialName("reply_to_name") val replyToName: String = ""
)

@Serializable
data class DiaryReactionDto(
    val id: String,
    val couple: String = "",
    val diary: String = "",
    val user: String = "",
    val emoji: String = "",
    val created: String = ""
)

@Serializable
data class CreateDiaryReactionRequest(
    val couple: String,
    val diary: String,
    val user: String,
    val emoji: String
)
