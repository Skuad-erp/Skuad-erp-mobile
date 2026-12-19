package com.webapp.skuad.ui.order

import kotlinx.coroutines.delay
import com.webapp.skuad.ui.component.SkuadToast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.RefreshOnReturnOrReconnect
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.component.row.ItemRowSkeleton
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ContentBottomPadding = 32.dp
private val SectionTopPadding = 20.dp
private val StepBarHeight = 6.dp
private val StepBarShape = RoundedCornerShape(3.dp)
private val QuantityColumnWidth = 56.dp
private val AmountColumnWidth = 96.dp
private val TotalDividerThickness = 2.dp
private const val SkeletonRowCount = 6
private const val ErrorToastMillis = 3000L
private val DateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")

private fun formatNumber(value: Number): String = NumberFormat.getIntegerInstance(Locale.KOREA).format(value)

// M-ORDER-DETAIL: 상태에 따라 단계 표시 · 정보 줄 · 표 · 하단 버튼이 바뀌는 한 화면
@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    onArrivalCheck: (orderNo: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OrderDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cancelError by viewModel.cancelError.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    // 취소 실패 안내는 잠깐 보여준 뒤 지움
    LaunchedEffect(cancelError) {
        if (cancelError != null) {
            delay(ErrorToastMillis)
            viewModel.clearCancelError()
        }
    }

    RefreshOnReturnOrReconnect(viewModel::load)

    Box(modifier = modifier) {

        when (val state = uiState) {
            is UiState.Success -> OrderDetailContent(
                order = state.data,
                onBack = onBack,
                onArrivalCheck = { onArrivalCheck(state.data.orderNo) },
                onCancel = viewModel::cancel,
                isRefreshing = isRefreshing,
                onRefresh = viewModel::refresh,
            )

            UiState.Loading -> OrderDetailContent(order = null, onBack = onBack)

            UiState.Empty, is UiState.Error -> ErrorScreen(onRetry = viewModel::load)
        }

        cancelError?.let {
            SkuadToast(
                text = it,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Spacing.md),
            )
        }
    }
}

@Composable
fun OrderDetailContent(
    order: OrderDetailData?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onArrivalCheck: () -> Unit = {},
    onCancel: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface),
    ) {
        TopBar(
            title = stringResource(R.string.order_detail_title),
            onBack = onBack,
        )

        if (order == null) {
            val loading = stringResource(R.string.loading)
            Column(Modifier.clearAndSetSemantics { contentDescription = loading }) {
                repeat(SkeletonRowCount) { ItemRowSkeleton() }
            }
            return@Column
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = Spacing.md, end = Spacing.md, bottom = ContentBottomPadding),
            ) {
                Header(order)
                Progress(order.status, order.canceledBeforeApproval)
                Info(order)
                LineDivider()
                Items(order)
                if (order.cancelable) {
                    Text(
                        text = stringResource(R.string.order_detail_cancel_notice),
                        style = SkuadTypography.Small,
                        color = SkuadTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.xs),
                    )
                    SkuadButton(
                        text = stringResource(R.string.order_detail_cancel),
                        onClick = { showCancelDialog = true },
                        variant = ButtonVariant.OutlineDanger,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 출고됨만 하단 고정 "도착 확인"
        if (order.status == OrderStatus.Shipped && order.myBranch) {
            SkuadButton(
                text = stringResource(R.string.order_detail_arrival_check),
                onClick = onArrivalCheck,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.md, top = Spacing.sm, bottom = Spacing.lg),
            )
        }
    }

    if (showCancelDialog && order?.cancelable == true) {
        SkuadDialog(
            title = stringResource(R.string.order_cancel_dialog_title),
            message = stringResource(
                R.string.order_cancel_dialog_body,
                order.orderNo,
                order.items.size,
                order.totalQuantity,
            ),
            type = DialogType.Destructive,
            confirmText = stringResource(R.string.order_detail_cancel),
            dismissText = stringResource(R.string.order_cancel_dialog_back),
            onConfirm = {
                showCancelDialog = false
                onCancel()
            },
            onDismiss = { showCancelDialog = false },
        )
    }
}

@Composable
private fun Header(order: OrderDetailData) {
    Column(
        modifier = Modifier.padding(top = Spacing.xxs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(
            text = order.orderNo,
            style = SkuadTypography.Title,
            color = SkuadTheme.colors.text,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = if (order.status == OrderStatus.Arrived) {
                stringResource(
                    R.string.order_detail_summary_arrived,
                    order.items.size,
                    order.totalQuantity,
                    order.totalReceived,
                )
            } else {
                stringResource(R.string.order_detail_summary, order.items.size, formatNumber(order.totalPrice))
            },
            style = SkuadTypography.BodyStrong,
            color = SkuadTheme.colors.textSecondary,
        )
    }
}

// 요청 → 승인 → 출고 → 도착 4칸. 반려,취소는 그 단계 자리에 빨갛게 표시
@Composable
private fun Progress(status: OrderStatus, canceledBeforeApproval: Boolean) {
    val colors = SkuadTheme.colors
    val current = when (status) {
        OrderStatus.Requested -> 0
        OrderStatus.Approved, OrderStatus.Rejected -> 1
        OrderStatus.Shipped -> 2
        // 승인 전에 취소했으면 승인 칸 자리에 "취소"
        OrderStatus.Canceled -> if (canceledBeforeApproval) 1 else 2
        OrderStatus.Arrived -> 3
    }
    val stopped = status == OrderStatus.Rejected || status == OrderStatus.Canceled
    val labels = listOf(
        R.string.order_step_request,
        when {
            status == OrderStatus.Rejected -> R.string.order_step_reject
            status == OrderStatus.Canceled && current == 1 -> R.string.order_step_cancel
            else -> R.string.order_step_approve
        },
        if (status == OrderStatus.Canceled && current == 2) R.string.order_step_cancel else R.string.order_step_ship,
        R.string.order_step_arrive,
    ).map { stringResource(it) }
    val currentLabel = labels[current]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.lg)
            // TalkBack은 4칸을 따로 읽지 않고 현재 단계만
            .clearAndSetSemantics { stateDescription = currentLabel },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        labels.forEachIndexed { index, label ->
            val isCurrent = index == current
            val accent = if (stopped && isCurrent) colors.danger else colors.primary
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(StepBarHeight)
                        .background(if (index <= current) accent else colors.divider, StepBarShape),
                )
                Text(
                    text = label,
                    style = if (isCurrent) SkuadTypography.BodyStrong else SkuadTypography.Caption,
                    color = when {
                        isCurrent -> accent
                        index < current -> colors.text
                        else -> colors.textSecondary
                    },
                )
            }
        }
    }
}

@Composable
private fun Info(order: OrderDetailData) {
    val colors = SkuadTheme.colors

    Column(modifier = Modifier.padding(top = SectionTopPadding, bottom = Spacing.xs)) {
        order.rejectReason?.let { InfoLine(R.string.order_detail_reject_reason, it, colors.danger) }
        order.canceledDate?.let { InfoLine(R.string.order_detail_canceled_at, it.format(DateFormat)) }
        InfoLine(R.string.order_detail_requester, order.requester)
        InfoLine(R.string.order_detail_requested_at, order.requestedDate.format(DateFormat))
        InfoLine(
            R.string.order_detail_urgency,
            stringResource(if (order.urgent) R.string.order_urgency_urgent else R.string.order_urgency_normal),
            if (order.urgent) colors.danger else colors.text,
        )
        if (order.status != OrderStatus.Arrived) {
            InfoLine(R.string.order_detail_desired_date, order.desiredDate.format(DateFormat))
        }
        order.shippedDate?.let { InfoLine(R.string.order_detail_shipped_at, it.format(DateFormat)) }
        order.arrivedDate?.let { InfoLine(R.string.order_detail_arrived_at, it.format(DateFormat)) }
        // 반려 · 취소는 보낼 일이 없어서 창고를 안 보여줌
        if (order.status != OrderStatus.Rejected && order.status != OrderStatus.Canceled) {
            order.fromWarehouse?.let { InfoLine(R.string.order_detail_from, it) }
            order.toWarehouse?.let { InfoLine(R.string.order_detail_to, it) }
        }
        order.memo?.let { InfoLine(R.string.order_detail_memo, it) }
    }
}

@Composable
private fun InfoLine(
    labelRes: Int,
    value: String,
    valueColor: Color = SkuadTheme.colors.text,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(labelRes),
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
        )
        Text(
            text = value,
            style = SkuadTypography.BodyStrong,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Items(order: OrderDetailData) {
    val colors = SkuadTheme.colors
    val arrived = order.status == OrderStatus.Arrived
    val lastWidth = if (arrived) QuantityColumnWidth else AmountColumnWidth

    Column(modifier = Modifier.padding(top = SectionTopPadding)) {
        TableRow(Modifier.padding(vertical = Spacing.xs)) {
            val style = SkuadTypography.Small
            Text(
                text = stringResource(R.string.order_detail_col_part),
                style = style,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Cell(
                stringResource(if (arrived) R.string.order_detail_col_sent else R.string.order_detail_col_quantity),
                QuantityColumnWidth,
                colors.textSecondary,
                small = true,
            )
            Cell(
                stringResource(if (arrived) R.string.order_detail_col_received else R.string.order_detail_col_amount),
                lastWidth,
                colors.textSecondary,
                small = true,
            )
        }
        LineDivider()

        order.items.forEachIndexed { index, item ->
            val short = item.quantity - (item.received ?: item.quantity)
            TableRow(Modifier.padding(vertical = Spacing.sm)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(text = item.name, style = SkuadTypography.Body, color = colors.text)
                    Text(
                        text = if (arrived) {
                            item.sku
                        } else {
                            stringResource(R.string.order_detail_part_meta, item.sku, formatNumber(item.unitPrice))
                        },
                        style = SkuadTypography.Small,
                        color = colors.textSecondary,
                    )
                }
                Cell(stringResource(R.string.order_quantity, item.quantity), QuantityColumnWidth, colors.text)
                if (arrived) {
                    Cell(
                        stringResource(R.string.order_quantity, item.received ?: item.quantity),
                        lastWidth,
                        if (short > 0) colors.warning else colors.text,
                        strong = short > 0,
                    )
                } else {
                    Cell(
                        stringResource(R.string.order_price, formatNumber(item.unitPrice.toLong() * item.quantity)),
                        lastWidth,
                        colors.text,
                        strong = true,
                    )
                }
            }
            if (index < order.items.lastIndex) LineDivider()
        }

        HorizontalDivider(thickness = TotalDividerThickness, color = colors.text)
        TableRow(Modifier.padding(top = Spacing.md, bottom = Spacing.sm)) {
            Text(
                text = stringResource(R.string.order_detail_total),
                style = SkuadTypography.BodyStrong,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Cell(
                stringResource(R.string.order_quantity, order.totalQuantity),
                QuantityColumnWidth,
                colors.text,
                strong = true,
            )
            Cell(
                if (arrived) {
                    stringResource(R.string.order_quantity, order.totalReceived)
                } else {
                    stringResource(R.string.order_price, formatNumber(order.totalPrice))
                },
                lastWidth,
                colors.text,
                strong = true,
            )
        }
        order.differenceReason?.let {
            Text(
                text = stringResource(R.string.order_detail_difference_reason, it),
                style = SkuadTypography.Small,
                color = colors.warning,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
        }
    }
}

@Composable
private fun TableRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun Cell(
    text: String,
    width: Dp,
    color: Color,
    strong: Boolean = false,
    small: Boolean = false,
) {
    Text(
        text = text,
        style = when {
            small -> SkuadTypography.Small
            strong -> SkuadTypography.BodyStrong
            else -> SkuadTypography.Body
        },
        color = color,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun DetailPreview(order: OrderDetailData?) {
    SkuadTheme {
        OrderDetailContent(order = order, onBack = {})
    }
}

@Preview
@Composable
private fun OrderDetailApprovedPreview() = DetailPreview(sampleOrderDetail("SO-2026-0004"))

@Preview
@Composable
private fun OrderDetailShippedPreview() = DetailPreview(sampleOrderDetail("SO-2026-0003"))

@Preview
@Composable
private fun OrderDetailArrivedPreview() = DetailPreview(sampleOrderDetail("SO-2026-0002"))

@Preview
@Composable
private fun OrderDetailRejectedPreview() = DetailPreview(
    sampleOrderDetail("SO-2026-0014")?.copy(
        status = OrderStatus.Rejected,
        rejectReason = "같은 부품의 발주가 이미 진행 중이에요",
    ),
)
