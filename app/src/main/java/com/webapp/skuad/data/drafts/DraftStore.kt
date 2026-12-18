package com.webapp.skuad.data.drafts

import com.webapp.skuad.data.cache.ArrivalOrderCache
import com.webapp.skuad.data.drafts.model.ArrivalDraft
import com.webapp.skuad.data.drafts.model.Draft
import com.webapp.skuad.data.drafts.model.UsageDraft
import com.webapp.skuad.data.scan.ArrivalScanStorage
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DraftStore @Inject constructor(
    private val dao: DraftDao,
    private val arrivalStorage: ArrivalScanStorage,
    private val arrivalCache: ArrivalOrderCache,
) {
    // 현장 사용은 Room, 도착 확인은 센 수량(DataStore)을 마지막으로 받은 출고 발주 목록에 나눈 것
    val drafts: Flow<List<Draft>> = combine(
        dao.observe(),
        arrivalStorage.totals,
        arrivalStorage.savedAtFlow,
        arrivalCache.orders,
    ) { usages, totals, savedAt, orders ->
        arrivalDrafts(orders, totals, savedAt ?: 0L) + usages
    }

    suspend fun save(draft: UsageDraft) = dao.upsert(draft)

    suspend fun get(id: String) = dao.get(id)

    suspend fun delete(id: String) = dao.delete(id)

    // shortcut: 센 수량은 부품 기준이라 같은 부품이 다른 발주에도 있으면 그 수량도 같이 지워짐
    suspend fun deleteArrival(orderNo: String) {
        val skus = arrivalCache.load()?.firstOrNull { it.orderNo == orderNo }
            ?.lines?.map { it.sku }?.toSet() ?: return
        arrivalStorage.update { it - skus }
    }
}

// 센 수량이 하나라도 있는 발주를 임시 저장 항목으로
internal fun arrivalDrafts(
    orders: List<ArrivalOrder>,
    totals: Map<String, Int>,
    savedAt: Long,
): List<ArrivalDraft> {
    val allocation = allocate(orders, totals)
    return orders.mapNotNull { order ->
        val counted = allocation[order.orderNo].orEmpty()
        if (counted.isEmpty()) {
            null
        } else {
            ArrivalDraft(
                id = "arrival-${order.orderNo}",
                createdAt = savedAt,
                orderNo = order.orderNo,
                total = order.lines.size,
                recorded = counted.size,
            )
        }
    }
}
