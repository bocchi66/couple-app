package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diaries")
data class DiaryEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val author: String,
    val content: String,
    val mood: String,
    val weather: String,
    val imagesJson: String,
    val visibility: String,
    val diaryDate: String,
    val pin: String = "",
    val pinned: Boolean = false,
    val voiceUrl: String = "",
    val voiceDuration: Int = 0,
    val created: String
)
