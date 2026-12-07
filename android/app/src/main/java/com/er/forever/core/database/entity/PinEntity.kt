package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pins")
data class PinEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val author: String,
    val category: String,
    val poiId: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val adcode: String,
    val cityCode: String,
    val city: String,
    val rating: Int,
    val review: String,
    val imagesJson: String,
    val visitedAt: String,
    val created: String
)
