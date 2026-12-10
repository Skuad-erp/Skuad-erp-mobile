package com.webapp.skuad.ui.order

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.KeepSheetStillOnFling
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 발주에 담을 수 있는 부품
data class OrderPartOption(
    val sku: String,
    val name: String,
    val unitPrice: Int, // 원
)

// shortcut: 부품 API 전까지 쓰는 샘플 (Figma 35:7177), API 연결 시 뷰모델 목록으로 교체
internal val SamplePartOptions = listOf(
    OrderPartOption("BRK-PAD-F-01", "브레이크 패드 (앞)", 12_000),
    OrderPartOption("BRK-PAD-R-01", "브레이크 패드 (뒤)", 11_000),
    OrderPartOption("BRK-OIL-1L", "브레이크 오일 1L", 9_000),
    OrderPartOption("BRK-DSC-F-01", "브레이크 디스크 (앞)", 38_000),
)

private const val AddedRowAlpha = 0.5f
private const val SheetHeightFraction = 0.85f

// M-ORDER-NEW 부품 선택 바텀시트. 이미 담은 부품(addedSkus)은 흐리게 "추가됨", 눌리지 않음
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderSelectPartsSheet(
    parts: List<OrderPartOption>,
    addedSkus: Set<String>,
    onSelect: (OrderPartOption) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        // 검색 중에 반만 열리면 결과가 가려져서 바로 펼침
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        OrderSelectPartsContent(
            parts = parts,
            addedSkus = addedSkus,
            onSelect = onSelect,
            onClose = onClose,
        )
    }
}

@Composable
fun OrderSelectPartsContent(
    parts: List<OrderPartOption>,
    addedSkus: Set<String>,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    onSelect: (OrderPartOption) -> Unit = {},
    onClose: () -> Unit = {},
) {
    val colors = SkuadTheme.colors
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val filtered = parts.filter {
        it.name.contains(query.trim(), ignoreCase = true) || it.sku.contains(query.trim(), ignoreCase = true)
    }

    // ItemRow는 자체 좌우 여백이 있어서 좌우 padding은 위쪽 Column에만
    Column(
        modifier = modifier
            .fillMaxWidth()
            // 검색 결과 수에 따라 시트 높이가 바뀌지 않게 고정
            .fillMaxHeight(SheetHeightFraction)
            .padding(bottom = Spacing.lg),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.order_part_picker_title),
                    style = SkuadTypography.Heading,
                    color = colors.text,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.stock_detail_close),
                    style = SkuadTypography.BodyStrong,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onClose)
                        .padding(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
                )
            }
            SkuadTextField(
                value = query,
                onValueChange = { query = it },
            )
            Text(
                text = stringResource(R.string.order_part_picker_hint),
                style = SkuadTypography.Small,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
            )
        }

        if (filtered.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.order_part_picker_empty_title, query),
                description = stringResource(R.string.order_part_picker_empty_desc),
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                actionText = stringResource(R.string.order_part_picker_clear),
                onAction = { query = "" },
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(remember { KeepSheetStillOnFling() }),
            ) {
                items(filtered, key = { it.sku }) { part ->
                    val added = part.sku in addedSkus
                    ItemRow(
                        title = part.name,
                        subtitle = part.sku,
                        trailingValue = if (added) stringResource(R.string.order_part_picker_added) else null,
                        onClick = if (added) null else ({ onSelect(part) }),
                        modifier = if (added) {
                            Modifier
                                .alpha(AddedRowAlpha)
                                .semantics(mergeDescendants = true) { disabled() }
                        } else {
                            Modifier
                        },
                    )
                    LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                }
            }
        }
    }
}

// ModalBottomSheet는 프리뷰에 안 그려져서 내용만 확인
@Preview(showBackground = true)
@Composable
private fun OrderSelectPartsPreview() {
    SkuadTheme {
        OrderSelectPartsContent(parts = SamplePartOptions, addedSkus = setOf("BRK-PAD-F-01"))
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderSelectPartsEmptyPreview() {
    SkuadTheme {
        OrderSelectPartsContent(parts = SamplePartOptions, addedSkus = emptySet(), initialQuery = "브레잌")
    }
}
