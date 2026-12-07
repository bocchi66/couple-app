package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.er.forever.core.database.entity.PinEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PinDao {

    @Query("SELECT * FROM pins ORDER BY visitedAt DESC, created DESC")
    fun observePins(): Flow<List<PinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPins(items: List<PinEntity>)

    @Query("DELETE FROM pins WHERE id = :id")
    suspend fun deletePinById(id: String)

    @Query("DELETE FROM pins")
    suspend fun clearPins()

    @Transaction
    suspend fun replaceAll(items: List<PinEntity>) {
        clearPins()
        if (items.isNotEmpty()) {
            insertPins(items)
        }
    }
}
