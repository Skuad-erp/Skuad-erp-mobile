package com.webapp.skuad.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import kotlinx.coroutines.flow.filter
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.webapp.skuad.ui.component.header.AppHeader
import com.webapp.skuad.ui.component.row.ItemRow
import com.webapp.skuad.ui.component.row.ItemRowSkeleton
import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.launch

// M-INVENTORY: 재고 조회 (검색, 전체 · 부족 · 없음 탭)
@Composable
fun StockScreen(
    modifier: Modifier = Modifier,
    viewModel: StockViewModel = hiltViewModel(),
    onShowAllHistory: (sku : String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val detail by viewModel.detail.collectAsStateWithLifecycle()

    RefreshOnReturnOrReconnect(viewModel::refreshIfNeeded)

    when (val state = uiState) {
        is UiState.Success -> StockContent(
            tabs = state.data,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onShowAllHistory = onShowAllHistory,
            onLoadMore = viewModel::loadMore,
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            detail = detail,
            onOpenDetail = viewModel::openDetail,
            onRetryDetail = viewModel::retryDetail,
            onCloseDetail = viewModel::closeDetail,
            modifier = modifier,
        )

        UiState.Loading -> StockContent(
            tabs = null,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onShowAllHistory = onShowAllHistory,
            modifier = modifier,
        )

        is UiState.Error -> ErrorScreen(onRetry = viewModel::load, modifier = modifier)
        UiState.Empty -> Unit
    }

}

private val EmptyStateTopPadding = 89.dp // Figma 8:885 탭 아래 ~ 안내 문구

@Composable
fun StockContent(
    tabs: StockTabs?,
    query: String,
    onQueryChange: (String) -> Unit,
    onShowAllHistory: (sku: String) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: (filter: StockStatus?, retry: Boolean) -> Unit = { _, _ -> },
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    detail: UiState<StockDetail>? = null,
    onOpenDetail: (sku: String, warehouseCode: String) -> Unit = { _, _ -> },
    onRetryDetail: () -> Unit = {},
    onCloseDetail: () -> Unit = {},
) {

    // 탭 순서 = 페이지 순서. 선택된 탭은 pagerState가 기억 (스와이프 · 탭 클릭 둘 다 여기로)
    val filters = StockFilters
    val pagerState = rememberPagerState { filters.size }
    val scope = rememberCoroutineScope()
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val focusManager = LocalFocusManager.current

    // 좌우로 탭을 넘기면(스와이프 · 탭 클릭 둘 다) 키보드 닫기. pagerState는 하나라 페이지 밖에 한 번만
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
            }
    ) {

        AppHeader(title = stringResource(R.string.nav_stock))

        Column(
            modifier = Modifier.padding(horizontal = Spacing.md)
        ) {

            SkuadTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.padding(bottom = Spacing.md),
                placeholder = stringResource(R.string.stock_search_placeholder),
                // 입력했을 때만 "지우기" 표시
                trailing = if (query.isEmpty()) null else {
                    {
                        // padding을 clickable 뒤에 둬서 여백까지 눌리는 영역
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
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                }
                )
            )

            FilterTabs(
                tabs = listOf(
                    // 로딩 중(tabs == null)엔 건수 null → 숫자 없이 라벨만. 건수는 서버가 준 탭별 전체 건수
                    FilterTab(
                        null,
                        stringResource(R.string.stock_filter_all),
                        tabs?.pages?.get(null)?.totalCount),
                    FilterTab(
                        StockStatus.Low,
                        stringResource(R.string.stock_low),
                        tabs?.pages?.get(StockStatus.Low)?.totalCount,
                        SkuadTheme.colors.warning,
                    ),
                    FilterTab(
                        StockStatus.Out,
                        stringResource(R.string.stock_out),
                        tabs?.pages?.get(StockStatus.Out)?.totalCount,
                        SkuadTheme.colors.danger,
                    ),
                ),
                selected = filters[pagerState.currentPage],
                onSelected = { filter ->
                    scope.launch { pagerState.animateScrollToPage(filters.indexOf(filter)) }
                },
            )
        }

        // 페이지마다 LazyColumn이 따로라 탭별 스크롤 위치 유지
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val filter = filters[page]
            val tabPage = tabs?.pages?.get(filter)

            if (tabPage == null) {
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
            } else if (tabPage.items.isEmpty()) {
                // 비어 있어도 당겨서 새로고침 되도록 스크롤 가능한 Box 안에 둠
                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                EmptyState(
                    title = stringResource(R.string.stock_empty_title),
                    description = stringResource(R.string.stock_empty_desc),
                    modifier = Modifier.padding(
                        top = EmptyStateTopPadding,
                        start = Spacing.md,
                        end = Spacing.md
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
                // 목록이 늘어날 때마다 다시 시작해, 늘어난 뒤에도 끝에 가까우면 이어서 불러옴
                LaunchedEffect(listState, tabPage.items.size, tabPage.isLoadingMore) {
                    snapshotFlow {
                        val info = listState.layoutInfo
                        (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LoadMoreThreshold
                    }.filter { it }.collect { currentOnLoadMore(filter, false) }
                }
                // ItemRow는 자체 좌우 여백이 있어서 바깥 padding Column 밖에 둠
                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = tabPage.items,
                        key = { it.key },
                    ) { item ->
                        ItemRow(
                            title = item.itemName,
                            subtitle = if (item.active) item.sku else stringResource(R.string.item_inactive_meta, item.sku),
                            trailingValue = amountText(item.amount, null), // 목록 응답에 단위가 없음
                            status = item.amountState,
                            onClick = {
                                focusManager.clearFocus()
                                onOpenDetail(item.sku, item.warehouseCode)
                            },
                        )
                        LineDivider(modifier = Modifier.padding(horizontal = Spacing.md))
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

    detail?.let {
        StockDetailStateSheet(
            detail = it,
            onClose = onCloseDetail,
            onRetry = onRetryDetail,
            onShowAllHistory = { sku ->
                onCloseDetail() // 안 닫으면 뒤로 왔을 때 시트가 다시 열림
                onShowAllHistory(sku)
            },
        )
    }
}

private const val SkeletonRowCount = 6
private const val LoadMoreThreshold = 3 // 목록 끝에서 이만큼 남으면 다음 페이지를 불러옴

// 프리뷰와 도착·사용 스캔 화면이 같이 쓰는 샘플 (Figma M-INVENTORY 8:827). 스캔이 재고 API로 바뀌기 전까지 유지
internal val SampleStockData = StockData(
    stockItem = listOf(
        StockItem(
            sku = "BRK-PAD-F-01",
            itemName = "브레이크 패드 (앞)",
            amount = 12,
            amountState = StockStatus.Low
        ),
        StockItem(sku = "FLT-AIR-01", itemName = "에어필터", amount = 3, amountState = StockStatus.Low),
        StockItem(
            sku = "WPR-BLD-600",
            itemName = "와이퍼 블레이드 600mm",
            amount = 18,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "FLT-OIL-01",
            itemName = "오일필터",
            amount = 54,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "ELC-RLY-12V",
            itemName = "릴레이 12V",
            amount = 0,
            amountState = StockStatus.Out
        ),
        StockItem(
            sku = "CLT-2L-01",
            itemName = "냉각수 2L",
            amount = 9,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "CLT-2L-02",
            itemName = "냉각수 2L",
            amount = 9,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "CLT-2L-03",
            itemName = "냉각수 2L",
            amount = 9,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "CLT-2L-04",
            itemName = "냉각수 2L",
            amount = 9,
            amountState = StockStatus.Normal
        ),
        StockItem(
            sku = "CLT-2L-05",
            itemName = "냉각수 2L",
            amount = 9,
            amountState = StockStatus.Normal
        ),
    ),
)

@Preview
@Composable
private fun StockScreenEmptyPreview() {
    SkuadTheme {
        StockContent(
            tabs = StockData(emptyList()).toTabs(),
            query = "타이밍 벨트",
            onQueryChange = {},
            onShowAllHistory = {},
        )
    }
}

@Preview
@Composable
private fun StockScreenPreview() {
    SkuadTheme {
        StockContent(
            tabs = SampleStockData.toTabs(),
            query = "",
            onQueryChange = {},
            onShowAllHistory = {},
        )
    }
}

@Preview
@Composable
private fun StockScreenSkeletonPreview() {
    SkuadTheme {
        StockContent(
            tabs = null,
            query = "",
            onQueryChange = {},
            onShowAllHistory = {},
        )
    }
}
// 프리뷰용: 샘플 목록을 탭별로 나눔
private fun StockData.toTabs() = StockTabs(
    StockFilters.associateWith { filter ->
        val list = stockItem.filter { filter == null || it.amountState == filter }
        StockTabPage(list, totalCount = list.size, page = 1, totalPages = 1)
    },
)
