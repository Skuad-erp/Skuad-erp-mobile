package com.webapp.skuad.ui.stock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ErrorScreen
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.KeepSheetStillOnFling
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.header.SectionHeader
import com.webapp.skuad.ui.component.row.StockHistoryRow
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing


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

// 상세를 불러오는 동안 · 실패했을 때도 시트는 그대로 두고 안쪽만 바꿈 (시트를 새로 만들면 깜박임)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailStateSheet(
    detail: UiState<StockDetail>,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShowAllHistory: (sku: String) -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        when (detail) {
            is UiState.Success -> StockDetailContent(
                stockDetail = detail.data,
                onClose = onClose,
                onShowAllHistory = { onShowAllHistory(detail.data.sku) },
            )

            is UiState.Error -> Box(StateModifier) {
                ErrorScreen(onRetry = onRetry)
            }

            else -> Box(
                modifier = StateModifier,
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

// 전체 높이를 차지해야 시트가 절반에서 열림. 내용은 처음 보이는 위쪽에 둠
private val StateModifier = Modifier
    .fillMaxWidth()
    .fillMaxHeight()
    .wrapContentHeight(Alignment.Top)
    .height(320.dp)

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
                    if (!stockDetail.active) {
                        Text(
                            text = stringResource(R.string.item_inactive),
                            style = SkuadTypography.Small,
                            color = SkuadTheme.colors.danger
                        )
                    }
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
                    val warehouse = stockDetail.warehouses
                    Text(
                        text = warehouse?.name ?: "-",
                        style = SkuadTypography.Body,
                        color = SkuadTheme.colors.text,
                        modifier = Modifier.weight(2f)
                    )
                    val currentColor = when {
                        warehouse == null -> SkuadTheme.colors.text
                        warehouse.current == 0 -> SkuadTheme.colors.danger
                        warehouse.current < warehouse.safety -> SkuadTheme.colors.warning
                        else -> SkuadTheme.colors.text
                    }
                    Text(
                        text = warehouse?.let { amountText(it.current, it.unit) } ?: "-",
                        style = SkuadTypography.BodyStrong,
                        color = currentColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = warehouse?.let { "${it.safety} EA" } ?: "-",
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
                title = move.type,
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