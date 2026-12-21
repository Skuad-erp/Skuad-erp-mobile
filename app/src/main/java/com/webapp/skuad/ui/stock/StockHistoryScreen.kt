package com.webapp.skuad.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import kotlinx.coroutines.flow.filter
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.FilterTab
import com.webapp.skuad.ui.component.FilterTabs
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.RefreshOnReturnOrReconnect
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.component.row.ItemRowSkeleton
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// M-WORKLOG: 재고 이동 이력 (검색, 전체 · 입고 · 현장 사용 · 조정 탭, 기간, 날짜별 목록)
@Composable
fun StockHistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StockHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    RefreshOnReturnOrReconnect(viewModel::refreshIfNeeded)

    when (val state = uiState) {
        is UiState.Success -> StockHistoryContent(
            history = state.data,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onPeriodChange = viewModel::onPeriodChange,
            onLoadMore = viewModel::loadMore,
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            onBack = onBack,
            modifier = modifier,
        )

        UiState.Loading -> StockHistoryContent(
            history = null,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onPeriodChange = viewModel::onPeriodChange,
            onBack = onBack,
            modifier = modifier,
        )

        is UiState.Error -> ErrorScreen(onRetry = viewModel::load, modifier = modifier)
        UiState.Empty -> Unit
    }
}

private val PeriodTopPadding = 18.dp // Figma 8:1019 탭 아래 ~ 기간
private val GroupLabelTopPadding = 20.dp // 날짜 그룹 위 여백
private val GroupLabelBottomPadding = 6.dp
private val EmptyStateTopPadding = 89.dp // 재고 조회와 같은 위치
private const val SkeletonRowCount = 6
private const val LoadMoreThreshold = 3 // 목록 끝에서 이만큼 남으면 다음 페이지를 불러옴
private val RangeDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val GroupDateFormat = DateTimeFormatter.ofPattern("M/d")

@Composable
fun StockHistoryContent(
    history: StockHistoryData?,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPeriodChange: (PeriodRange) -> Unit = {},
    onLoadMore: (filter: StockMoveType?, retry: Boolean) -> Unit = { _, _ -> },
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {

    // 탭 순서 = 페이지 순서 (재고 조회와 같은 구조). 탭마다 서버에서 따로 받은 목록
    val filters = StockMoveFilters
    val pagerState = rememberPagerState { filters.size }
    val scope = rememberCoroutineScope()
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val focusManager = LocalFocusManager.current
    var selectedLogId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPeriodSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pagerState.isScrollInProgress) {
        if (pagerState.isScrollInProgress) focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
            .pointerInput(Unit) {
                detectTapGestures {
                    focusManager.clearFocus()
                }
            },
    ) {

        TopBar(
            title = stringResource(R.string.home_stock_history),
            onBack = onBack,
        )

        Column(
            modifier = Modifier.padding(horizontal = Spacing.md),
        ) {

            SkuadTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.padding(bottom = Spacing.md),
                placeholder = stringResource(R.string.stock_search_placeholder),
                // 입력했을 때만 "지우기" 표시
                trailing = if (query.isEmpty()) null else {
                    {
                        Text(
                            text = stringResource(R.string.stock_search_clear),
                            style = SkuadTypography.Caption,
                            color = SkuadTheme.colors.textSecondary,
                            modifier = Modifier
                                .clickable(role = Role.Button) { onQueryChange("") }
                                .padding(horizontal = Spacing.xs),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            )

            FilterTabs(
                // 탭이 4개라 건수까지 넣으면 좁은 화면에서 잘림 → 라벨만 (건수는 기간 줄의 "총 N건")
                tabs = listOf(
                    FilterTab(null, stringResource(R.string.stock_filter_all)),
                    FilterTab(StockMoveType.In, stringResource(R.string.stock_history_filter_in)),
                    FilterTab(StockMoveType.FieldUse, stringResource(R.string.stock_history_filter_field)),
                    FilterTab(StockMoveType.Adjust, stringResource(R.string.stock_history_filter_adjust)),
                ),
                selected = filters[pagerState.currentPage],
                onSelected = { filter ->
                    scope.launch { pagerState.animateScrollToPage(filters.indexOf(filter)) }
                },
            )
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val filter = filters[page]
            val tabPage = history?.pages?.get(filter)

            if (history == null || tabPage == null) {
                val loading = stringResource(R.string.loading)
                // 막대마다 "불러오는 중"을 읽지 않게 목록 전체를 한 번만 읽힘
                Column(
                    Modifier
                        .fillMaxSize()
                        .clearAndSetSemantics { contentDescription = loading },
                ) {
                    repeat(SkeletonRowCount) {
                        ItemRowSkeleton()
                        LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                    }
                }
            } else if (tabPage.logs.isEmpty()) {
                // 기간을 바꿔서 비었을 수도 있으니 기간 줄은 남겨서 다시 고를 수 있게
                // HorizontalPager는 페이지를 세로 가운데에 놓아서, 꽉 채워야 기간 줄이 맨 위에 붙음
                // 비어 있어도 당겨서 새로고침 되도록 스크롤 가능하게 둠
                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    PeriodRow(
                        range = history.range,
                        count = tabPage.totalCount,
                        onClick = {
                            focusManager.clearFocus()
                            showPeriodSheet = true
                        },
                    )
                    EmptyState(
                        title = stringResource(R.string.stock_empty_title),
                        description = stringResource(R.string.stock_empty_desc),
                        modifier = Modifier.padding(
                            top = EmptyStateTopPadding,
                            start = Spacing.md,
                            end = Spacing.md,
                        ),
                        actionText = stringResource(R.string.stock_empty_reset),
                        onAction = {
                            // 필터 초기화 = 검색어 비우기 + 전체 탭
                            onQueryChange("")
                            scope.launch { pagerState.animateScrollToPage(0) }
                        },
                    )
                }
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(listState.isScrollInProgress) {
                    if (listState.isScrollInProgress) focusManager.clearFocus()
                }
                // 최신순으로 오기 때문에 groupBy가 날짜 순서를 그대로 유지
                val groups = remember(tabPage.logs) { tabPage.logs.groupBy { it.date } }
                val today = remember { LocalDate.now() }

                val scrolled by remember {
                    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
                }

                // 목록이 늘어날 때마다 다시 시작해, 늘어난 뒤에도 끝에 가까우면 이어서 불러옴
                LaunchedEffect(listState, tabPage.logs.size, tabPage.isLoadingMore) {
                    snapshotFlow {
                        val info = listState.layoutInfo
                        (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LoadMoreThreshold
                    }.filter { it }.collect { currentOnLoadMore(filter, false) }
                }

                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // 맨 위에서 더 당길 때 늘어나는 효과가 고정된 기간 줄까지 움찔거리게 해서 끔
                    overscrollEffect = null,
                ) {
                    // 스크롤해도 맨 위에 남도록 sticky. 아래 행이 비쳐 보이지 않게 배경을 깔고, 내려간 동안만 구분선
                    stickyHeader(key = "period") {
                        Column(Modifier.background(SkuadTheme.colors.surface)) {
                            PeriodRow(
                                range = history.range,
                                count = tabPage.totalCount,
                                onClick = {
                                    focusManager.clearFocus()
                                    showPeriodSheet = true
                                },
                            )
                            if (scrolled) LineDivider()
                        }
                    }
                    groups.forEach { (date, dayLogs) ->
                        item(key = "date-$date") {
                            Text(
                                text = when (date) {
                                    today -> stringResource(R.string.stock_history_today)
                                    today.minusDays(1) -> stringResource(R.string.stock_history_yesterday)
                                    else -> date.format(GroupDateFormat)
                                },
                                style = SkuadTypography.Small,
                                color = SkuadTheme.colors.textSecondary,
                                modifier = Modifier
                                    .padding(
                                        start = Spacing.md,
                                        end = Spacing.md,
                                        top = GroupLabelTopPadding,
                                        bottom = GroupLabelBottomPadding,
                                    )
                                    .semantics { heading() }, // TalkBack 제목 단위로 날짜 건너뛰기
                            )
                            LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                        }
                        items(
                            items = dayLogs,
                            key = { it.id },
                        ) { log ->
                            ItemRow(
                                title = stringResource(
                                    R.string.home_activity_title,
                                    stringResource(log.type.label),
                                    log.reason,
                                ),
                                subtitle = stringResource(R.string.stock_history_row_subtitle, log.itemName, log.sku),
                                trailingValue = log.quantity,
                                trailingCaption = log.time,
                                onClick = {
                                    focusManager.clearFocus()
                                    selectedLogId = log.id
                                },
                            )
                            LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                        }
                    }
                    if (tabPage.isLoadingMore || tabPage.loadMoreFailed) {
                        item(key = "load-more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.md),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (tabPage.loadMoreFailed) {
                                    SkuadButton(
                                        text = stringResource(R.string.common_retry),
                                        onClick = { onLoadMore(filter, true) },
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
    }

    // 검색어 · 탭과 관계없이 찾을 수 있게 불러온 전체 이력에서 찾음
    history?.findLog(selectedLogId)?.let { log ->
        StockMoveDetailSheet(
            log = log,
            onClose = { selectedLogId = null },
        )
    }

    if (showPeriodSheet && history != null) {
        StockHistoryPeriodSheet(
            current = history.range,
            onApply = { range ->
                showPeriodSheet = false
                onPeriodChange(range)
            },
            onClose = { showPeriodSheet = false },
        )
    }
}

// "최근 30일 ▾  2026-04-26 ~ 2026-05-25 · 총 23건"
@Composable
internal fun PeriodRow(
    range: PeriodRange,
    count: Int?, // null이면 건수 없이 기간만
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.md, end = Spacing.md, top = PeriodTopPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 기간 이름 + ▾ 를 누르면 기간 선택 시트
        Row(
            modifier = Modifier.clickable(role = Role.DropdownList, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(range.period.label),
                style = SkuadTypography.BodyStrong,
                color = colors.primary,
            )
            Icon(
                painter = painterResource(R.drawable.ic_caret_down),
                contentDescription = null,
                tint = colors.primary,
            )
        }
        Text(
            text = if (count == null) {
                stringResource(
                    R.string.order_period_range,
                    range.from.format(RangeDateFormat),
                    range.to.format(RangeDateFormat),
                )
            } else {
                stringResource(
                    R.string.stock_history_range,
                    range.from.format(RangeDateFormat),
                    range.to.format(RangeDateFormat),
                    count,
                )
            },
            style = SkuadTypography.Small,
            color = colors.textSecondary,
        )
    }
}

@Preview
@Composable
private fun StockHistoryScreenPreview() {
    SkuadTheme {
        StockHistoryContent(
            history = sampleStockHistory(),
            query = "",
            onQueryChange = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun StockHistorySkuPreview() {
    SkuadTheme {
        StockHistoryContent(
            history = sampleStockHistory(),
            query = "BRK-PAD-F-01",
            onQueryChange = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun StockHistorySkeletonPreview() {
    SkuadTheme {
        StockHistoryContent(
            history = null,
            query = "",
            onQueryChange = {},
            onBack = {},
        )
    }
}
