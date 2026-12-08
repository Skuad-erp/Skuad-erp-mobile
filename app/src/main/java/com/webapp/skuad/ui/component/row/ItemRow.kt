package com.webapp.skuad.ui.component.row

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 재고 상태 (정상은 표시 안 함)
enum class StockStatus(@param:StringRes val label: Int?) {
    Normal(null),
    Low(R.string.stock_low),
    Out(R.string.stock_out),
}

// status 없이 쓰면 ItemRow, status를 넘기면 InventoryRow
@Composable
fun ItemRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingValue: String? = null,
    trailingCaption: String? = null, // 값 아래 보조 글자 (이동 이력의 시간)
    status: StockStatus? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            // 콜백이 있을 때만 눌림 (padding 앞 → 행 전체가 터치 영역)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 왼쪽이 남는 폭을 차지 → 오른쪽 값은 항상 오른쪽 끝
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Text(title, style = SkuadTypography.BodyStrong)
            subtitle?.let {
                Text(it, style = SkuadTypography.Small, color = colors.textSecondary)
            }
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            trailingValue?.let { Text(it, style = SkuadTypography.Heading) }
            trailingCaption?.let {
                Text(it, style = SkuadTypography.Small, color = colors.textSecondary)
            }
            status?.label?.let { label ->
                Text(
                    stringResource(label),
                    style = SkuadTypography.Small,
                    color = when (status) {
                        StockStatus.Normal -> colors.textSecondary // label이 null이라 실제로는 안 쓰임
                        StockStatus.Low -> colors.warning
                        StockStatus.Out -> colors.danger
                    },
                )
            }
        }
    }
}

@Composable
fun ItemRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            SkeletonBox(SkeletonTitleWidth)
            SkeletonBox(SkeletonSubtitleWidth)
        }
        SkeletonBox(SkeletonValueWidth)
    }
}

private val SkeletonTitleWidth = 140.dp
private val SkeletonSubtitleWidth = 90.dp
private val SkeletonValueWidth = 48.dp

@Preview(showBackground = true)
@Composable
private fun ItemRowPreview() {
    SkuadTheme {
        Column {
            ItemRow(
                title = "오일필터",
                subtitle = "FLT-OIL-01",
                trailingValue = "20 EA",
                status = StockStatus.Normal
            )
            ItemRow(
                title = "오일필터",
                subtitle = "FLT-OIL-01",
                trailingValue = "3 EA",
                status = StockStatus.Low
            )
            ItemRow(
                title = "오일필터",
                subtitle = "FLT-OIL-01",
                trailingValue = "0 EA",
                status = StockStatus.Out
            )
            ItemRow(title = "오일필터", subtitle = "FLT-OIL-01", trailingValue = "4 / 4")
            ItemRowSkeleton()
        }
    }
}
