package com.webapp.skuad.data.cache

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// 서버 응답을 JSON 그대로 저장해 두는 캐시. 연결이 안 될 때 마지막 값을 보여주려고 씀
@Entity(tableName = "cache")
data class CacheEntry(
    @PrimaryKey val cacheKey: String,
    val json: String,
    val savedAt: Long, // epoch ms
)

@Dao
interface CacheDao {

    @Query("SELECT * FROM cache WHERE cacheKey = :key")
    fun observe(key: String): Flow<CacheEntry?>

    @Query("SELECT * FROM cache WHERE cacheKey = :key")
    suspend fun get(key: String): CacheEntry?

    @Upsert
    suspend fun upsert(entry: CacheEntry)

    @Query("DELETE FROM cache WHERE cacheKey = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM cache")
    suspend fun deleteAll()
}
