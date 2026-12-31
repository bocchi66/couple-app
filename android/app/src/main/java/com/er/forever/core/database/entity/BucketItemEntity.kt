package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bucket_items")
data class BucketItemEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val title: String,
    val description: String = "",
    val category: String = "romance",
    val icon: String = "💕",
    val done: Boolean = false,
    val doneAt: String = "",
    val doneNote: String = "",
    val doneBy: String = "",
    val imagesJson: String = "[]",
    val createdBy: String = "",
    val created: String = "",
    val updated: String = ""
)
