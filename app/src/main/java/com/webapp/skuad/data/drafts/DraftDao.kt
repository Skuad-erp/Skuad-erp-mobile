package com.webapp.skuad.data.drafts

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.webapp.skuad.data.drafts.model.UsageDraft
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftDao {

    // 계정이 바뀌거나 로그아웃하면 전부 지우므로 항상 지금 계정의 것만 있음
    @Query("SELECT * FROM usage_drafts ORDER BY createdAt DESC")
    fun observe(): Flow<List<UsageDraft>>

    @Query("SELECT * FROM usage_drafts WHERE id = :id")
    suspend fun get(id: String): UsageDraft?

    @Upsert
    suspend fun upsert(draft: UsageDraft)

    @Query("DELETE FROM usage_drafts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM usage_drafts")
    suspend fun deleteAll()
}