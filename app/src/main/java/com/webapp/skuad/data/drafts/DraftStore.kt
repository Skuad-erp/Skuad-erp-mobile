package com.webapp.skuad.data.drafts

import com.webapp.skuad.ui.scan.usage.UsageReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

// 연결되지 않은 상태에서 기록해 둔 항목. 확정·등록은 연결된 뒤 직원이 직접 함
sealed interface Draft {
    val id: String
    val time: String
}

data class ArrivalDraft(
    override val id: String,
    override val time: String,
    val orderNo: String,
    val total: Int, // 발주 품목 수
    val recorded: Int, // 그중 수량을 기록한 품목 수
) : Draft

data class UsageDraft(
    override val id: String,
    override val time: String,
    val sku: String,
    val name: String,
    val quantity: Int,
    val reason: UsageReason,
) : Draft

@Singleton
class DraftStore @Inject constructor() {
    // shortcut: 샘플 값을 메모리에 둠, 오프라인 저장(Room) 작업 때 저장소 조회로 교체
    private val _drafts = MutableStateFlow(
        listOf(
            ArrivalDraft("arrival-SO-2026-0002", "11:20", "SO-2026-0002", total = 3, recorded = 2),
            ArrivalDraft("arrival-SO-2026-0003", "11:20", "SO-2026-0003", total = 3, recorded = 2),
            UsageDraft("usage-1", "10:42", "BRK-PAD-F-01", "브레이크 패드 (앞)", 2, UsageReason.Repair),
        ),
    )
    val drafts: StateFlow<List<Draft>> = _drafts.asStateFlow()

    fun delete(id: String) = _drafts.update { list -> list.filterNot { it.id == id } }
}
