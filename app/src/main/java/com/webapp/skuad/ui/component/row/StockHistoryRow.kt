package com.webapp.skuad.ui.component.row

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 시간 칸 폭을 고정해야 목록에서 내용 시작 위치가 줄마다 맞음 (피그마 값)
private val TimeWidthWithCode = 72.dp
private val TimeWidthSingleLine = 48.dp

// 재고 이력 한 줄: 시간 · 내용 · 수량
// subtitle이 있으면 두 줄(내용 14 + 코드 13), 없으면 한 줄(내용 16) — 피그마 ActivityRow / MovementRow
@Composable
fun StockHistoryRow(
    time: String,
    title: String,
    quantity: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = time,
            style = SkuadTypography.Caption,
            color = colors.textSecondary,
            modifier = Modifier.width(if (subtitle != null) TimeWidthWithCode else TimeWidthSingleLine),
        )
        // 가운데 내용이 남는 폭을 차지 → 수량은 항상 오른쪽 끝
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = if (subtitle != null) SkuadTypography.Caption else SkuadTypography.Body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(it, style = SkuadTypography.Small, color = colors.textSecondary)
            }
        }
        Text(text = quantity, style = SkuadTypography.BodyStrong)
    }
}

@Preview(showBackground = true)
@Composable
private fun StockHistoryRowPreview() {
    SkuadTheme {
        Column {
            StockHistoryRow(time = "10:24", title = "입고 · 브레이크 패드 (앞)", subtitle = "BRK-PAD-F-01", quantity = "+8 EA")
            StockHistoryRow(time = "10:24", title = "입고 · 도착 확정", quantity = "+8 EA")
        }
    }
}
