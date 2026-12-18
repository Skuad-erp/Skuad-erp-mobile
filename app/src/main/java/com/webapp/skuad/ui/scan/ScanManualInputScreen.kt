package com.webapp.skuad.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.ErrorScreen
import kotlinx.coroutines.flow.filter
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.order.OrderPartOption
import com.webapp.skuad.ui.order.PartPickerState
import com.webapp.skuad.ui.order.PartPickerViewModel
import com.webapp.skuad.ui.order.SamplePartOptions
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-SCAN 코드 직접 입력: 코드나 부품명으로 찾기. "다시 스캔"은 뒤로 가기와 같음
@Composable
fun ScanManualInputScreen(
    onBack: () -> Unit,
    onSelect: (OrderPartOption) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PartPickerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    // 들어오자마자 키보드 열기
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    ScanManualInputContent(
        state = state,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::load,
        onBack = onBack,
        onSelect = onSelect,
        focusRequester = focusRequester,
        modifier = modifier,
    )
}

@Composable
fun ScanManualInputContent(
    state: UiState<PartPickerState>,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: (retry: Boolean) -> Unit = {},
    onRetry: () -> Unit = {},
    onBack: () -> Unit = {},
    onSelect: (OrderPartOption) -> Unit = {},
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val colors = SkuadTheme.colors
    val focusManager = LocalFocusManager.current
    val keyword = query.trim()
    // 입력하고 잠시 뒤에 서버에서 가져오므로, 지금 검색어로 만든 목록일 때만 결과로 봄 (이전 검색어의 목록이 잠깐 보이지 않게)
    val picker = (state as? UiState.Success)?.data?.takeIf { it.keyword == query }
    val results = if (keyword.isEmpty()) emptyList() else picker?.parts.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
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

                state is UiState.Error -> ErrorScreen(onRetry = onRetry)

                picker == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                results.isEmpty() -> EmptyState(
                    title = stringResource(R.string.scan_manual_empty_title),
                    description = stringResource(R.string.scan_manual_empty_desc),
                    actionText = stringResource(R.string.scan_rescan),
                    onAction = onBack,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xl),
                )

                else -> {
                    val listState = rememberLazyListState()
                    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
                    // 목록이 늘어나거나 로딩이 끝날 때마다 다시 시작해, 끝에 가까우면 이어서 불러옴
                    LaunchedEffect(listState, results.size, picker?.isLoadingMore) {
                        snapshotFlow {
                            val info = listState.layoutInfo
                            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LoadMoreThreshold
                        }.filter { it }.collect { currentOnLoadMore(false) }
                    }
                    Text(
                        text = stringResource(R.string.scan_manual_count, picker?.totalCount ?: results.size),
                        style = SkuadTypography.Small,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.xs),
                    )
                    LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                    LazyColumn(state = listState) {
                        items(results, key = { it.sku }) { part ->
                            ItemRow(
                                title = part.name,
                                subtitle = part.sku,
                                trailingValue = "›",
                                onClick = { onSelect(part) },
                            )
                            LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                        }
                        if (picker?.isLoadingMore == true || picker?.loadMoreFailed == true) {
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
        ScanManualInputContent(
            state = UiState.Success(PartPickerState(SamplePartOptions.take(1), keyword = "BRK-PAD-F-01")),
            query = "BRK-PAD-F-01",
            onQueryChange = {},
        )
    }
}

@Preview(name = "결과 없음")
@Composable
private fun ScanManualInputEmptyPreview() {
    SkuadTheme {
        ScanManualInputContent(
            state = UiState.Success(PartPickerState(emptyList(), keyword = "BRK-PAD-X-09")),
            query = "BRK-PAD-X-09",
            onQueryChange = {},
        )
    }
}

private const val LoadMoreThreshold = 3 // 목록 끝에서 이만큼 남으면 다음 페이지를 불러옴
