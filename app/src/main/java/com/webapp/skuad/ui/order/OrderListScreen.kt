package com.webapp.skuad.ui.order

import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import kotlinx.coroutines.flow.filter
import com.webapp.skuad.ui.component.ButtonVariant
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.FilterTab
import com.webapp.skuad.ui.component.FilterTabs
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.RefreshOnReturnOrReconnect
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.header.AppHeader
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.stock.HistoryPeriod
import com.webapp.skuad.ui.stock.PeriodRange
import com.webapp.skuad.ui.stock.PeriodRow
import com.webapp.skuad.ui.stock.StockHistoryPeriodSheet
import com.webapp.skuad.ui.stock.rangeUntil
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// M-ORDER-LIST: 발주 요청 목록 (도착 확인할 발주 · 전체 발주, 하단 등록 버튼)
@Composable
fun OrderListScreen(
    onOrderClick: (orderNo: String) -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OrderListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val range by viewModel.range.collectAsStateWithLifecycle()

    RefreshOnReturnOrReconnect(viewModel::refreshIfNeeded)

    // 상태마다 따로 부르면 스와이프 중에 페이저가 새로 만들어져서 한 곳에서 부름
    val success = (uiState as? UiState.Success)?.data
    OrderListContent(
        orders = if (uiState is UiState.Empty) emptyList() else success?.orders,
        isError = uiState is UiState.Error,
        onRetry = viewModel::load,
        isLoadingMore = success?.isLoadingMore == true,
        loadMoreFailed = success?.loadMoreFailed == true,
        onLoadMore = viewModel::loadMore,
        onVisibleRangeChange = viewModel::onVisibleRangeChange,
        onLoadMoreRetry = { viewModel.loadMore(retry = true) },
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        filter = filter,
        onFilterChange = viewModel::onFilterChange,
        range = range,
        onPeriodChange = viewModel::onPeriodChange,
        onOrderClick = onOrderClick,
        onRegisterClick = onRegisterClick,
        modifier = modifier,
    )
}

// 서버 기본이 최근 90일이라 그걸 기본으로 두고, 더 오래된 발주는 직접 선택(최대 1년)
private val OrderPeriodOptions = listOf(HistoryPeriod.Week, HistoryPeriod.Month, HistoryPeriod.Quarter, HistoryPeriod.Custom)
private val GroupHeadTopPadding = 20.dp
private const val SkeletonRowCount = 6
private const val NeedCheckBackgroundAlpha = 0.08f
private const val LoadMoreThreshold = 3 // 목록 끝에서 이만큼 남으면 다음 페이지를 불러옴
private val SkeletonOrderNoWidth = 110.dp
private val SkeletonQuantityWidth = 36.dp
private val SkeletonStatusWidth = 60.dp
private val SkeletonMetaWidth = 140.dp
private val DateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
private fun OrderFilterTabs(selected: OrderFilter, onSelected: (OrderFilter) -> Unit) {
    FilterTabs(
        tabs = listOf(
            FilterTab(OrderFilter.All, stringResource(R.string.order_filter_all)),
            FilterTab(OrderFilter.Closed, stringResource(R.string.order_filter_closed)),
        ),
        selected = selected,
        onSelected = onSelected,
    )
}

@Composable
fun OrderListContent(
    orders: List<OrderSummary>?,
    modifier: Modifier = Modifier,
    onOrderClick: (orderNo: String) -> Unit = {},
    onRegisterClick: () -> Unit = {},
    isLoadingMore: Boolean = false,
    loadMoreFailed: Boolean = false,
    onLoadMore: () -> Unit = {},
    onVisibleRangeChange: (IntRange) -> Unit = {},
    onLoadMoreRetry: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    filter: OrderFilter = OrderFilter.All,
    onFilterChange: (OrderFilter) -> Unit = {},
    range: PeriodRange = HistoryPeriod.Quarter.rangeUntil(LocalDate.now()),
    onPeriodChange: (PeriodRange) -> Unit = {},
    isError: Boolean = false,
    onRetry: () -> Unit = {},
) {
    val pagerState = rememberPagerState(initialPage = filter.ordinal) { OrderFilter.entries.size }
    val scope = rememberCoroutineScope()
    var showPeriodSheet by rememberSaveable { mutableStateOf(false) }
    var scrolled by remember { mutableStateOf(false) } // 목록이 내려간 동안만 기간 줄 아래에 구분선
    val currentOnFilterChange by rememberUpdatedState(onFilterChange)
    // 넘기기가 끝난 탭을 조회
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnFilterChange(OrderFilter.entries[it]) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface),
    ) {
        // 하단 탭 화면이라 재고 탭과 같은 머리 (뒤로 가기 없음)
        AppHeader(title = stringResource(R.string.home_order_request))
        OrderFilterTabs(OrderFilter.entries[pagerState.currentPage]) { selected ->
            scope.launch { pagerState.animateScrollToPage(selected.ordinal) }
        }
        PeriodRow(range = range, count = null, onClick = { showPeriodSheet = true })
        if (scrolled) LineDivider()

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            // 목록은 고른 탭 것 하나만 들고 있어서, 넘기는 중인 다른 탭은 불러오는 모양으로 보임
            val isShown = OrderFilter.entries[page] == filter
            val pageOrders = if (isShown) orders else null

            val listModifier = Modifier.fillMaxSize()

            if (isShown && isError) {
                ErrorScreen(onRetry = onRetry, modifier = listModifier)
            } else if (pageOrders == null) {

                val loading = stringResource(R.string.loading)
                // 막대마다 "불러오는 중"을 읽지 않게 목록 전체를 한 번만 읽힘
                Column(
                    listModifier
                        .padding(top = GroupHeadTopPadding)
                        .clearAndSetSemantics { contentDescription = loading },
                ) {
                    repeat(SkeletonRowCount) {
                        OrderRowSkeleton()
                    }
                }
            } else if (pageOrders.isEmpty()) {

                // 비어 있어도 당겨서 새로고침 되도록 스크롤 가능한 Box 안에 둠
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = listModifier,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.order_empty_title),
                            style = SkuadTypography.Body,
                            color = SkuadTheme.colors.textSecondary,
                        )
                    }
                }
            } else {
                val listState = rememberLazyListState()
                val currentOnLoadMore by rememberUpdatedState(onLoadMore)
                val currentOnVisibleRange by rememberUpdatedState(onVisibleRangeChange)
                LaunchedEffect(listState) {
                    snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
                        .collect { scrolled = it }
                }
                DisposableEffect(listState) { onDispose { scrolled = false } }
                LaunchedEffect(listState) {
                    snapshotFlow {
                        val visible = listState.layoutInfo.visibleItemsInfo
                        if (visible.isEmpty()) null else visible.first().index..visible.last().index
                    }.collect { range -> range?.let(currentOnVisibleRange) }
                }
                // 목록이 늘거나 새로고침이 끝나면 감지를 다시 시작해, 끝 근처에 있으면 이어서 불러옴
                LaunchedEffect(listState, pageOrders.size, isRefreshing) {
                    snapshotFlow {
                        val info = listState.layoutInfo
                        (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LoadMoreThreshold
                    }.filter { it }.collect { currentOnLoadMore() }
                }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = listModifier,
                ) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(items = pageOrders, key = { it.orderNo }) { order ->
                            OrderRow(order = order, onClick = { onOrderClick(order.orderNo) })
                        }
                        if (isLoadingMore || loadMoreFailed) {
                            item(key = "load-more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.md),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (loadMoreFailed) {
                                        SkuadButton(
                                            text = stringResource(R.string.common_retry),
                                            onClick = onLoadMoreRetry,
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

        // 하단 고정 버튼 (Figma bottom-action: 위 12 · 아래 24)
        SkuadButton(
            text = stringResource(R.string.order_register),
            onClick = onRegisterClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.md, top = Spacing.sm, bottom = Spacing.lg),
        )
    }

    if (showPeriodSheet) {
        StockHistoryPeriodSheet(
            current = range,
            options = OrderPeriodOptions,
            onApply = {
                showPeriodSheet = false
                onPeriodChange(it)
            },
            onClose = { showPeriodSheet = false },
        )
    }
}

@Composable
private fun OrderRow(
    order: OrderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors
    val needCheck = order.status == OrderStatus.Shipped && order.myBranch
    val status = stringResource(order.status.label)

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 출고되어 지점이 도착 확인해야 하는 발주는 옅은 빨강 배경으로 강조
            .then(if (needCheck) Modifier.background(colors.danger.copy(alpha = NeedCheckBackgroundAlpha)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = order.orderNo,
                        style = SkuadTypography.BodyStrong,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = order.totalQuantity?.let { stringResource(R.string.order_quantity_with_unit, it, order.totalQuantityUnit.orEmpty()) } ?: "-",
                        style = SkuadTypography.BodyStrong,
                        color = colors.text,
                    )
                }

                Text(
                    text = if (needCheck) stringResource(R.string.order_row_need_check, status) else status,
                    style = if (needCheck) SkuadTypography.BodyStrong else SkuadTypography.Caption,
                    color = if (needCheck) colors.primary else colors.textSecondary,
                )
                Text(
                    text = stringResource(R.string.order_row_meta, order.requestedDate.format(DateFormat), order.lineCount),
                    style = SkuadTypography.Small,
                    color = colors.textSecondary,
                )
        }
        LineDivider()
    }
}

// OrderRow와 같은 3줄 · 같은 높이 (막대를 글자 줄 높이 안에 세로 가운데로)
@Composable
private fun OrderRowSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SkuadTypography.BodyStrong.lineHeight.value.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBox(SkeletonOrderNoWidth)
                SkeletonBox(SkeletonQuantityWidth)
            }
            SkeletonLine(SkeletonStatusWidth, SkuadTypography.Caption.lineHeight.value.dp)
            SkeletonLine(SkeletonMetaWidth, SkuadTypography.Small.lineHeight.value.dp)
        }
        LineDivider()
    }
}

@Composable
private fun SkeletonLine(width: Dp, lineHeight: Dp) {
    Box(
        modifier = Modifier.height(lineHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        SkeletonBox(width)
    }
}

@Preview
@Composable
private fun OrderListScreenPreview() {
    SkuadTheme {
        OrderListContent(
            orders = sampleOrderList(),
        )
    }
}

@Preview
@Composable
private fun OrderListEmptyPreview() {
    SkuadTheme {
        OrderListContent(
            orders = emptyList(),
        )
    }
}

@Preview
@Composable
private fun OrderListSkeletonPreview() {
    SkuadTheme {
        OrderListContent(
            orders = null,
        )
    }
}
