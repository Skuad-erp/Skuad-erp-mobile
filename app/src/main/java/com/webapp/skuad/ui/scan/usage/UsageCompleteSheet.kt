package com.webapp.skuad.ui.scan.usage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 등록 뒤 자동 발주 결과 (autoReplenish.status). 사용 등록 자체는 어느 경우든 이미 끝난 상태
sealed interface AutoOrder {
    data object None : AutoOrder // NOT_NEEDED
    data class Created(val orderNo: String, val safetyStock: Int) : AutoOrder // CREATED
    data class Existing(val orderNo: String, val safetyStock: Int) : AutoOrder // EXISTING: 진행 중인 발주에 연결
    data class Pending(val safetyStock: Int) : AutoOrder // PENDING: 본사 응답이 끊겨 재시도 중, 발주 번호 없음
    data class Failed(val safetyStock: Int, val errorCode: String?) : AutoOrder { // FAILED
        // 직원이 다시 요청해서 풀리는 오류만 발주 요청 버튼을 보임
        val canRequestOrder get() = errorCode in RequestableErrors
        val isSettingProblem get() = errorCode in SettingErrors
    }
}

private val RequestableErrors = setOf("VALIDATION_ERROR", "REQUEST_INVALID_FORMAT")
private val SettingErrors = setOf(
    "ITEM_NOT_FOUND", "ITEM_INACTIVE", "WAREHOUSE_NOT_FOUND", "WAREHOUSE_INACTIVE", "SO_SUPPLY_WAREHOUSE_INVALID",
)

data class UsageResult(
    val sku: String,
    val name: String,
    val quantity: Int,
    val reason: UsageReason,
    val usageNo: String,
    val remaining: Int,
    val autoOrder: AutoOrder,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageCompleteSheet(
    result: UsageResult,
    onContinue: () -> Unit,
    onHome: () -> Unit,
    onRequestOrder: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onContinue,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.default, topEnd = Radius.default),
        containerColor = SkuadTheme.colors.surface,
        dragHandle = null,
    ) {
        UsageCompleteContent(result, onContinue, onHome, onRequestOrder)
    }
}

@Composable
private fun UsageCompleteContent(
    result: UsageResult,
    onContinue: () -> Unit,
    onHome: () -> Unit,
    onRequestOrder: () -> Unit,
) {
    val colors = SkuadTheme.colors
    val auto = result.autoOrder

    Column(
        modifier = Modifier.fillMaxWidth().padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(stringResource(R.string.usage_done_title), style = SkuadTypography.Heading)
        Text(
            text = stringResource(R.string.usage_done_part, result.name, result.sku) + "\n" +
                stringResource(R.string.usage_done_detail, result.quantity, stringResource(result.reason.label), result.usageNo),
            style = SkuadTypography.Body,
        )
        Text(
            text = when (auto) {
                AutoOrder.None -> stringResource(R.string.usage_done_remaining, result.remaining)
                is AutoOrder.Created -> stringResource(R.string.usage_done_low_stock, result.remaining, auto.safetyStock) +
                    "\n" + stringResource(R.string.usage_done_created, auto.orderNo)
                is AutoOrder.Existing -> stringResource(R.string.usage_done_low_stock, result.remaining, auto.safetyStock) +
                    "\n" + stringResource(R.string.usage_done_existing, auto.orderNo)
                is AutoOrder.Pending -> stringResource(R.string.usage_done_low_stock, result.remaining, auto.safetyStock) +
                    "\n" + stringResource(R.string.usage_done_pending)
                is AutoOrder.Failed -> stringResource(R.string.usage_done_low_stock, result.remaining, auto.safetyStock)
            },
            style = SkuadTypography.Caption,
            color = if (auto == AutoOrder.None) colors.textSecondary else colors.warning, // 남은 재고만 있는 문구는 그대로
        )
        if (auto is AutoOrder.Failed) {
            Text(
                text = stringResource(
                    when {
                        auto.canRequestOrder -> R.string.usage_done_failed_manual
                        auto.isSettingProblem -> R.string.usage_done_failed_setting
                        else -> R.string.usage_done_failed_other
                    },
                ),
                style = SkuadTypography.Caption,
                color = colors.danger,
            )
        }

        // 요청할 수 있는 실패면 발주 요청이 주 행동, 아니면 계속 스캔이 주 행동
        if (auto is AutoOrder.Failed && auto.canRequestOrder) {
            SkuadButton(
                text = stringResource(R.string.usage_done_request_order),
                onClick = onRequestOrder,
                modifier = Modifier.fillMaxWidth(),
            )
            SkuadButton(
                text = stringResource(R.string.usage_done_continue),
                onClick = onContinue,
                variant = ButtonVariant.Outline,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            SkuadButton(
                text = stringResource(R.string.usage_done_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            SkuadButton(
                text = stringResource(R.string.usage_done_home),
                onClick = onHome,
                variant = ButtonVariant.Outline,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val PreviewResult = UsageResult(
    sku = "BRK-PAD-F-01",
    name = "브레이크 패드 (앞)",
    quantity = 2,
    reason = UsageReason.Repair,
    usageNo = "USE-2026-0012",
    remaining = 10,
    autoOrder = AutoOrder.None,
)

@Preview(showBackground = true)
@Composable
private fun UsageCompleteNonePreview() {
    SkuadTheme { UsageCompleteContent(PreviewResult, {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun UsageCompleteCreatedPreview() {
    SkuadTheme {
        UsageCompleteContent(PreviewResult.copy(autoOrder = AutoOrder.Created("SO-2026-0021", 15)), {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun UsageCompleteFailedPreview() {
    SkuadTheme { UsageCompleteContent(PreviewResult.copy(autoOrder = AutoOrder.Failed(15, "VALIDATION_ERROR")), {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun UsageCompleteExistingPreview() {
    SkuadTheme {
        UsageCompleteContent(PreviewResult.copy(autoOrder = AutoOrder.Existing("SO-2026-0014", 15)), {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun UsageCompletePendingPreview() {
    SkuadTheme { UsageCompleteContent(PreviewResult.copy(autoOrder = AutoOrder.Pending(15)), {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun UsageCompleteFailedOtherPreview() {
    SkuadTheme { UsageCompleteContent(PreviewResult.copy(autoOrder = AutoOrder.Failed(15, "ITEM_INACTIVE")), {}, {}, {}) }
}
