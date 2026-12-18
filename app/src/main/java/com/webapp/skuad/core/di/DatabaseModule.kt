package com.webapp.skuad.core.di

import android.content.Context
import androidx.room.Room
import com.webapp.skuad.data.cache.CacheDao
import com.webapp.skuad.data.drafts.DraftDao
import com.webapp.skuad.data.drafts.SkuadDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SkuadDatabase =
        Room.databaseBuilder(context, SkuadDatabase::class.java, "skuad.db").build()

    @Provides
    fun provideDraftDao(db: SkuadDatabase): DraftDao = db.draftDao()

    @Provides
    fun provideCacheDao(db: SkuadDatabase): CacheDao = db.cacheDao()
}