package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.er.forever.core.database.entity.CoupleEntity
import com.er.forever.core.database.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoupleDao {

    @Query("SELECT * FROM couples LIMIT 1")
    fun observeCouple(): Flow<CoupleEntity?>

    @Query("SELECT * FROM users WHERE isSelf = 1 LIMIT 1")
    fun observeSelfUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE isSelf = 0 LIMIT 1")
    fun observePartnerUser(): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCouple(couple: CoupleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query("DELETE FROM couples")
    suspend fun clearCouples()

    @Query("DELETE FROM users")
    suspend fun clearUsers()
}
