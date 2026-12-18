package com.webapp.skuad.ui.scan.arrival

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.LocalDate

// 카메라 아래 발주별 확인 목록. 줄을 누르면 그 부품의 수량 입력
@Composable
fun ArrivalChecklist(
    orders: List<ArrivalOrder>,
    totals: Map<String, Int>,
    onLineClick: (sku: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allocation = allocate(orders, totals)

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        if (orders.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.scan_in_empty),
                    style = SkuadTypography.Body,
                    color = SkuadTheme.colors.textSecondary,
                    modifier = Modifier.padding(Spacing.md),
                )
            }
        }
        orders.forEach { order ->
            val arrived = allocation[order.orderNo].orEmpty()
            item(key = order.orderNo) {
                Text(
                    text = stringResource(
                        R.string.scan_in_order_progress,
                        order.orderNo,
                        order.lines.count { it.sku in arrived },
                        order.lines.size,
                    ),
                    style = SkuadTypography.BodyStrong,
                    color = SkuadTheme.colors.primary,
                    modifier = Modifier
                        .padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.xs)
                        .semantics { heading() },
                )
                LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
            }
            items(order.lines, key = { "${order.orderNo}/${it.sku}" }) { line ->
                val quantity = arrived[line.sku]
                ItemRow(
                    title = line.name,
                    subtitle = line.sku,
                    trailingValue = "${quantity ?: "-"} / ${line.quantity}",
                    onClick = { onLineClick(line.sku) },
                )
                LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ArrivalChecklistPreview() {
    SkuadTheme {
        ArrivalChecklist(
            orders = listOf(
                ArrivalOrder(
                    "SO-2026-0003",
                    LocalDate.of(2026, 12, 1),
                    listOf(ArrivalLine(1, "FLT-OIL-01", "오일필터", 20), ArrivalLine(2, "FLT-AIR-01", "에어필터", 10)),
                ),
            ),
            totals = mapOf("FLT-OIL-01" to 20),
            onLineClick = {},
        )
    }
}
