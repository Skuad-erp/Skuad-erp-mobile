package com.webapp.skuad.ui.scan.arrival

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import com.webapp.skuad.ui.component.QuantityStepper
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// 부품 하나의 도착 수량 입력. 여러 발주에 든 부품은 합계로 받음
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrivalQuantitySheet(
    sku: String,
    orders: List<ArrivalOrder>, // 이 부품이 든 발주를 포함한 전체
    totals: Map<String, Int>,
    onRecord: (quantity: Int) -> Unit,
    onClose: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
        dragHandle = null,
    ) {
        ArrivalQuantitySheetContent(sku, orders, totals, onRecord)
    }
}

@Composable
private fun ArrivalQuantitySheetContent(
    sku: String,
    orders: List<ArrivalOrder>,
    totals: Map<String, Int>,
    onRecord: (quantity: Int) -> Unit,
) {
    val holding = orders.filter { order -> order.lines.any { it.sku == sku } }.sortedBy { it.shippedDate }
    val lines = holding.flatMap { it.lines }.filter { it.sku == sku }
    val name = lines.firstOrNull()?.name.orEmpty()
    val shipped = lines.sumOf { it.quantity }
    val recorded = totals[sku] // 있으면 수량 수정
    var quantity by rememberSaveable(sku) { mutableIntStateOf(recorded ?: shipped) }
    val over = quantity > shipped
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .verticalScroll(rememberScrollState()) // 키보드가 올라와도 버튼까지 내려갈 수 있게
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(name, style = SkuadTypography.Heading, modifier = Modifier.semantics { heading() })
        Text(
            text = when {
                holding.size > 1 -> stringResource(R.string.scan_in_in_orders, sku, holding.size)
                recorded != null -> listOfNotNull(sku, holding.firstOrNull()?.orderNo).joinToString()
                else -> sku
            },
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
        )
        QuantityStepper(
            value = quantity,
            onValueChange = { quantity = it },
            label = stringResource(R.string.scan_in_arrived_quantity),
            note = if (recorded == null) {
                stringResource(R.string.scan_in_shipped_note, shipped)
            } else {
                stringResource(R.string.scan_in_recorded_note, recorded)
            },
            error = if (over) stringResource(R.string.scan_in_over_error, shipped) else null,
            max = shipped,
        )
        // 여러 발주에 든 부품은 어디에 몇 개 들어가는지 미리 보여줌
        if (holding.size > 1) {
            val allocation = allocate(orders, totals + (sku to quantity))
            holding.forEach { order ->
                Row {
                    Text(
                        text = stringResource(
                            R.string.scan_in_split_order,
                            order.orderNo,
                            order.shippedDate.format(ShippedDateFormat),
                        ),
                        style = SkuadTypography.Caption,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.scan_in_split_quantity, allocation[order.orderNo]?.get(sku) ?: 0),
                        style = SkuadTypography.BodyStrong,
                    )
                }
            }
            Text(
                text = stringResource(R.string.scan_in_split_note),
                style = SkuadTypography.Small,
                color = SkuadTheme.colors.textSecondary,
            )
        }
        recorded?.let {
            Text(
                text = stringResource(R.string.scan_in_edit_note, it),
                style = SkuadTypography.Small,
                color = SkuadTheme.colors.textSecondary,
            )
        }
        Text(
            text = stringResource(R.string.scan_in_arrived_helper),
            style = SkuadTypography.Small,
            color = SkuadTheme.colors.textSecondary,
        )
        SkuadButton(
            text = stringResource(if (recorded == null) R.string.scan_in_record else R.string.scan_in_edit),
            onClick = { onRecord(quantity) },
            enabled = !over, // 파손 · 미도착은 0으로 기록
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val ShippedDateFormat = DateTimeFormatter.ofPattern("MM-dd")

private val PreviewOrders = listOf(
    ArrivalOrder("SO-2026-0002", LocalDate.of(2026, 11, 14), listOf(ArrivalLine(1, "FLT-OIL-01", "오일필터", 6))),
    ArrivalOrder("SO-2026-0003", LocalDate.of(2026, 11, 15), listOf(ArrivalLine(1, "FLT-OIL-01", "오일필터", 20))),
)

@Preview(name = "처음 입력 · 두 발주", showBackground = true)
@Composable
private fun ArrivalQuantitySheetPreview() {
    SkuadTheme {
        ArrivalQuantitySheetContent("FLT-OIL-01", PreviewOrders, totals = emptyMap(), onRecord = {})
    }
}

@Preview(name = "수량 수정", showBackground = true)
@Composable
private fun ArrivalQuantityEditPreview() {
    SkuadTheme {
        ArrivalQuantitySheetContent("FLT-OIL-01", PreviewOrders, totals = mapOf("FLT-OIL-01" to 4), onRecord = {})
    }
}
