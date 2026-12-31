package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_comments")
data class DiaryCommentEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val diary: String,
    val author: String,
    val content: String,
    val imagesJson: String = "[]",
    val replyToName: String = "",
    val created: String
)
