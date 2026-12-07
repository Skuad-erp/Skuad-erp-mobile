package com.webapp.skuad.ui.component.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 부품 머리: 왼쪽에 코드(보조) + 부품명, 오른쪽에 라벨(보조) + 값 (예: 출고 수량 / 20 EA)
@Composable
fun PartsHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingLabel: String? = null,
    trailingValue: String? = null,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        // 왼쪽이 남는 폭을 차지 → 오른쪽 값은 항상 오른쪽 끝
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            subtitle?.let { Text(it, style = SkuadTypography.Caption, color = colors.textSecondary) }
            Text(title, style = SkuadTypography.Heading, modifier = Modifier.semantics { heading() })
        }
        if (trailingLabel != null || trailingValue != null) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                trailingLabel?.let { Text(it, style = SkuadTypography.Caption, color = colors.textSecondary) }
                trailingValue?.let { Text(it, style = SkuadTypography.Heading) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PartsHeaderPreview() {
    SkuadTheme {
        Column {
            PartsHeader(title = "오일필터", subtitle = "FLT-OIL-01", trailingLabel = "출고 수량", trailingValue = "20 EA")
            PartsHeader(title = "재고", subtitle = "서울 강남지점 · GN01")
        }
    }
}
