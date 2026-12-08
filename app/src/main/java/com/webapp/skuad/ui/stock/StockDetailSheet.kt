package com.webapp.skuad.ui.stock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.header.SectionHeader
import com.webapp.skuad.ui.component.row.StockHistoryRow
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing


// 빠르게 스크롤해서 맨 위에 닿으면 남은 관성이 시트로 넘어가 시트가 살짝 끌렸다 돌아옴 → 관성 제거
// 손으로 끄는 건 그대로 시트로 보내서, 맨 위에서 아래로 끌어 닫기는 유지
private class KeepSheetStillOnFling : NestedScrollConnection {
    private var userPulledSheet = false // 손으로 시트를 끌었는지

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) {
            if (available.y != 0f) userPulledSheet = true
            return Offset.Zero
        }
        // 이번 제스처에서 손으로 시트를 끌었으면 관성도 막지 않음 (막으면 시트가 손 놓은 위치에 멈춤)
        return if (userPulledSheet) Offset.Zero else Offset(0f, available.y)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        // 손으로 시트를 끌었으면 남은 속도로 시트가 닫히거나 제자리로 가야 해서 그대로 넘김
        val pulled = userPulledSheet
        userPulledSheet = false
        return if (pulled) Velocity.Zero else available
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailSheet(
    stockDetail: StockDetail,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onShowAllHistory: () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        StockDetailContent(
            stockDetail = stockDetail,
            onClose = onClose,
            onShowAllHistory = onShowAllHistory,
        )
    }
}

@Composable
fun StockDetailContent(
    stockDetail: StockDetail,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onShowAllHistory: () -> Unit = {},
) {

    // SectionHeader · StockHistoryRow는 자체 좌우 여백이 있어서 좌우 padding은 안쪽 Column에만
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .nestedScroll(remember { KeepSheetStillOnFling() })
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.lg),
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md),
        ) {

            // 헤더
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stockDetail.itemName,
                        style = SkuadTypography.Heading,
                        color = SkuadTheme.colors.text
                    )
                    Text(
                        text = stringResource(
                            R.string.stock_detail_subtitle,
                            stockDetail.sku,
                            stockDetail.category
                        ),
                        style = SkuadTypography.Small,
                        color = SkuadTheme.colors.textSecondary
                    )
                }

                Text(
                    text = stringResource(R.string.stock_detail_close),
                    style = SkuadTypography.BodyStrong,
                    color = SkuadTheme.colors.textSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onClose)
                        .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
                )
            }

            // 현 재고 대시보드
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = WarehouseSectionTopPadding)
            ) {
                Text(
                    text = stringResource(R.string.stock_detail_warehouse),
                    style = SkuadTypography.BodyStrong,
                    color = SkuadTheme.colors.text,
                    modifier = Modifier.padding(bottom = WarehouseTitleBottomPadding),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.stock_detail_warehouse_name),
                        style = SkuadTypography.Small,
                        color = SkuadTheme.colors.textSecondary,
                        modifier = Modifier.weight(2f)
                    )
                    Text(
                        text = stringResource(R.string.stock_detail_current),
                        style = SkuadTypography.Small,
                        color = SkuadTheme.colors.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.stock_detail_safety),
                        style = SkuadTypography.Small,
                        color = SkuadTheme.colors.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
                LineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.sm)
                ) {
                    Text(
                        text = stockDetail.warehouses.name,
                        style = SkuadTypography.Body,
                        color = SkuadTheme.colors.text,
                        modifier = Modifier.weight(2f)
                    )
                    val warehouse = stockDetail.warehouses
                    val currentColor = when {
                        warehouse.current == 0 -> SkuadTheme.colors.danger
                        warehouse.current < warehouse.safety -> SkuadTheme.colors.warning
                        else -> SkuadTheme.colors.text
                    }
                    Text(
                        text = stringResource(R.string.stock_amount, warehouse.current),
                        style = SkuadTypography.BodyStrong,
                        color = currentColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${stockDetail.warehouses.safety} EA",
                        style = SkuadTypography.Body,
                        color = SkuadTheme.colors.text,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
                LineDivider()
            }

        }

        // 현 재고 이력
        SectionHeader(
            title = stringResource(R.string.stock_detail_recent),
            modifier = Modifier.padding(top = Spacing.sm)
        )
        stockDetail.recentMoves.forEach { move ->
            StockHistoryRow(
                time = move.time,
                title = stringResource(R.string.home_activity_title, move.type, move.reason),
                quantity = move.quantity,
            )
        }

        SkuadButton(
            text = stringResource(R.string.stock_detail_history),
            onClick = onShowAllHistory,
            variant = ButtonVariant.Secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg),
        )
    }

}

private val WarehouseSectionTopPadding = 18.dp
private val WarehouseTitleBottomPadding = 10.dp

// ModalBottomSheet는 프리뷰에 안 그려져서 내용만 확인
@Preview(showBackground = true)
@Composable
private fun StockDetailSheetPreview() {
    SkuadTheme {
        StockDetailContent(stockDetail = SampleStockDetail)
    }
}