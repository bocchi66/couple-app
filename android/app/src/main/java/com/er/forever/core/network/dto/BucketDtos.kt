package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BucketItemDto(
    val id: String,
    val couple: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "romance",
    val icon: String = "💕",
    val done: Boolean = false,
    @SerialName("done_at") val doneAt: String = "",
    @SerialName("done_note") val doneNote: String = "",
    @SerialName("done_by") val doneBy: String = "",
    val images: List<String>? = emptyList(),
    @SerialName("created_by") val createdBy: String = "",
    val created: String = "",
    val updated: String = ""
)

@Serializable
data class CreateBucketItemRequest(
    val couple: String,
    val title: String,
    val description: String = "",
    val category: String = "romance",
    val icon: String = "💕",
    val done: Boolean = false,
    val images: List<String> = emptyList(),
    @SerialName("created_by") val createdBy: String = ""
)

@Serializable
data class UpdateBucketItemRequest(
    val title: String,
    val description: String = "",
    val category: String = "romance",
    val icon: String = "💕"
)

@Serializable
data class CompleteBucketItemRequest(
    val done: Boolean,
    @SerialName("done_at") val doneAt: String = "",
    @SerialName("done_note") val doneNote: String = "",
    @SerialName("done_by") val doneBy: String = "",
    val images: List<String> = emptyList()
)
