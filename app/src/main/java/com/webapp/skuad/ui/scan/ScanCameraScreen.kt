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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.domain.arrival.allocate
import com.webapp.skuad.domain.arrival.isConfirmable
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadToast
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.order.SamplePartOptions
import com.webapp.skuad.ui.scan.arrival.ArrivalChecklist
import com.webapp.skuad.ui.scan.arrival.ArrivalConfirmFlow
import com.webapp.skuad.ui.scan.arrival.ArrivalNotInOrderSheet
import com.webapp.skuad.ui.scan.arrival.ArrivalQuantitySheet
import com.webapp.skuad.ui.stock.SampleStockData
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
    val orders by viewModel.orders.collectAsStateWithLifecycle()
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
    fun openUsage(sku: String) {
        // shortcut: 샘플 재고로 확인(목록에 없으면 재고 없음), 재고 API 연결 시 서버 조회로 교체
        val amount = SampleStockData.stockItem.firstOrNull { it.sku == sku }?.amount ?: 0
        if (amount > 0) {
            noStockSku = null
            onUsageScanned(sku)
        } else {
            noStockSku = sku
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
                    if (sheetSku == null && !confirming) sheetSku = sku // 시트가 열려 있으면 무시
                } else {
                    openUsage(sku)
                }
            },
            onTempUsageClick = {
                noStockSku = null
                onUsageScanned(SamplePartOptions.first().sku)
            },
            onTempNoStockClick = { noStockSku = TEMP_NO_STOCK_SKU },
            noStock = noStockSku?.let { sku ->
                NoStockState(
                    sku,
                    SampleStockData.stockItem.firstOrNull { it.sku == sku }?.itemName
                )
            },
            arrival = if (scanMode == ScanMode.Arrival) {
                ArrivalState(
                    orders = orders,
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
    sheetSku?.takeIf { savedTotals != null }?.let { sku ->
        val lines = orders.flatMap { it.lines }.filter { it.sku == sku }
        if (lines.isEmpty()) {
            ArrivalNotInOrderSheet(
                // shortcut: 샘플 부품에서 이름을 찾음, 부품 API 연결 시 서버 조회로 교체
                name = SamplePartOptions.firstOrNull { it.sku == sku }?.name,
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
    onTempUsageClick: (() -> Unit)? = null,
    onTempNoStockClick: (() -> Unit)? = null,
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
            if (onTempUsageClick != null) {
                SkuadButton(
                    text = stringResource(R.string.scan_usage_temp),
                    onClick = onTempUsageClick,
                    variant = ButtonVariant.Outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.md)
                        .padding(top = Spacing.md),
                )
            }
            if (onTempNoStockClick != null) {
                SkuadButton(
                    text = stringResource(R.string.scan_usage_temp_no_stock),
                    onClick = onTempNoStockClick,
                    variant = ButtonVariant.Outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.md),
                )
            }
        }

        // TODO : 스캔 결과가 나오면 arrival.onLineClick(sku)로 수량 입력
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
            ArrivalChecklist(
                orders = arrival.orders,
                totals = arrival.totals,
                onLineClick = arrival.onLineClick,
                modifier = Modifier.weight(1f),
            )
        }



        if (arrival != null) {
            val allocation = allocate(arrival.orders, arrival.totals)
            SkuadButton(
                text = stringResource(R.string.scan_in_confirm_title),
                onClick = arrival.onConfirm,
                enabled = arrival.orders.any { it.isConfirmable(allocation[it.orderNo].orEmpty()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md)
                    .padding(bottom = Spacing.md),
            )
        }
    }
}

private const val TOAST_MILLIS = 3_000L
private const val TEMP_NO_STOCK_SKU = "ELC-RLY-12V" // TODO: 바코드 인식 후 재고 조회로 대체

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
