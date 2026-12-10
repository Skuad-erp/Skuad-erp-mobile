package com.webapp.skuad.ui.home

import androidx.compose.foundation.background
import com.webapp.skuad.ui.component.row.StockHistoryRow
import com.webapp.skuad.ui.component.header.SectionHeader
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Divider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.component.header.AppHeader
import com.webapp.skuad.ui.component.row.MenuRow
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-HOME: 도착 대기 · 안전재고 미만 요약, 바로가기, 최근 활동
@Composable
fun HomeScreen(
    onArrivalCheckClick: () -> Unit,
    onStockSearchClick: () -> Unit,
    onStockHistoryClick: () -> Unit,
    onOrderRequestClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    when (val state = uiState) {
        is UiState.Success -> HomeContent(
            homeSummary = state.data,
            isOnline = isOnline,
            onArrivalCheckClick = onArrivalCheckClick,
            onStockSearchClick = onStockSearchClick,
            onStockHistoryClick = onStockHistoryClick,
            onOrderRequestClick = onOrderRequestClick,
            modifier = modifier,
        )

        UiState.Loading -> HomeContent(
            homeSummary = null,
            isOnline = isOnline,
            onArrivalCheckClick = onArrivalCheckClick,
            onStockSearchClick = onStockSearchClick,
            onStockHistoryClick = onStockHistoryClick,
            onOrderRequestClick = onOrderRequestClick,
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
    onArrivalCheckClick: () -> Unit,
    onStockSearchClick: () -> Unit,
    onStockHistoryClick: () -> Unit,
    onOrderRequestClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
            .verticalScroll(rememberScrollState()) // 네트워크 띠에 밀려도 잘리지 않게
    ) {

        AppHeader(
            title = homeSummary?.let { stringResource(R.string.home_greeting, it.userName) } ?: "",
            subtitle = homeSummary?.let { "${it.branchName} · ${it.branchCode}" },
            isLoading = homeSummary == null,
        )

        Column(
            modifier = Modifier.padding(horizontal = Spacing.md)
        ) {
            homeSummary?.savedArrivalOrderNo?.takeIf { isOnline }?.let { orderNo ->
                SummaryRow(
                    label = stringResource(R.string.home_saved_arrival, orderNo),
                    value = stringResource(R.string.home_saved_arrival_continue),
                    color = SkuadTheme.colors.primary,
                    labelStyle = SkuadTypography.BodyStrong,
                    onClick = { /*TODO: 저장한 도착 기록 확정 화면으로*/ },
                )
            }
            SummaryRow(
                label = stringResource(R.string.home_arrival_pending),
                value = homeSummary?.arrivalPendingCount?.let { stringResource(R.string.home_count, it) },
                color = SkuadTheme.colors.primary,
                onClick = { /*TODO*/ }
            )
            SummaryRow(
                label = stringResource(R.string.home_shortage),
                value = homeSummary?.shortageCount?.let { stringResource(R.string.home_count, it) },
                color = SkuadTheme.colors.warning,
                onClick = {/*TODO*/ }
            )
            SummaryRow(
                label = stringResource(R.string.home_out_of_stock),
                value = homeSummary?.outOfStockCount?.let { stringResource(R.string.home_count, it) },
                color = SkuadTheme.colors.danger,
                onClick = {/*TODO*/ }
            )

            Column(
                modifier = Modifier.padding(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                ActionCard(
                    title = stringResource(R.string.home_arrival_check),
                    description = stringResource(R.string.home_arrival_check_desc),
                    onClick = onArrivalCheckClick,
                    fill = true,
                )
                ActionCard(
                    title = stringResource(R.string.home_order_request),
                    description = stringResource(R.string.home_order_request_desc),
                    onClick = onOrderRequestClick,
                )
            }

            LineDivider()
            MenuRow(
                title = stringResource(R.string.home_stock_search),
                onClick = onStockSearchClick,
            )
            MenuRow(
                title = stringResource(R.string.home_stock_history),
                onClick = onStockHistoryClick,
            )
        }

        // SectionHeader · StockHistoryRow는 자체 좌우 여백이 있어서 바깥에 둠
        SectionHeader(
            title = stringResource(R.string.home_recent_activity),
            modifier = Modifier.padding(top = Spacing.xs),
            trailingText = stringResource(R.string.home_more),
            onTrailingClick = { /*TODO*/ },
        )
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
                        title = stringResource(R.string.home_activity_title, activity.type, activity.partName),
                        subtitle = activity.partCode,
                        quantity = activity.quantity,
                    )
                }
            }
        }
    }
}

private val SummaryCountSkeletonWidth = 28.dp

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

@Composable
private fun ActionCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false, // true: 남색 채움(도착 확인) / false: 테두리(발주 요청)
) {
    val colors = SkuadTheme.colors
    val titleColor = if (fill) colors.onPrimary else colors.primary
    val descriptionColor = if (fill) colors.onPrimarySecondary else colors.textSecondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.shape)
            .background(if (fill) colors.primary else colors.surface)
            .border(Divider.thickness, colors.primary, Radius.shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = ActionCardHorizontalPadding, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(text = title, style = SkuadTypography.Heading, color = titleColor)
        Text(text = description, style = SkuadTypography.Caption, color = descriptionColor)
    }
}

private val ActionCardHorizontalPadding = 20.dp

@Preview
@Composable
private fun HomeScreenPreview() {
    SkuadTheme {
        HomeContent(
            isOnline = true,
            onArrivalCheckClick = {},
            onStockSearchClick = {},
            onStockHistoryClick = {},
            onOrderRequestClick = {},
            modifier = Modifier,
            homeSummary = HomeSummary(
                userName = "정민수",
                branchName = "서울 강남지점",
                branchCode = "GN01",
                arrivalPendingCount = 2,
                shortageCount = 5,
                outOfStockCount = 1,
                savedArrivalOrderNo = "SO-2026-0003",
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
