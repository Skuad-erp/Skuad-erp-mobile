package com.webapp.skuad.ui.scan.usage

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.QuantityStepper
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.component.SkuadSelectField
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.PartsHeader
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.stock.amountText
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

enum class UsageReason(@StringRes val label: Int) {
    Repair(R.string.usage_reason_repair),
    Replace(R.string.usage_reason_replace),
    Inspect(R.string.usage_reason_inspect),
    Other(R.string.usage_reason_other),
}

private const val MemoMaxLength = 200

@Composable
fun UsageConfirmScreen(
    sku: String,
    name: String,
    stock: Int,
    unit: String?,
    registering: Boolean, // 등록 요청 중: 버튼 잠금 (중복 탭 방지)
    result: UsageResult?, // 등록이 끝나면 값이 들어와 완료 시트가 뜸
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onRegister: (reason: UsageReason, quantity: Int, memo: String) -> Unit,
    onContinue: () -> Unit,
    onHome: () -> Unit,
    onRequestOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var reason by rememberSaveable { mutableStateOf<UsageReason?>(null) }
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var memo by rememberSaveable { mutableStateOf("") }
    var showConfirm by rememberSaveable { mutableStateOf(false) }

    UsageConfirmContent(
        sku = sku,
        name = name,
        stock = stock,
        unit = unit,
        reason = reason,
        quantity = quantity,
        memo = memo,
        registering = registering,
        onReasonChange = { reason = it },
        onQuantityChange = { quantity = it },
        onMemoChange = { memo = it },
        onBack = onBack,
        onRescan = onRescan,
        onSubmit = { showConfirm = true },
        modifier = modifier,
    )

    val selected = reason
    if (showConfirm && selected != null) {
        SkuadDialog(
            title = stringResource(R.string.usage_confirm_title),
            message = stringResource(
                R.string.usage_confirm_message, name, quantity, stringResource(selected.label),
            ),
            type = DialogType.Confirm,
            confirmText = stringResource(R.string.usage_submit),
            onConfirm = {
                showConfirm = false
                onRegister(selected, quantity, memo.trim())
            },
            onDismiss = { showConfirm = false },
        )
    }

    result?.let {
        UsageCompleteSheet(
            result = it,
            onContinue = onContinue,
            onHome = onHome,
            onRequestOrder = onRequestOrder
        )
    }
}

@Composable
fun UsageConfirmContent(
    sku: String,
    name: String,
    stock: Int,
    unit: String?,
    reason: UsageReason?,
    quantity: Int,
    memo: String,
    registering: Boolean,
    onReasonChange: (UsageReason) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onMemoChange: (String) -> Unit,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors
    val focusManager = LocalFocusManager.current
    var showReasonSheet by rememberSaveable { mutableStateOf(false) }
    val overStock = quantity > stock
    val memoMissing = reason == UsageReason.Other && memo.isBlank()
    val canSubmit = reason != null && quantity in 1..stock &&
            (reason != UsageReason.Other || memo.isNotBlank())

    Column(
        modifier = modifier
            .fillMaxSize()
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .imePadding()
            .background(color = colors.surface),
    ) {
        TopBar(
            title = stringResource(R.string.home_usage_check),
            onBack = onBack,
            trailing = {
                // TopBar trailing에 글자만 두면 눌리지 않아서 클릭을 직접 붙임
                Text(
                    text = stringResource(R.string.scan_rescan),
                    style = SkuadTypography.BodyStrong,
                    color = colors.primary,
                    modifier = Modifier.clickable(onClick = onRescan),
                )
            },
        )

        PartsHeader(
            title = name,
            subtitle = sku,
            trailingLabel = stringResource(R.string.usage_stock_label),
            trailingValue = amountText(stock, unit),
        )

        LineDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SkuadSelectField(
                value = reason?.let { stringResource(it.label) },
                onClick = { showReasonSheet = true },
                label = stringResource(R.string.usage_reason),
                placeholder = stringResource(R.string.usage_reason_placeholder),
                helper = stringResource(R.string.usage_reason_helper),
            )

            QuantityStepper(
                value = quantity,
                onValueChange = onQuantityChange,
                label = stringResource(R.string.usage_quantity),
                note = stringResource(R.string.usage_quantity_max, stock),
                error = if (overStock) stringResource(R.string.usage_quantity_over) else null,
                min = 1,
                max = stock,
            )

            SkuadTextField(
                value = memo,
                onValueChange = onMemoChange,
                label = stringResource(if (reason == UsageReason.Other) R.string.usage_memo_required else R.string.usage_memo),
                placeholder = stringResource(
                    if (reason == UsageReason.Other) R.string.usage_memo_placeholder_other else R.string.usage_memo_placeholder,
                ),
                error = if (memoMissing) stringResource(R.string.usage_memo_error) else null,
                singleLine = false,
                maxLength = MemoMaxLength,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.usage_notice),
                style = SkuadTypography.Caption,
                color = colors.textSecondary,
            )
        }

        SkuadButton(
            text = stringResource(R.string.usage_submit),
            onClick = onSubmit,
            enabled = canSubmit && !registering,
            loading = registering,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
        )
    }

    if (showReasonSheet) {
        UsageReasonSheet(
            selected = reason,
            onSelect = {
                onReasonChange(it)
                showReasonSheet = false
            },
            onClose = { showReasonSheet = false },
        )
    }
}

@Preview(showBackground = true, heightDp = 800, widthDp = 360)
@Composable
private fun UsageConfirmScreenPreview() {
    SkuadTheme {
        UsageConfirmContent(
            sku = "BRK-PAD-F-01",
            name = "브레이크 패드 (앞)",
            stock = 12,
            unit = "EA",
            reason = UsageReason.Repair,
            quantity = 2,
            memo = "",
            registering = false,
            onReasonChange = {},
            onQuantityChange = {},
            onMemoChange = {},
            onBack = {},
            onRescan = {},
            onSubmit = {},
        )
    }
}
