package com.webapp.skuad.data.drafts.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.webapp.skuad.ui.scan.usage.UsageReason

// 연결되지 않은 상태에서 기록해 둔 항목. 확정·등록은 연결된 뒤 직원이 직접 함
sealed interface Draft {
    val id: String
    val createdAt: Long
}

data class ArrivalDraft(
    override val id: String,
    override val createdAt: Long,
    val orderNo: String,
    val total: Int, // 발주 품목 수
    val recorded: Int, // 그중 수량을 기록한 품목 수
) : Draft

@Entity(tableName = "usage_drafts")
data class UsageDraft(
    @PrimaryKey override val id: String,
    override val createdAt: Long, // 저장한 시각(epoch ms)
    val requestId: String, // 서버 중복 출고 방지용 UUID. 다시 보낼 때 같은 값
    val sku: String,
    val name: String,
    val quantity: Int,
    val reason: UsageReason,
    val memo: String? = null,
) : Draft