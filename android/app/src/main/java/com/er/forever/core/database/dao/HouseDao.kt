package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.ChoreTemplateEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.PointsLedgerEntity
import com.er.forever.core.database.entity.RewardEntity
import com.er.forever.core.database.entity.TodoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseDao {

    @Query("SELECT * FROM todos ORDER BY done ASC, created DESC")
    fun observeTodos(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM chore_templates ORDER BY points ASC")
    fun observeChoreTemplates(): Flow<List<ChoreTemplateEntity>>

    @Query("SELECT * FROM chore_logs ORDER BY created DESC")
    fun observeChoreLogs(): Flow<List<ChoreLogEntity>>

    @Query("SELECT * FROM points_ledger ORDER BY created DESC")
    fun observePointsLedger(): Flow<List<PointsLedgerEntity>>

    @Query("SELECT * FROM rewards WHERE active = 1 ORDER BY cost ASC")
    fun observeRewards(): Flow<List<RewardEntity>>

    @Query("SELECT * FROM coupons ORDER BY created DESC")
    fun observeCoupons(): Flow<List<CouponEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTodos(items: List<TodoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChoreTemplates(items: List<ChoreTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChoreLogs(items: List<ChoreLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPointsLedger(items: List<PointsLedgerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewards(items: List<RewardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoupons(items: List<CouponEntity>)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteTodoById(id: String)

    @Query("DELETE FROM chore_logs WHERE id = :id")
    suspend fun deleteChoreLogById(id: String)

    @Query("DELETE FROM chore_templates WHERE id = :id")
    suspend fun deleteChoreTemplateById(id: String)

    @Query("DELETE FROM rewards WHERE id = :id")
    suspend fun deleteRewardById(id: String)

    @Query("DELETE FROM todos")
    suspend fun clearTodos()

    @Query("DELETE FROM chore_templates")
    suspend fun clearChoreTemplates()

    @Query("DELETE FROM chore_logs")
    suspend fun clearChoreLogs()

    @Query("DELETE FROM points_ledger")
    suspend fun clearPointsLedger()

    @Query("DELETE FROM rewards")
    suspend fun clearRewards()

    @Query("DELETE FROM coupons")
    suspend fun clearCoupons()

    @Transaction
    suspend fun clearAll() {
        clearTodos()
        clearChoreTemplates()
        clearChoreLogs()
        clearPointsLedger()
        clearRewards()
        clearCoupons()
    }

    @Transaction
    suspend fun replaceAll(
        todos: List<TodoEntity>,
        templates: List<ChoreTemplateEntity>,
        logs: List<ChoreLogEntity>,
        ledger: List<PointsLedgerEntity>,
        rewards: List<RewardEntity>,
        coupons: List<CouponEntity>
    ) {
        clearAll()
        if (todos.isNotEmpty()) insertTodos(todos)
        if (templates.isNotEmpty()) insertChoreTemplates(templates)
        if (logs.isNotEmpty()) insertChoreLogs(logs)
        if (ledger.isNotEmpty()) insertPointsLedger(ledger)
        if (rewards.isNotEmpty()) insertRewards(rewards)
        if (coupons.isNotEmpty()) insertCoupons(coupons)
    }
}
