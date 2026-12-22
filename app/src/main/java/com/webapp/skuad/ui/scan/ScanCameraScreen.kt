package com.webapp.skuad.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.ui.common.UiState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import com.webapp.skuad.domain.arrival.isConfirmable
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadToast
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.scan.arrival.ArrivalChecklist
import com.webapp.skuad.ui.scan.arrival.ArrivalConfirmFlow
import com.webapp.skuad.ui.scan.arrival.ArrivalNotInOrderSheet
import com.webapp.skuad.ui.scan.arrival.ArrivalQuantitySheet
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ScanCameraScreen(
    scanMode: ScanMode,
    onBack: () -> Unit,
    onManualInputClick: () -> Unit,
    pickedSku: String?, // 코드 직접 입력에서 고른 부품
    onPickedSkuHandled: () -> Unit,
    onUsageScanned: (sku: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanCameraViewModel = hiltViewModel(),
) {
    val savedTotals by viewModel.totals.collectAsStateWithLifecycle()
    val totals = savedTotals.orEmpty()
    val ordersState by viewModel.orders.collectAsStateWithLifecycle()
    val ordersLoaded = ordersState is UiState.Success
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val restoredAt by viewModel.restoredAt.collectAsStateWithLifecycle()
    var confirming by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(TOAST_MILLIS)
            toast = null
        }
    }
    val confirmedText = stringResource(R.string.scan_in_toast)
    val savedText = stringResource(R.string.scan_in_toast_saved)
    var sheetSku by rememberSaveable { mutableStateOf<String?>(null) }
    var noStockSku by rememberSaveable { mutableStateOf<String?>(null) } // 현장 사용: 재고 0인 부품을 스캔함
    // 현장 사용: 스캔이든 코드 검색이든 재고가 있는 부품만 사용 확인으로 보냄
    var noStockName by remember { mutableStateOf<String?>(null) }
    val stockFailedText = stringResource(R.string.scan_stock_failed)
    val inactiveText = stringResource(R.string.scan_item_inactive)
    val scope = rememberCoroutineScope()
    fun openUsage(sku: String) {
        scope.launch {
            when (val r = viewModel.skuStock(sku)) {
                is ApiResult.Success -> if (!r.data.active) {
                    noStockSku = null
                    toast = inactiveText
                } else if (r.data.quantity > 0) {
                    noStockSku = null
                    onUsageScanned(sku)
                } else {
                    noStockName = r.data.name
                    noStockSku = sku
                }
                // 서버에 없는 부품이면 재고 없음, 연결이 안 되면 재고를 모른 채 입력으로(등록은 임시 저장), 그 밖의 실패는 알림
                is ApiResult.Failure -> if (r.code == 404) {
                    noStockName = null
                    noStockSku = sku
                } else if (r.code == null) {
                    noStockSku = null
                    onUsageScanned(sku)
                } else {
                    toast = stockFailedText
                }
            }
        }
    }
    LaunchedEffect(pickedSku) {
        if (pickedSku != null) {
            if (scanMode == ScanMode.Arrival) sheetSku = pickedSku else openUsage(pickedSku)
            onPickedSkuHandled()
        }
    }

    //Content
    Box(modifier = modifier) {
        ScanCameraContent(
            scanMode = scanMode,
            onBack = onBack,
            onManualInputClick = onManualInputClick,
            cameraPaused = sheetSku != null || confirming,
            onScanned = { sku ->
                if (scanMode == ScanMode.Arrival) {
                    if (sheetSku == null && !confirming && ordersLoaded) sheetSku = sku // 시트가 열려 있거나 발주를 못 불러왔으면 무시
                } else {
                    openUsage(sku)
                }
            },
            noStock = noStockSku?.let { sku ->
                NoStockState(sku, noStockName)
            },
            arrival = if (scanMode == ScanMode.Arrival) {
                ArrivalState(
                    orders = orders,
                    loading = ordersState is UiState.Loading,
                    failed = ordersState is UiState.Error,
                    onRetry = viewModel::loadOrders,
                    totals = totals,
                    restoredAt = restoredAt,
                    onLineClick = { sheetSku = it },
                    onConfirm = { confirming = true },
                )
            } else {
                null
            },
        )
        toast?.let {
            SkuadToast(
                text = it,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Spacing.md),
            )
        }
    }

    // 저장 기록을 읽기 전에 열면 출고 수량이 채워져 기록을 덮어쓸 수 있음
    sheetSku?.takeIf { savedTotals != null && ordersLoaded }?.let { sku ->
        val lines = orders.flatMap { it.lines }.filter { it.sku == sku }
        if (lines.isEmpty()) {
            // 조회가 끝나기 전, 또는 없는 부품이면 null(코드만 보임)
            val partName by produceState<String?>(null, sku) { value = viewModel.partName(sku) }
            ArrivalNotInOrderSheet(
                name = partName,
                sku = sku,
                onClose = { sheetSku = null },
            )
        } else {
            ArrivalQuantitySheet(
                sku = sku,
                orders = orders,
                totals = totals,
                onRecord = {
                    viewModel.record(sku, it)
                    sheetSku = null
                },
                onClose = { sheetSku = null },
            )
        }
    }

    if (confirming) {
        ArrivalConfirmFlow(
            orders = orders,
            totals = totals,
            onConfirm = viewModel::confirm,
            onFinished = { confirmed, saved ->
                confirming = false
                if (confirmed.isNotEmpty()) {
                    toast = listOfNotNull(
                        confirmedText.format(confirmed.joinToString()),
                        saved.takeIf { it.isNotEmpty() }
                            ?.let { savedText.format(it.joinToString()) },
                    ).joinToString(" ")
                }
            },
        )
    }
}

// 도착 확인에서만 쓰는 카메라 아래 목록
data class ArrivalState(
    val orders: List<ArrivalOrder>,
    val loading: Boolean = false, // 출고된 발주를 불러오는 중
    val failed: Boolean = false, // 불러오지 못함
    val onRetry: () -> Unit = {},
    val totals: Map<String, Int>,
    val restoredAt: Long?, // 저장해 둔 기록을 불러왔으면 그 시각
    val onLineClick: (sku: String) -> Unit,
    val onConfirm: () -> Unit,
)

@Composable
fun ScanCameraContent(
    scanMode: ScanMode,
    onBack: () -> Unit,
    onManualInputClick: () -> Unit,
    modifier: Modifier = Modifier,
    onScanned: (String) -> Unit = {},
    cameraPaused: Boolean = false,
    arrival: ArrivalState? = null,
    noStock: NoStockState? = null,
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
    ) {

        //헤더
        TopBar(
            title = stringResource(if (scanMode == ScanMode.Arrival) R.string.home_arrival_check else R.string.home_usage_check),
            onBack = onBack,
            trailing = {
                //직접 입력
                SkuadButton(
                    text = stringResource(R.string.scan_manual_input),
                    onClick = onManualInputClick,
                    variant = ButtonVariant.Outline,
                    icon = R.drawable.ic_keyboard,
                    modifier = Modifier
                        .padding(vertical = Spacing.xs),
                )
            }
        )

        //안내
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (scanMode == ScanMode.Arrival) SkuadTheme.colors.primary
                    else SkuadTheme.colors.usage
                )
                .heightIn(min = 40.dp)
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {

            Icon(
                painter = painterResource(
                    if (scanMode == ScanMode.Arrival) R.drawable.ic_arrival
                    else R.drawable.ic_use
                ),
                contentDescription = null,
                tint = SkuadTheme.colors.onPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(if (scanMode == ScanMode.Arrival) R.string.home_arrival_check else R.string.home_usage_check),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.BodyStrong
            )
            Text(
                text = "· " + stringResource(if (scanMode == ScanMode.Arrival) R.string.scan_arrival_subtitle else R.string.scan_usage_subtitle),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Caption
            )
        }

        // 카메라: 현장 사용은 남는 높이를 쓰고, 도착 확인은 아래 목록 자리를 남김
        Column(modifier = if (arrival == null) Modifier.weight(1f) else Modifier) {
            ScanCameraView(
                compact = arrival != null,
                modifier = Modifier.weight(1f, fill = false), // 작은 화면에서는 줄어들게
                onScanned = onScanned,
                paused = cameraPaused,
            )
        }

        if (scanMode == ScanMode.Usage) {
            noStock?.let { NoStockNotice(it) }
        }

        if (arrival != null) {
            arrival.restoredAt?.let {
                Text(
                    text = stringResource(R.string.scan_in_restored, formatSavedAt(it)),
                    style = SkuadTypography.Caption,
                    color = SkuadTheme.colors.textSecondary,
                    modifier = Modifier.padding(
                        start = Spacing.md,
                        end = Spacing.md,
                        top = Spacing.sm
                    ),
                )
            }
            when {
                arrival.failed -> Box(Modifier.weight(1f)) { ErrorScreen(onRetry = arrival.onRetry) }

                arrival.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                else -> ArrivalChecklist(
                    orders = arrival.orders,
                    totals = arrival.totals,
                    onLineClick = arrival.onLineClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }



        if (arrival != null) {
            val allocation = allocate(arrival.orders, arrival.totals)
            SkuadButton(
                text = stringResource(R.string.scan_in_confirm_title),
                onClick = arrival.onConfirm,
                enabled = arrival.orders.any { it.isConfirmable(allocation[it.orderNo].orEmpty(), arrival.totals) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md)
                    .padding(bottom = Spacing.md),
            )
        }
    }
}

private const val TOAST_MILLIS = 3_000L

// 현장 사용: 스캔한 부품의 지점 재고가 0일 때 카메라 아래 안내. name은 모르면 null
data class NoStockState(val sku: String, val name: String?)

@Composable
private fun NoStockNotice(state: NoStockState) {
    val colors = SkuadTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .padding(top = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            stringResource(R.string.scan_code),
            style = SkuadTypography.Caption,
            color = colors.textSecondary
        )
        Text(state.sku, style = SkuadTypography.Heading)
        Text(
            text = stringResource(R.string.scan_no_stock_title),
            style = SkuadTypography.BodyStrong,
            color = colors.danger,
            modifier = Modifier.padding(top = Spacing.sm),
        )
        Text(
            text = stringResource(R.string.scan_no_stock_body, state.name ?: state.sku),
            style = SkuadTypography.Caption,
            color = colors.textSecondary,
        )
    }
}

private fun formatSavedAt(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))

@Preview(name = "도착 확인")
@Composable
private fun ScanCameraArrivalPreview() {
    SkuadTheme {
        ScanCameraContent(
            scanMode = ScanMode.Arrival,
            onBack = {},
            onManualInputClick = {},
        )
    }
}


@Preview(name = "현장 사용")
@Composable
private fun ScanCameraUsagePreview() {
    SkuadTheme {
        ScanCameraContent(
            scanMode = ScanMode.Usage,
            onBack = {},
            onManualInputClick = {},
        )
    }
}
