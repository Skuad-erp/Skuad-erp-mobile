package com.webapp.skuad.ui.order

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.filter
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.KeepSheetStillOnFling
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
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

internal val SamplePartOptions = listOf(
    OrderPartOption("BRK-PAD-F-01", "브레이크 패드 (앞)", 12_000),
    OrderPartOption("BRK-PAD-R-01", "브레이크 패드 (뒤)", 11_000),
    OrderPartOption("BRK-OIL-1L", "브레이크 오일 1L", 9_000),
    OrderPartOption("BRK-DSC-F-01", "브레이크 디스크 (앞)", 38_000),
)

private const val AddedRowAlpha = 0.5f
private const val LoadMoreThreshold = 3 // 목록 끝에서 이만큼 남으면 다음 페이지를 불러옴
private const val SheetHeightFraction = 0.85f

// M-ORDER-NEW 부품 선택 바텀시트. 이미 담은 부품(addedSkus)은 흐리게 "추가됨", 눌리지 않음
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderSelectPartsSheet(
    state: UiState<PartPickerState>,
    query: String,
    addedSkus: Set<String>,
    onQueryChange: (String) -> Unit,
    onLoadMore: (retry: Boolean) -> Unit,
    onRetry: () -> Unit,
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
            state = state,
            query = query,
            addedSkus = addedSkus,
            onQueryChange = onQueryChange,
            onLoadMore = onLoadMore,
            onRetry = onRetry,
            onSelect = onSelect,
            onClose = onClose,
        )
    }
}

@Composable
fun OrderSelectPartsContent(
    state: UiState<PartPickerState>,
    query: String,
    addedSkus: Set<String>,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit = {},
    onLoadMore: (retry: Boolean) -> Unit = {},
    onRetry: () -> Unit = {},
    onSelect: (OrderPartOption) -> Unit = {},
    onClose: () -> Unit = {},
) {
    val colors = SkuadTheme.colors
    val focusManager = LocalFocusManager.current

    // ItemRow는 자체 좌우 여백이 있어서 좌우 padding은 위쪽 Column에만
    Column(
        modifier = modifier
            .fillMaxWidth()
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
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
                onValueChange = onQueryChange,
            )
            Text(
                text = stringResource(R.string.order_part_picker_hint),
                style = SkuadTypography.Small,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
            )
        }

        when {
            // 입력하고 서버에서 가져오는 동안은 이전 검색어의 목록 대신 로딩을 보여줌
            state is UiState.Success && state.data.keyword != query ->
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

            state is UiState.Success && state.data.parts.isEmpty() -> EmptyState(
                title = stringResource(R.string.order_part_picker_empty_title, query),
                description = stringResource(R.string.order_part_picker_empty_desc),
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                actionText = stringResource(R.string.order_part_picker_clear),
                onAction = { onQueryChange("") },
            )

            state is UiState.Success -> {
            val picker = state.data
            val listState = rememberLazyListState()
            val currentOnLoadMore by rememberUpdatedState(onLoadMore)
            // 목록이 늘어나거나 로딩이 끝날 때마다 다시 시작해, 끝에 가까우면 이어서 불러옴
            LaunchedEffect(listState, picker.parts.size, picker.isLoadingMore) {
                snapshotFlow {
                    val info = listState.layoutInfo
                    (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LoadMoreThreshold
                }.filter { it }.collect { currentOnLoadMore(false) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(remember { KeepSheetStillOnFling(consumeUpward = true) }),
                // 끝에 닿을 때 늘어나는 효과가 시트 드래그와 겹쳐 흔들려서 끔
                overscrollEffect = null,
            ) {
                items(picker.parts, key = { it.sku }) { part ->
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
                if (picker.isLoadingMore || picker.loadMoreFailed) {
                    item(key = "load-more") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (picker.loadMoreFailed) {
                                SkuadButton(
                                    text = stringResource(R.string.common_retry),
                                    onClick = { onLoadMore(true) },
                                    variant = ButtonVariant.Secondary,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
            }

            state is UiState.Error -> Box(Modifier.weight(1f)) { ErrorScreen(onRetry = onRetry) }

            else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

// ModalBottomSheet는 프리뷰에 안 그려져서 내용만 확인
@Preview(showBackground = true)
@Composable
private fun OrderSelectPartsPreview() {
    SkuadTheme {
        OrderSelectPartsContent(
            state = UiState.Success(PartPickerState(SamplePartOptions)),
            query = "",
            addedSkus = setOf("BRK-PAD-F-01"),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderSelectPartsEmptyPreview() {
    SkuadTheme {
        OrderSelectPartsContent(
            state = UiState.Success(PartPickerState(emptyList(), keyword = "브레잌")),
            query = "브레잌",
            addedSkus = emptySet(),
        )
    }
}
