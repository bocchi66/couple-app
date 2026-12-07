package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "moods")
data class MoodEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val user: String,
    val date: String,
    val mood: String,
    val note: String
)
