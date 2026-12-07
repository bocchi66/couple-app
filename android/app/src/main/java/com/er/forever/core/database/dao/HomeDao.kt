package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.er.forever.core.database.entity.AnniversaryEntity
import com.er.forever.core.database.entity.MoodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeDao {

    @Query("SELECT * FROM anniversaries ORDER BY pinned DESC, sortOrder ASC, date ASC")
    fun observeAnniversaries(): Flow<List<AnniversaryEntity>>

    @Query("UPDATE anniversaries SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateAnniversarySortOrder(id: String, sortOrder: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnniversaries(items: List<AnniversaryEntity>)

    @Query("DELETE FROM anniversaries")
    suspend fun clearAnniversaries()

    @Transaction
    suspend fun replaceAnniversaries(items: List<AnniversaryEntity>) {
        clearAnniversaries()
        if (items.isNotEmpty()) {
            insertAnniversaries(items)
        }
    }

    @Query("DELETE FROM anniversaries WHERE id = :id")
    suspend fun deleteAnniversaryById(id: String)

    @Query("SELECT * FROM moods WHERE date = :date")
    fun observeMoodsByDate(date: String): Flow<List<MoodEntity>>

    @Query("SELECT * FROM moods ORDER BY date DESC")
    fun observeAllMoods(): Flow<List<MoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMoods(items: List<MoodEntity>)

    @Query("DELETE FROM moods")
    suspend fun clearMoods()
}
