package com.webapp.skuad.data.drafts

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.webapp.skuad.data.cache.CacheDao
import com.webapp.skuad.data.cache.CacheEntry
import com.webapp.skuad.data.drafts.model.UsageDraft

@Database(entities = [UsageDraft::class, CacheEntry::class], version = 1)
@TypeConverters(DraftConverters::class)
abstract class SkuadDatabase : RoomDatabase() {
    abstract fun draftDao(): DraftDao
    abstract fun cacheDao(): CacheDao
}