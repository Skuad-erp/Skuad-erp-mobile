package com.webapp.skuad.ui.scan.arrival

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import com.webapp.skuad.domain.arrival.isConfirmable
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.theme.SkuadTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

// 도착 확정: (다 안 센 발주가 있으면 먼저 물어보고) 발주마다 확정 시트를 차례로 띄움
// onConfirm은 성공하면 null, 실패하면 안내 문구를 돌려줌. 성공해야 다음 발주로 넘어감
// 끝나거나 닫으면 확정한 발주번호를 onFinished로 알려줌
@Composable
fun ArrivalConfirmFlow(
    orders: List<ArrivalOrder>,
    totals: Map<String, Int>,
    onConfirm: suspend (order: ArrivalOrder, arrived: Map<String, Int>, input: ArrivalConfirmInput) -> String?,
    onFinished: (confirmed: List<String>, saved: List<String>) -> Unit,
) {
    // 확정할 때마다 기록이 줄어드므로, 시작할 때의 배분을 그대로 씀
    val start = remember {
        val allocation = allocate(orders, totals)
        orders.sortedBy { it.shippedDate }.map { it to allocation[it.orderNo].orEmpty() }
    }
    val (queue, waiting) = remember { start.partition { (order, arrived) -> order.isConfirmable(arrived, totals) } }
    var asking by remember { mutableStateOf(waiting.isNotEmpty()) }
    var index by remember { mutableStateOf(0) }
    var submitting by remember { mutableStateOf(false) } // 서버에 확정 요청 중
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun finish(count: Int) = onFinished(
        queue.take(count).map { it.first.orderNo },
        (queue.drop(count) + waiting).map { it.first.orderNo },
    )

    val current = queue.getOrNull(index) ?: return
    if (asking) {
        SkuadDialog(
            title = stringResource(R.string.scan_in_partial_title, queue.joinToString { it.first.orderNo }),
            message = stringResource(R.string.scan_in_partial_message, waiting.joinToString { it.first.orderNo }),
            type = DialogType.Confirm,
            dismissText = stringResource(R.string.scan_in_partial_back),
            onConfirm = { asking = false },
            onDismiss = { finish(0) },
        )
    } else {
        ArrivalConfirmSheet(
            order = current.first,
            arrived = current.second,
            several = queue.size > 1,
            submitting = submitting,
            error = error,
            onConfirm = { input ->
                if (!submitting) {
                    submitting = true
                    error = null
                    scope.launch {
                        val failure = onConfirm(current.first, current.second, input)
                        submitting = false
                        if (failure == null) {
                            index++
                            if (index == queue.size) finish(queue.size)
                        } else {
                            error = failure
                        }
                    }
                }
            },
            // 요청 중에 닫으면 확정됐는지 알 수 없으므로 닫지 않음
            onClose = { if (!submitting) finish(index) },
        )
    }
}

// 한 발주만 다 세어서 먼저 물어보는 상태
@Preview(showBackground = true)
@Composable
private fun ArrivalConfirmFlowPreview() {
    val oil = ArrivalLine(1, "FLT-OIL-01", "오일필터", 10)
    val air = ArrivalLine(2, "FLT-AIR-01", "에어필터", 5)
    SkuadTheme {
        ArrivalConfirmFlow(
            orders = listOf(
                ArrivalOrder("SO-2026-0002", LocalDate.of(2026, 11, 14), listOf(oil)),
                ArrivalOrder("SO-2026-0003", LocalDate.of(2026, 11, 15), listOf(air)),
            ),
            totals = mapOf(oil.sku to 10),
            onConfirm = { _, _, _ -> null },
            onFinished = { _, _ -> },
        )
    }
}
