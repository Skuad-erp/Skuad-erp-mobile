package com.webapp.skuad.data.drafts

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.webapp.skuad.data.drafts.model.UsageDraft

@Database(entities = [UsageDraft::class], version = 1)
@TypeConverters(DraftConverters::class)
abstract class SkuadDatabase : RoomDatabase() {
    abstract fun draftDao(): DraftDao
}