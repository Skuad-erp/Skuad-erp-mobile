package com.webapp.skuad.ui.scan.arrival

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-SCAN-IN 상태 · 발주에 없는 부품
@Composable
fun ArrivalNotInOrderSheet(
    name: String?, // 조회 중이거나 회사 부품에도 없으면 null
    sku: String,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.lg)
                .background(SkuadTheme.colors.surface, Radius.shape),
        ) {
            ArrivalNotInOrderContent(name, sku, onClose)
        }
    }
}

@Composable
private fun ArrivalNotInOrderContent(
    name: String?,
    sku: String,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(R.string.scan_in_not_in_order_title),
            style = SkuadTypography.Heading,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = if (name == null) sku else "$sku - $name", // 이름은 서버에서 늦게 오므로 코드부터 보이고 뒤에 붙음
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
        )
        Text(
            text = stringResource(R.string.scan_in_not_in_order_desc),
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
            modifier = Modifier.padding(bottom = Spacing.xs),
        )
        SkuadButton(
            text = stringResource(R.string.dialog_confirm),
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ArrivalNotInOrderSheetPreview() {
    SkuadTheme {
        ArrivalNotInOrderContent("브레이크 패드 (뒤)", "BRK-PAD-R-01", onClose = {})
    }
}
