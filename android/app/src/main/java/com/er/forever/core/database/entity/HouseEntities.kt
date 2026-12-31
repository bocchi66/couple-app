package com.er.forever.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chore_templates")
data class ChoreTemplateEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val name: String,
    val icon: String,
    val points: Int
)

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val title: String,
    val assignee: String,
    val due: String,
    val endTime: String = "",
    val done: Boolean,
    val doneBy: String,
    val choreTemplate: String,
    val created: String
)

@Entity(tableName = "chore_logs")
data class ChoreLogEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val user: String,
    val template: String,
    val templateName: String,
    val points: Int,
    val photo: String,
    val note: String,
    val status: String,
    val bonus: Int,
    val confirmedBy: String,
    val created: String
)

@Entity(tableName = "points_ledger")
data class PointsLedgerEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val user: String,
    val delta: Int,
    val reason: String,
    val refType: String,
    val refId: String,
    val created: String
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val name: String,
    val icon: String,
    val cost: Int,
    val performer: String,
    val validDays: Int,
    val active: Boolean
)

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey val id: String,
    val couple: String,
    val owner: String,
    val performer: String,
    val reward: String,
    val rewardName: String,
    val rewardIcon: String,
    val cost: Int,
    val status: String,
    val expiresAt: String,
    val useNote: String = "",
    val replyNote: String = "",
    val fulfilledAt: String = "",
    val created: String
)
