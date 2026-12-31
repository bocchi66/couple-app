package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val nickname: String,
    val avatar: String = "",
    val avatarKey: String = "",
    val birthday: String = "",
    val birthdayLunar: Boolean = false,
    val isBot: Boolean = false,
    val isPro: Boolean = false,
    val badgeText: String = "",
    val equippedBadge: String = "",
    val proBadgeStyle: String = "",
    val created: String = "",
    val isSelf: Boolean
)
