package com.webapp.skuad.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.order.OrderPartOption
import com.webapp.skuad.ui.order.OrderStatus
import com.webapp.skuad.ui.order.SamplePartOptions
import com.webapp.skuad.ui.order.sampleOrderList
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-SCAN 코드 직접 입력: 코드나 부품명으로 찾기. "다시 스캔"은 뒤로 가기와 같음
@Composable
fun ScanManualInputScreen(
    scanMode: ScanMode,
    onBack: () -> Unit,
    onSelect: (OrderPartOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    // 들어오자마자 키보드 열기
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // 도착 확인은 발주 밖 부품도 찾아서 "발주에 없는 부품"을 안내함
    val parts = remember(scanMode) {
        if (scanMode == ScanMode.Arrival) {
            val inOrders = sampleOrderList()
                .filter { it.status == OrderStatus.Shipped }
                .flatMap { it.parts }
                .map { OrderPartOption(it.sku, it.name, unitPrice = 0) }
            (inOrders + SamplePartOptions).distinctBy { it.sku }
        } else {
            SamplePartOptions
        }
    }

    ScanManualInputContent(
        parts = parts,
        query = query,
        onQueryChange = { query = it },
        onBack = onBack,
        onSelect = onSelect,
        focusRequester = focusRequester,
        modifier = modifier,
    )
}

@Composable
fun ScanManualInputContent(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    parts: List<OrderPartOption> = SamplePartOptions,
    onBack: () -> Unit = {},
    onSelect: (OrderPartOption) -> Unit = {},
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val colors = SkuadTheme.colors
    val keyword = query.trim()
    // TODO: 샘플 부품에서 찾음, 부품 API 연결 시 서버 검색으로 교체
    val results = if (keyword.isEmpty()) {
        emptyList()
    } else {
        parts.filter {
            it.sku.contains(keyword, ignoreCase = true) || it.name.contains(keyword, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .imePadding(),
    ) {
        TopBar(title = stringResource(R.string.scan_manual_input), onBack = onBack)

        SkuadTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.scan_manual_placeholder),
            helper = stringResource(R.string.scan_manual_helper),
            trailing = if (query.isEmpty()) {
                null
            } else {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.order_part_picker_clear),
                        tint = colors.textSecondary,
                        // padding을 clickable 뒤에 둬서 여백까지 눌림
                        modifier = Modifier
                            .clickable(role = Role.Button) { onQueryChange("") }
                            .padding(start = Spacing.sm)
                            .size(20.dp),
                    )
                }
            },
            modifier = Modifier
                .padding(horizontal = Spacing.md)
                .focusRequester(focusRequester),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                keyword.isEmpty() -> Unit

                results.isEmpty() -> EmptyState(
                    title = stringResource(R.string.scan_manual_empty_title),
                    description = stringResource(R.string.scan_manual_empty_desc),
                    actionText = stringResource(R.string.scan_rescan),
                    onAction = onBack,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xl),
                )

                else -> {
                    Text(
                        text = stringResource(R.string.scan_manual_count, results.size),
                        style = SkuadTypography.Small,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.xs),
                    )
                    LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                    LazyColumn {
                        items(results, key = { it.sku }) { part ->
                            ItemRow(
                                title = part.name,
                                subtitle = part.sku,
                                trailingValue = "›",
                                onClick = { onSelect(part) },
                            )
                            LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                        }
                    }
                }
            }
        }

        SkuadButton(
            text = stringResource(R.string.scan_manual_confirm),
            onClick = { results.singleOrNull()?.let(onSelect) },
            enabled = results.size == 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
        )
    }
}

@Preview(name = "코드 일치")
@Composable
private fun ScanManualInputMatchPreview() {
    SkuadTheme {
        ScanManualInputContent(query = "BRK-PAD-F-01", onQueryChange = {})
    }
}

@Preview(name = "결과 없음")
@Composable
private fun ScanManualInputEmptyPreview() {
    SkuadTheme {
        ScanManualInputContent(query = "BRK-PAD-X-09", onQueryChange = {})
    }
}
