package com.webapp.skuad.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

enum class DialogType {
    Alert, // [확인] 버튼 하나: 알림만 하고 닫음
    Confirm, // [취소] [확인]: 진행할지 물어봄
    Destructive, // [취소] [삭제]: 되돌릴 수 없는 동작이라 확인 버튼이 Danger
}

// 타입별 확인 버튼 기본 글자
@get:StringRes
private val DialogType.defaultConfirmText: Int
    get() = when (this) {
        DialogType.Alert, DialogType.Confirm -> R.string.dialog_confirm
        DialogType.Destructive -> R.string.dialog_delete
    }

// 확인 버튼 색: 되돌릴 수 없는 동작만 빨강
private val DialogType.confirmVariant: ButtonVariant
    get() = if (this == DialogType.Destructive) ButtonVariant.Danger else ButtonVariant.Primary

// 취소 버튼 여부: Alert는 확인 하나만
private val DialogType.hasDismiss: Boolean
    get() = this != DialogType.Alert

@Composable
fun SkuadDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    type: DialogType = DialogType.Alert,
    message: String? = null,
    confirmText: String = stringResource(type.defaultConfirmText),
    dismissText: String = stringResource(R.string.dialog_cancel),
) {
    Dialog(
        onDismissRequest = {}, // 뒤로가기 · 바깥 탭
        properties = DialogProperties(usePlatformDefaultWidth = false), // 폭을 우리가 정함
    ) {
        SkuadDialogContent(
            title = title,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            modifier = modifier,
            type = type,
            message = message,
            confirmText = confirmText,
            dismissText = dismissText,
        )
    }
}

// Dialog 창과 분리한 내용물 → 프리뷰에서 여러 개를 한 화면에 볼 수 있음
@Composable
private fun SkuadDialogContent(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
    type: DialogType,
    message: String?,
    confirmText: String,
    dismissText: String,
) {
    Column(
        modifier = modifier
            .padding(horizontal = Spacing.lg) // 화면 양옆 여백
            .fillMaxWidth()
            .background(SkuadTheme.colors.surface, Radius.shape)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, style = SkuadTypography.Heading)
        message?.let {
            Text(
                it,
                style = SkuadTypography.Body,
                color = SkuadTheme.colors.textSecondary
            )
        }
        // 버튼마다 weight(1f) → 두 개면 반반, 하나면 전체 폭
        Row(
            modifier = Modifier.padding(top = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (type.hasDismiss) {
                SkuadButton(
                    text = dismissText,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Secondary,
                    size = ButtonSize.Small,
                )
            }
            SkuadButton(
                text = confirmText,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                variant = type.confirmVariant,
                size = ButtonSize.Small,
            )
        }
    }
}


@Preview(showBackground = true, backgroundColor = 0xFFBFC3CA)
@Composable
private fun SkuadDialogPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier.padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SkuadDialogContent(
                title = "저장했어요",
                onConfirm = {},
                onDismiss = {},
                modifier = Modifier,
                type = DialogType.Alert,
                message = null,
                confirmText = stringResource(R.string.dialog_confirm),
                dismissText = stringResource(R.string.dialog_cancel),
            )
            SkuadDialogContent(
                title = "출고를 진행할까요?",
                onConfirm = {},
                onDismiss = {},
                modifier = Modifier,
                type = DialogType.Confirm,
                message = "오일필터 20 EA가 출고돼요.",
                confirmText = stringResource(R.string.dialog_confirm),
                dismissText = stringResource(R.string.dialog_cancel),
            )
            SkuadDialogContent(
                title = "오일필터를 삭제할까요?",
                onConfirm = {},
                onDismiss = {},
                modifier = Modifier,
                type = DialogType.Destructive,
                message = "삭제하면 되돌릴 수 없어요.",
                confirmText = stringResource(R.string.dialog_delete),
                dismissText = stringResource(R.string.dialog_cancel),
            )
        }
    }
}
