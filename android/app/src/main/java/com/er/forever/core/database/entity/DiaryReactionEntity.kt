package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_reactions")
data class DiaryReactionEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val diary: String,
    val user: String,
    val emoji: String
)
