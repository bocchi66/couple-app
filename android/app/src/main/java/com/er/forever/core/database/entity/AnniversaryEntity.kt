package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "anniversaries")
data class AnniversaryEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val title: String,
    val date: String,
    val isLunar: Boolean,
    val yearly: Boolean,
    val countMode: String = "countdown",
    val isMilestone: Boolean = false,
    val pinned: Boolean = false,
    val sortOrder: Int = 0
)
