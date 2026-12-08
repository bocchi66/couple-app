package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PinDto(
    val id: String,
    val couple: String = "",
    val author: String = "",
    val category: String = "food",
    @SerialName("poi_id") val poiId: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val adcode: String = "",
    @SerialName("city_code") val cityCode: String = "",
    val city: String = "",
    val rating: Int = 5,
    val review: String = "",
    val images: List<String>? = emptyList(),
    @SerialName("visited_at") val visitedAt: String = "",
    val created: String = ""
)

@Serializable
data class SavePinRequest(
    val couple: String,
    val author: String,
    val category: String,
    @SerialName("poi_id") val poiId: String = "",
    val name: String,
    val address: String = "",
    val lat: Double,
    val lng: Double,
    val adcode: String = "",
    @SerialName("city_code") val cityCode: String = "",
    val city: String = "",
    val rating: Int = 5,
    val review: String = "",
    val images: List<String> = emptyList(),
    @SerialName("visited_at") val visitedAt: String = ""
)

@Serializable
data class UserLocationDto(
    val id: String = "",
    val couple: String = "",
    val user: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val city: String = "",
    val address: String = "",
    val sharing: Boolean = true,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class ReportLocationRequest(
    val lat: Double? = null,
    val lng: Double? = null,
    val city: String = "",
    val address: String = "",
    val sharing: Boolean = true
)
