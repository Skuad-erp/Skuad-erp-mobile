package com.webapp.skuad.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import com.webapp.skuad.ui.component.row.StockHistoryRow
import com.webapp.skuad.ui.component.header.SectionHeader
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.webapp.skuad.ui.theme.Radius
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.webapp.skuad.ui.component.row.ItemRowSkeleton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ActionCard
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.component.header.AppHeader
import com.webapp.skuad.ui.component.row.MenuRow
import com.webapp.skuad.ui.scan.ScanMode
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-HOME: 도착 대기 · 안전재고 미만 요약, 바로가기, 최근 활동
@Composable
fun HomeScreen(
    onArrivalCheckClick: (ScanMode) -> Unit,
    onStockSearchClick: () -> Unit,
    onStockHistoryClick: () -> Unit,
    onOrderRequestClick: () -> Unit,
    onMyPageClick: () -> Unit,
    onDraftsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val draftCount by viewModel.draftCount.collectAsStateWithLifecycle()
    when (val state = uiState) {
        is UiState.Success -> HomeContent(
            homeSummary = state.data,
            isOnline = isOnline,
            draftCount = draftCount,
            onArrivalCheckClick = onArrivalCheckClick,
            onStockSearchClick = onStockSearchClick,
            onStockHistoryClick = onStockHistoryClick,
            onOrderRequestClick = onOrderRequestClick,
            onMyPageClick = onMyPageClick,
            onDraftsClick = onDraftsClick,
            modifier = modifier,
        )

        UiState.Loading -> HomeContent(
            homeSummary = null,
            isOnline = isOnline,
            draftCount = draftCount,
            onArrivalCheckClick = onArrivalCheckClick,
            onStockSearchClick = onStockSearchClick,
            onStockHistoryClick = onStockHistoryClick,
            onOrderRequestClick = onOrderRequestClick,
            onMyPageClick = onMyPageClick,
            onDraftsClick = onDraftsClick,
            modifier = modifier,
        )

        is UiState.Error -> ErrorScreen(onRetry = viewModel::load, modifier = modifier)
        UiState.Empty -> Unit // 홈 요약은 항상 값이 있어 비는 경우 없음
    }
}

@Composable
fun HomeContent(
    homeSummary: HomeSummary?,
    isOnline: Boolean,
    draftCount: Int,
    onArrivalCheckClick: (ScanMode) -> Unit,
    onStockSearchClick: () -> Unit,
    onStockHistoryClick: () -> Unit,
    onOrderRequestClick: () -> Unit,
    onMyPageClick: () -> Unit,
    onDraftsClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
            .verticalScroll(rememberScrollState()) // 네트워크 띠에 밀려도 잘리지 않게
    ) {

        Row (
        ) {
            AppHeader(
                title = homeSummary?.let { stringResource(R.string.home_greeting, it.userName) }
                    ?: "",
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onMyPageClick,
                modifier = Modifier
                    .padding(end = Spacing.md)
                    .align(alignment = Alignment.CenterVertically),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_my),
                    contentDescription = stringResource(R.string.nav_mypage),
                    tint = SkuadTheme.colors.textSecondary,
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = Spacing.md)
        ) {
            if (draftCount > 0 && isOnline) {
                SummaryRow(
                    label = stringResource(R.string.home_drafts, draftCount),
                    value = stringResource(R.string.home_drafts_view),
                    color = SkuadTheme.colors.primary,
                    labelStyle = SkuadTypography.BodyStrong,
                    onClick = onDraftsClick,
                )
            }
            /*SummaryRow(
                label = stringResource(R.string.home_arrival_pending),
                value = homeSummary?.let {
                    it.arrivalPendingCount?.let { count -> stringResource(R.string.home_count, count) }
                        ?: if (it.arrivalPendingFailed) "-" else null
                },
                color = SkuadTheme.colors.primary,
                onClick = onOrderRequestClick,
            )
            SummaryRow(
                label = stringResource(R.string.home_shortage),
                // 부족(0 < 현재고 < 안전재고)과 품절(0)은 겹치지 않아 더해서 보여줌
                value = homeSummary?.let {
                    val count = it.shortageCount?.let { shortage -> shortage + (it.outOfStockCount ?: 0) }
                    count?.let { total -> stringResource(R.string.home_count, total) }
                        ?: if (it.stockSummaryFailed) "-" else null
                },
                color = SkuadTheme.colors.warning,
                onClick = onStockSearchClick,
            )*/

            Row(
                modifier = Modifier.padding(vertical = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs), // 디자인 간격 8dp
            ) {
                ActionCard(
                    title = stringResource(R.string.home_arrival_check),
                    description = stringResource(R.string.home_arrival_check_desc),
                    icon = R.drawable.ic_arrival,
                    color = SkuadTheme.colors.primary,
                    onClick = { onArrivalCheckClick(ScanMode.Arrival) },
                    modifier = Modifier.weight(1f),
                )
                ActionCard(
                    title = stringResource(R.string.home_usage_check),
                    description = stringResource(R.string.home_usage_check_desc),
                    icon = R.drawable.ic_use,
                    color = SkuadTheme.colors.usage,
                    onClick = { onArrivalCheckClick(ScanMode.Usage) },
                    modifier = Modifier.weight(1f),
                )
            }

            LineDivider()
            MenuRow(
                title = stringResource(R.string.home_order_request),
                onClick = onOrderRequestClick,
                minHeight = MenuRowHeight,
            )
            MenuRow(
                title = stringResource(R.string.home_stock_search),
                onClick = onStockSearchClick,
                minHeight = MenuRowHeight,
            )
        }

        // SectionHeader · StockHistoryRow는 자체 좌우 여백이 있어서 바깥에 둠
        SectionHeader(
            title = stringResource(R.string.home_recent_activity),
            modifier = Modifier.padding(top = Spacing.xl),
            trailingText = stringResource(R.string.home_more),
            onTrailingClick = onStockHistoryClick,
        )
        // 요약 전체나 최근 이력을 불러오는 동안은 막대만
        if (homeSummary == null || (homeSummary.recentActivities == null && !homeSummary.recentActivitiesFailed)) {
            val loading = stringResource(R.string.loading)
            Column(Modifier.clearAndSetSemantics { contentDescription = loading }) {
                repeat(RecentSkeletonCount) { ItemRowSkeleton() }
            }
        }
        if (homeSummary?.recentActivitiesFailed == true) {
            Text(
                text = stringResource(R.string.home_recent_failed),
                style = SkuadTypography.Caption,
                color = SkuadTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.lg),
            )
        }
        homeSummary?.recentActivities?.let { activities ->
            if (activities.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_recent_empty),
                    style = SkuadTypography.Caption,
                    color = SkuadTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.lg),
                )
            } else {
                activities.forEach { activity ->
                    StockHistoryRow(
                        time = activity.time,
                        title = stringResource(
                            R.string.home_activity_title,
                            activity.type,
                            activity.partName
                        ),
                        subtitle = activity.partCode,
                        quantity = activity.quantity,
                    )
                }
            }
        }
    }
}

private const val RecentSkeletonCount = 3
private val SummaryCountSkeletonWidth = 28.dp
private val MenuRowHeight = 56.dp

@Composable
private fun SummaryRow(
    label: String,
    value: String?, // null이면 로딩 중 → 막대 표시
    color: Color,
    onClick: () -> Unit,
    labelStyle: TextStyle = SkuadTypography.Body,
) {

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = value != null, role = Role.Button, onClick = onClick)
                .padding(vertical = Spacing.sm), // 라벨이 두 줄이 돼도 위아래 여백 유지
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = labelStyle, modifier = Modifier.weight(1f))
            if (value != null) {
                Text(
                    text = value,
                    style = SkuadTypography.BodyStrong,
                    color = color,
                )
            } else {
                SkeletonBox(SummaryCountSkeletonWidth)
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = color,
            )
        }
        LineDivider()
    }
}


@Preview
@Composable
private fun HomeScreenPreview() {
    SkuadTheme {
        HomeContent(
            isOnline = true,
            draftCount = 3,
            onArrivalCheckClick = {},
            onStockSearchClick = {},
            onStockHistoryClick = {},
            onOrderRequestClick = {},
            onMyPageClick = {},
            onDraftsClick = {},
            modifier = Modifier,
            homeSummary = HomeSummary(
                userName = "정민수",
                arrivalPendingCount = 2,
                shortageCount = 5,
                outOfStockCount = 1,
                recentActivities = listOf<StockActivity>(
                    StockActivity(
                        time = "10:24",
                        type = "입고",
                        partName = "브레이크 패드(앞)",
                        partCode = "BRK-PAD-F-01",
                        quantity = "+30 EA"
                    ),
                    StockActivity(
                        time = "10:34",
                        type = "입고",
                        partName = "브레이크 패드(뒤)",
                        partCode = "BRK-PAD-B-01",
                        quantity = "+20 EA"
                    ),
                )
            )
        )
    }
}
