package com.webapp.skuad.ui.scan.Usage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-USE 사용 사유 선택 바텀시트: 하나를 누르면 고르고 바로 닫힘
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageReasonSheet(
    selected: UsageReason?,
    onSelect: (UsageReason) -> Unit,
    onClose: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
    ) {
        UsageReasonContent(selected, onSelect, onClose)
    }
}

@Composable
private fun UsageReasonContent(
    selected: UsageReason?,
    onSelect: (UsageReason) -> Unit,
    onClose: () -> Unit,
) {
    val colors = SkuadTheme.colors

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.usage_reason_sheet_title), style = SkuadTypography.Heading)
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.scan_in_close), color = colors.textSecondary)
            }
        }

        UsageReason.entries.forEachIndexed { index, option ->
            val isSelected = option == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Size.touchMin)
                    .background(if (isSelected) colors.navSelected else colors.surface, Radius.shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(horizontal = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(option.label),
                    style = if (isSelected) SkuadTypography.BodyStrong else SkuadTypography.Body,
                    color = if (isSelected) colors.primary else colors.text,
                )
                if (isSelected) {
                    Text(
                        text = stringResource(R.string.usage_reason_selected),
                        style = SkuadTypography.Caption,
                        color = colors.primary,
                    )
                }
            }
            if (index < UsageReason.entries.lastIndex) LineDivider()
        }

        Text(
            text = stringResource(R.string.usage_reason_sheet_hint),
            style = SkuadTypography.Caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(vertical = Spacing.md),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UsageReasonSheetPreview() {
    SkuadTheme { UsageReasonContent(selected = UsageReason.Repair, onSelect = {}, onClose = {}) }
}
