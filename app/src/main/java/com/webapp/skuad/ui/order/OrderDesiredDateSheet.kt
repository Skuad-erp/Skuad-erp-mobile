package com.webapp.skuad.ui.order

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.KeepSheetStillOnFling
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.stock.toLocalDate
import com.webapp.skuad.ui.stock.toUtcMillis
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MaxDaysAhead = 60L
private val TodayFormat = DateTimeFormatter.ofPattern("M/d")
private val LatestFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val ConfirmFormat = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREA)

// M-ORDER-NEW 도착 희망일 선택 바텀시트. 달력에서 고른 뒤 아래 버튼을 눌러야 반영됨
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDesiredDateSheet(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        OrderDesiredDateContent(selected = selected, onSelect = onSelect, onClose = onClose)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDesiredDateContent(
    selected: LocalDate,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onSelect: (LocalDate) -> Unit = {},
    onClose: () -> Unit = {},
) {
    val colors = SkuadTheme.colors
    val latest = today.plusDays(MaxDaysAhead)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.toUtcMillis(),
        yearRange = today.year..latest.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis.toLocalDate() in today..latest
        },
    )
    val picked = state.selectedDateMillis?.toLocalDate() ?: selected

    Column(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(remember { KeepSheetStillOnFling() })
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.lg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.order_date_title),
                style = SkuadTypography.Heading,
                color = colors.text,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(
                text = stringResource(R.string.stock_detail_close),
                style = SkuadTypography.BodyStrong,
                color = colors.textSecondary,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
            )
        }
        DatePicker(
            state = state,
            title = null,
            headline = null,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = colors.surface,
                selectedDayContainerColor = colors.primary,
                selectedDayContentColor = colors.onPrimary,
                todayDateBorderColor = colors.primary,
                todayContentColor = colors.primary,
            ),
        )
        Column(modifier = Modifier.padding(horizontal = Spacing.md)) {
            Text(
                text = stringResource(
                    R.string.order_date_range_hint,
                    today.format(TodayFormat),
                    MaxDaysAhead.toInt(),
                    latest.format(LatestFormat),
                ),
                style = SkuadTypography.Small,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            SkuadButton(
                text = stringResource(R.string.order_date_confirm, picked.format(ConfirmFormat)),
                onClick = {
                    val now = LocalDate.now()
                    if(picked in now .. now.plusDays(MaxDaysAhead)) {
                        onSelect(picked)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderDesiredDatePreview() {
    SkuadTheme {
        OrderDesiredDateContent(selected = LocalDate.now().plusDays(3))
    }
}
