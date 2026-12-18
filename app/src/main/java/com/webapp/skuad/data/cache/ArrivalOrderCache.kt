package com.webapp.skuad.data.cache

import com.webapp.skuad.domain.arrival.ArrivalOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private const val Key = "arrival_orders"

// 도착 확인에 쓰는 출고된 발주의 마지막 서버 목록. 연결이 안 돼도 스캔 · 임시 저장 목록을 만들려고 둠
@Singleton
class ArrivalOrderCache @Inject constructor(private val dao: CacheDao) {

    val orders: Flow<List<ArrivalOrder>> = dao.observe(Key).map { decode(it) ?: emptyList() }

    suspend fun save(orders: List<ArrivalOrder>) =
        dao.upsert(CacheEntry(Key, Json.encodeToString(orders), System.currentTimeMillis()))

    // 저장한 적이 없거나 읽을 수 없으면 null
    suspend fun load(): List<ArrivalOrder>? = decode(dao.get(Key))

    // 확정한 발주는 목록에서 뺌
    suspend fun remove(orderNo: String) {
        val rest = load()?.filterNot { it.orderNo == orderNo } ?: return
        save(rest)
    }

    private fun decode(entry: CacheEntry?): List<ArrivalOrder>? =
        entry?.let { runCatching { Json.decodeFromString<List<ArrivalOrder>>(it.json) }.getOrNull() }
}
