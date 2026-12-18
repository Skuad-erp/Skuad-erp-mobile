package com.webapp.skuad.data.drafts

import com.webapp.skuad.data.drafts.model.Draft
import com.webapp.skuad.data.drafts.model.UsageDraft
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

// shortcut: 도착 확인 임시 저장은 아직 목록에 없음, 캐시(#61) 작업 때 연결
@Singleton
class DraftStore @Inject constructor(private val dao: DraftDao) {
    val drafts: Flow<List<Draft>> = dao.observe()

    suspend fun save(draft: UsageDraft) = dao.upsert(draft)

    suspend fun get(id: String) = dao.get(id)

    suspend fun delete(id: String) = dao.delete(id)
}
