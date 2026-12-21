package com.webapp.skuad.ui.stock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadSelectField
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val DateRangeTopPadding = 18.dp // Figma 8:1085 옵션 ~ 날짜 입력
private val FieldDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")

// 조회 기간 선택 (Figma 8:1085). 적용을 눌러야 반영, 닫기 · 바깥 탭은 그대로 둠
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockHistoryPeriodSheet(
    current: PeriodRange,
    onApply: (PeriodRange) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    options: List<HistoryPeriod> = StockPeriodOptions,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        // 직접 선택이면 날짜 칸까지 길어져서 처음부터 다 보이게
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        StockHistoryPeriodContent(current = current, onApply = onApply, onClose = onClose, options = options)
    }
}

// 이동 이력의 선택지. 발주 목록은 최근 90일을 더해서 따로 넘김
val StockPeriodOptions = listOf(HistoryPeriod.Today, HistoryPeriod.Week, HistoryPeriod.Month, HistoryPeriod.Custom)

@Composable
fun StockHistoryPeriodContent(
    current: PeriodRange,
    onApply: (PeriodRange) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    options: List<HistoryPeriod> = StockPeriodOptions,
) {
    val colors = SkuadTheme.colors
    val today = remember { LocalDate.now() }

    // 시트 안에서 고르는 중인 값 (적용 전까지 화면엔 반영 안 함)
    var period by rememberSaveable { mutableStateOf(current.period) }
    var customFrom by rememberSaveable { mutableStateOf(current.from) }
    var customTo by rememberSaveable { mutableStateOf(current.to) }
    var picking by rememberSaveable { mutableStateOf<DateField?>(null) }

    val isCustom = period == HistoryPeriod.Custom
    val reversed = isCustom && customFrom.isAfter(customTo)
    // 날짜 선택기는 고를 때만 제한해서, 전에 저장된 시작일 + 새 종료일 조합은 여기서 막음
    val tooLong = isCustom && !reversed && ChronoUnit.DAYS.between(customFrom, customTo) + 1 > MaxPeriodDays
    val invalidRange = reversed || tooLong

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.lg),
    ) {
        // 헤더 (다른 시트와 같은 모양)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stock_history_period_title),
                style = SkuadTypography.Heading,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.stock_detail_close),
                style = SkuadTypography.BodyStrong,
                color = colors.textSecondary,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
            )
        }

        options.forEach { option ->
            PeriodOptionRow(
                label = stringResource(option.label),
                selected = option == period,
                onClick = { period = option },
            )
        }

        if (isCustom) {
            Row(
                modifier = Modifier.padding(top = DateRangeTopPadding),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                SkuadSelectField(
                    value = customFrom.format(FieldDateFormat),
                    onClick = { picking = DateField.From },
                    label = stringResource(R.string.stock_history_period_start),
                    modifier = Modifier.weight(1f),
                )
                SkuadSelectField(
                    value = customTo.format(FieldDateFormat),
                    onClick = { picking = DateField.To },
                    label = stringResource(R.string.stock_history_period_end),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(
                    if (reversed) R.string.stock_history_period_invalid else R.string.stock_history_period_limit,
                ),
                style = SkuadTypography.Small,
                color = if (invalidRange) colors.danger else colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }

        SkuadButton(
            text = stringResource(R.string.stock_history_period_apply),
            onClick = {
                onApply(
                    if (isCustom) PeriodRange(period, customFrom, customTo) else period.rangeUntil(today),
                )
            },
            enabled = !invalidRange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.lg),
        )
    }

    picking?.let { field ->
        PeriodDatePickerDialog(
            initial = if (field == DateField.From) customFrom else customTo,
            today = today,
            onPick = { date ->
                if (field == DateField.From) customFrom = date else customTo = date
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

private enum class DateField { From, To }

// 오늘 ~ 1년 전까지만 고를 수 있음 (최대 365일 조회)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDatePickerDialog(
    initial: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val earliest = today.minusDays(MaxPeriodDays - 1)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toUtcMillis(),
        yearRange = earliest.year..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis.toLocalDate() in earliest..today
        },
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onPick(it.toLocalDate()) } ?: onDismiss() },
            ) { Text(stringResource(R.string.dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

// DatePicker는 UTC 자정 기준 millis를 씀
internal fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

// 오늘 / 최근 7일 / 최근 30일 / 기간 직접 선택 한 줄. 고른 줄은 남색 + "선택됨"
@Composable
private fun PeriodOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SkuadTheme.colors

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Size.touchMin)
                // TalkBack: "최근 7일, 선택됨, 라디오 버튼"
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = if (selected) SkuadTypography.BodyStrong else SkuadTypography.Body,
                color = if (selected) colors.primary else colors.text,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Text(
                    text = stringResource(R.string.stock_history_period_selected),
                    style = SkuadTypography.Caption,
                    color = colors.primary,
                )
            }
        }
        LineDivider()
    }
}

@Preview(showBackground = true)
@Composable
private fun StockHistoryPeriodPreview() {
    SkuadTheme {
        StockHistoryPeriodContent(
            current = HistoryPeriod.Month.rangeUntil(LocalDate.now()),
            onApply = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StockHistoryPeriodCustomPreview() {
    SkuadTheme {
        val today = LocalDate.now()
        StockHistoryPeriodContent(
            current = PeriodRange(HistoryPeriod.Custom, today.minusDays(24), today),
            onApply = {},
            onClose = {},
        )
    }
}
