package com.webapp.skuad.ui.scan.arrival

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.domain.arrival.ArrivalLine
import com.webapp.skuad.domain.arrival.ArrivalOrder
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadSelectField
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.stock.toLocalDate
import com.webapp.skuad.ui.stock.toUtcMillis
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.LocalDate

enum class ShortReason(val label: Int, val code: String) { // code = 서버 차이 사유 코드
    Missing(R.string.scan_in_reason_missing, "MISSING_INBOUND"),
    Damaged(R.string.scan_in_reason_damaged, "DAMAGED"),
    Other(R.string.scan_in_reason_other, "OTHER"),
}

// 시트에서 입력한 도착 정보. 사유는 수량 차이가 있을 때만, 메모는 사유가 기타일 때만 값이 있음
data class ArrivalConfirmInput(val receivedDate: LocalDate, val reason: ShortReason?, val memo: String?)

private const val MemoMaxLength = 500

// M-SCAN-IN 도착 확정 (3단계 · 발주별 확정 시트)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrivalConfirmSheet(
    order: ArrivalOrder,
    arrived: Map<String, Int>,
    several: Boolean, // 확정할 발주가 여러 건
    submitting: Boolean, // 서버에 확정 요청 중: 버튼 잠금
    error: String?, // 확정 실패 안내
    onConfirm: (ArrivalConfirmInput) -> Unit,
    onClose: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
        dragHandle = null,
    ) {
        // 발주마다 입력값을 새로 시작
        key(order.orderNo) {
            ArrivalConfirmSheetContent(order, arrived, several, submitting, error, onConfirm, onClose)
        }
    }
}

@Composable
private fun ArrivalConfirmSheetContent(
    order: ArrivalOrder,
    arrived: Map<String, Int>,
    several: Boolean,
    submitting: Boolean,
    error: String?,
    onConfirm: (ArrivalConfirmInput) -> Unit,
    onClose: () -> Unit,
) {
    val colors = SkuadTheme.colors
    val focusManager = LocalFocusManager.current
    var arrivedDate by rememberSaveable(order.orderNo) { mutableStateOf(LocalDate.now()) }
    var reason by rememberSaveable(order.orderNo) { mutableStateOf<ShortReason?>(null) }
    var memo by rememberSaveable(order.orderNo) { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showReasonMenu by rememberSaveable { mutableStateOf(false) }

    val shipped = order.lines.sumOf { it.quantity }
    val received = arrived.values.sum()
    val shortLines = order.lines.filter { (arrived[it.sku] ?: 0) < it.quantity }
    val memoMissing = reason == ShortReason.Other && memo.isBlank()
    val canConfirm = shortLines.isEmpty() || (reason != null && !memoMissing)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scan_in_sheet_title, order.orderNo),
                    style = SkuadTypography.Heading,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.scan_in_sheet_summary, received, shipped),
                    style = SkuadTypography.Caption,
                    color = colors.textSecondary,
                )
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.scan_in_close), color = colors.textSecondary)
            }
        }

        SkuadSelectField(
            value = arrivedDate.toString(),
            onClick = { showDatePicker = true },
            label = stringResource(R.string.scan_in_arrived_date),
            helper = stringResource(R.string.scan_in_arrived_date_helper),
        )

        // 적게 온 품목이 있을 때만 사유를 받음
        if (shortLines.isNotEmpty()) {
            Box {
                SkuadSelectField(
                    value = reason?.let { stringResource(it.label) },
                    onClick = { showReasonMenu = true },
                    label = stringResource(R.string.scan_in_reason),
                    placeholder = stringResource(R.string.scan_in_reason_placeholder),
                    helper = shortLines.map {
                        stringResource(R.string.scan_in_short_line, it.name, arrived[it.sku] ?: 0, it.quantity)
                    }.joinToString("\n"),
                )
                DropdownMenu(expanded = showReasonMenu, onDismissRequest = { showReasonMenu = false }) {
                    ShortReason.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.label)) },
                            onClick = {
                                reason = option
                                showReasonMenu = false
                            },
                        )
                    }
                }
            }
            if (reason == ShortReason.Other) {
                SkuadTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = stringResource(R.string.scan_in_memo),
                    placeholder = stringResource(R.string.scan_in_memo_placeholder),
                    error = if (memoMissing) stringResource(R.string.scan_in_memo_error) else null,
                    singleLine = false,
                    maxLength = MemoMaxLength,
                )
            }
        }

        SkuadButton(
            text = stringResource(R.string.scan_in_confirm_title),
            onClick = { onConfirm(ArrivalConfirmInput(arrivedDate, reason, memo.takeIf { reason == ShortReason.Other })) },
            enabled = canConfirm && !submitting,
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Text(text = it, style = SkuadTypography.Small, color = colors.danger)
        }
        Text(
            text = stringResource(
                if (several) R.string.scan_in_sheet_note_several else R.string.scan_in_sheet_note,
            ),
            style = SkuadTypography.Small,
            color = colors.textSecondary,
        )
    }

    if (showDatePicker) {
        ArrivedDatePicker(
            selected = arrivedDate,
            from = order.shippedDate,
            onPick = {
                arrivedDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

// 도착일은 출고일부터 오늘까지만 고를 수 있음
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArrivedDatePicker(
    selected: LocalDate,
    from: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val range = from.toUtcMillis()..LocalDate.now().toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.toUtcMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis in range
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(it.toLocalDate()) } ?: onDismiss() }) {
                Text(stringResource(R.string.scan_manual_confirm))
            }
        },
    ) {
        DatePicker(state = state)
    }
}

// 수량 차이가 있어 사유 칸이 보이는 상태
@Preview(showBackground = true)
@Composable
private fun ArrivalConfirmSheetPreview() {
    SkuadTheme {
        ArrivalConfirmSheetContent(
            order = ArrivalOrder(
                "SO-2026-0002",
                LocalDate.of(2026, 11, 14),
                listOf(ArrivalLine(1, "FLT-OIL-01", "오일필터", 10), ArrivalLine(2, "ELC-PLG-01", "점화 플러그", 8)),
            ),
            arrived = mapOf("FLT-OIL-01" to 10, "ELC-PLG-01" to 6),
            several = false,
            submitting = false,
            error = null,
            onConfirm = {},
            onClose = {},
        )
    }
}
