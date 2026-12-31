package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.er.forever.core.database.entity.BucketItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BucketDao {

    @Query("SELECT * FROM bucket_items ORDER BY done ASC, doneAt DESC, created DESC")
    fun observeBucketItems(): Flow<List<BucketItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<BucketItemEntity>)

    @Query("DELETE FROM bucket_items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("DELETE FROM bucket_items")
    suspend fun clearItems()

    @Transaction
    suspend fun replaceAll(items: List<BucketItemEntity>) {
        clearItems()
        if (items.isNotEmpty()) {
            insertItems(items)
        }
    }
}
