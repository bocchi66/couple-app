package com.er.forever.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.er.forever.core.database.entity.DiaryCommentEntity
import com.er.forever.core.database.entity.DiaryEntity
import com.er.forever.core.database.entity.DiaryReactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    @Query("SELECT * FROM diaries ORDER BY pinned DESC, diaryDate DESC, created DESC")
    fun observeDiaries(): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary_comments ORDER BY created ASC")
    fun observeComments(): Flow<List<DiaryCommentEntity>>

    @Query("SELECT * FROM diary_reactions")
    fun observeReactions(): Flow<List<DiaryReactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiaries(items: List<DiaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(items: List<DiaryCommentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReactions(items: List<DiaryReactionEntity>)

    @Query("DELETE FROM diaries")
    suspend fun clearDiaries()

    @Query("DELETE FROM diary_comments")
    suspend fun clearComments()

    @Query("DELETE FROM diary_reactions")
    suspend fun clearReactions()

    @Query("DELETE FROM diaries WHERE id = :id")
    suspend fun deleteDiaryById(id: String)

    @Query("DELETE FROM diary_comments WHERE id = :id")
    suspend fun deleteCommentById(id: String)

    @Query("DELETE FROM diary_reactions WHERE id = :id")
    suspend fun deleteReactionById(id: String)

    @Transaction
    suspend fun replaceAll(
        diaries: List<DiaryEntity>,
        comments: List<DiaryCommentEntity>,
        reactions: List<DiaryReactionEntity>
    ) {
        clearDiaries()
        clearComments()
        clearReactions()
        if (diaries.isNotEmpty()) insertDiaries(diaries)
        if (comments.isNotEmpty()) insertComments(comments)
        if (reactions.isNotEmpty()) insertReactions(reactions)
    }
}
