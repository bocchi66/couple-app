package com.er.forever.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.er.forever.core.database.dao.BucketDao
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.DiaryDao
import com.er.forever.core.database.dao.HomeDao
import com.er.forever.core.database.dao.HouseDao
import com.er.forever.core.database.dao.PinDao
import com.er.forever.core.database.entity.AnniversaryEntity
import com.er.forever.core.database.entity.BucketItemEntity
import com.er.forever.core.database.entity.ChoreLogEntity
import com.er.forever.core.database.entity.ChoreTemplateEntity
import com.er.forever.core.database.entity.CoupleEntity
import com.er.forever.core.database.entity.CouponEntity
import com.er.forever.core.database.entity.DiaryCommentEntity
import com.er.forever.core.database.entity.DiaryEntity
import com.er.forever.core.database.entity.DiaryReactionEntity
import com.er.forever.core.database.entity.MoodEntity
import com.er.forever.core.database.entity.PinEntity
import com.er.forever.core.database.entity.PointsLedgerEntity
import com.er.forever.core.database.entity.RewardEntity
import com.er.forever.core.database.entity.TodoEntity
import com.er.forever.core.database.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        CoupleEntity::class,
        AnniversaryEntity::class,
        MoodEntity::class,
        DiaryEntity::class,
        DiaryCommentEntity::class,
        DiaryReactionEntity::class,
        ChoreTemplateEntity::class,
        TodoEntity::class,
        ChoreLogEntity::class,
        PointsLedgerEntity::class,
        RewardEntity::class,
        CouponEntity::class,
        PinEntity::class,
        BucketItemEntity::class
    ],
    version = 22,
    exportSchema = false
)
abstract class ErDatabase : RoomDatabase() {
    abstract fun coupleDao(): CoupleDao
    abstract fun homeDao(): HomeDao
    abstract fun diaryDao(): DiaryDao
    abstract fun houseDao(): HouseDao
    abstract fun pinDao(): PinDao
    abstract fun bucketDao(): BucketDao
}
