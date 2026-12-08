package com.webapp.skuad.ui.stock

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.row.InfoRow
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.format.DateTimeFormatter

private val SectionTopPadding = 20.dp // Figma 8:1042 헤더 ~ 이동 정보
private val DateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")

// 이동 이력 한 건 상세 (Figma 8:1042)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockMoveDetailSheet(
    log: StockMoveLog,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        StockMoveDetailContent(log = log, onClose = onClose)
    }
}

@Composable
fun StockMoveDetailContent(
    log: StockMoveLog,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors

    // 내용이 짧아 보통은 스크롤이 없지만, 작은 화면 · 큰 글꼴에서 사유까지 닿도록
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.lg),
    ) {
        // 헤더 (재고 상세 시트와 같은 모양)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.home_activity_title,
                        stringResource(log.type.label),
                        log.reason,
                    ),
                    style = SkuadTypography.Heading,
                    color = colors.text,
                )
                Text(
                    text = stringResource(
                        R.string.stock_history_detail_subtitle,
                        "${log.date.format(DateTimeFormat)} ${log.time}",
                        log.quantity,
                        log.worker,
                    ),
                    style = SkuadTypography.Small,
                    color = colors.textSecondary,
                )
            }
            Text(
                text = stringResource(R.string.stock_detail_close),
                style = SkuadTypography.BodyStrong,
                color = colors.textSecondary,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
            )
        }

        // 이동 정보
        Text(
            text = stringResource(R.string.stock_history_detail_info),
            style = SkuadTypography.BodyStrong,
            color = colors.text,
            modifier = Modifier.padding(top = SectionTopPadding, bottom = Spacing.xs),
        )
        InfoRow(label = stringResource(R.string.stock_history_detail_item), value = log.itemName)
        InfoRow(label = stringResource(R.string.stock_detail_warehouse_name), value = log.warehouse)
        // 조정은 발주가 없어서 출처 줄을 뺌
        log.source?.let {
            InfoRow(label = stringResource(R.string.stock_history_detail_source), value = it)
        }

        // 사유 상세 (없으면 섹션째 뺌)
        log.memo?.let {
            Text(
                text = stringResource(R.string.stock_history_detail_reason),
                style = SkuadTypography.BodyStrong,
                color = colors.text,
                modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.xs),
            )
            Text(text = it, style = SkuadTypography.Body, color = colors.text)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StockMoveDetailInPreview() {
    SkuadTheme {
        StockMoveDetailContent(log = sampleStockMoveLogs().first(), onClose = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun StockMoveDetailAdjustPreview() {
    SkuadTheme {
        StockMoveDetailContent(
            log = sampleStockMoveLogs().first { it.type == StockMoveType.Adjust },
            onClose = {},
        )
    }
}
