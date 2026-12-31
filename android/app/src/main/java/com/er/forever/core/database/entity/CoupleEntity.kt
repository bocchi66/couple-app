package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "couples")
data class CoupleEntity(
    @PrimaryKey val id: String,
    val userA: String,
    val userB: String,
    val startDate: String,
    val inviteCode: String,
    val inviteExpires: String,
    val paired: Boolean,
    val homeTitle: String = "",
    val isBotPartner: Boolean = false,
    val customMoodsJson: String = "",
    val diaryMoodTagsJson: String = "",
    val diaryWeatherTagsJson: String = "",
    val bucketCategoriesJson: String = ""
)
