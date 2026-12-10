package com.webapp.skuad.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.Divider
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

private val StepButtonWidth = 56.dp

@Composable
fun QuantityStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    note: String? = null,
    error: String? = null,
    min: Int = 0,
    max: Int = Int.MAX_VALUE,
) {
    val colors = SkuadTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        // 라벨·안내·오류가 하나도 없으면 줄을 안 그림 (빈 줄이 간격만 차지하지 않게)
        if (label != null || note != null || error != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                label?.let {
                    Text(
                        text = label,
                        style = SkuadTypography.Caption,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                when {
                    error != null -> Text(error, style = SkuadTypography.Small, color = colors.danger)
                    note != null -> Text(
                        note,
                        style = SkuadTypography.Caption,
                        color = colors.textSecondary
                    )
                }
            }
        }
        Row(
            modifier = Modifier.height(Size.touchMin),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            StepButton(
                icon = R.drawable.ic_minus,
                contentDescription = stringResource(R.string.stepper_decrease),
                enabled = value > min,
                onClick = { onValueChange(value - 1) },
            )
            QuantityField(
                value = value,
                onValueChange = onValueChange,
                isError = error != null,
                modifier = Modifier.weight(1f),
            )
            StepButton(
                icon = R.drawable.ic_plus,
                contentDescription = stringResource(R.string.stepper_increase),
                enabled = value < max,
                onClick = { onValueChange(value + 1) },
            )
        }
    }
}

// 가운데 값 칸: 숫자 직접 입력. 범위를 넘는 값도 그대로 올려 보내고, 오류 표시는 부르는 쪽이 error로 결정
@Composable
private fun QuantityField(
    value: Int,
    onValueChange: (Int) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors
    val focusManager = LocalFocusManager.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    // 입력 중엔 빈 칸도 허용해야 해서 글자를 따로 들고 있음. −/+로 value가 바뀌면 다시 맞춤
    var cleared by remember { mutableStateOf(false) }
    var text by remember(value) { mutableStateOf(if (cleared && value == 0) "" else value.toString()) }

    // 지우는 도중의 중간값(20 → 2 → "")이 아니라 입력 시작 전 값으로 되돌리기 위해 기억
    var valueBeforeEdit by remember { mutableIntStateOf(value) }
    LaunchedEffect(focused) {
        if (focused) {
            valueBeforeEdit = value
        } else if (text.isEmpty()) {
            // 비운 채로 끝나면 입력 전 값으로 복구
            text = valueBeforeEdit.toString()
            onValueChange(valueBeforeEdit)
        }
    }

    val borderColor = when {
        isError -> colors.danger
        focused -> colors.primary
        else -> colors.borderInput
    }
    val borderWidth = if (focused && !isError) 2.dp else Divider.thickness

    BasicTextField(
        value = text,
        onValueChange = { input ->
            // 숫자만, Int 넘침 방지로 9자리까지
            val digits = input.filter(Char::isDigit).take(9)
            text = digits
            // 빈 칸은 0으로 올려 보내서 부르는 쪽이 제출을 막을 수 있게 함
            cleared = digits.isEmpty()
            onValueChange(digits.toIntOrNull() ?: 0)
        },
        modifier = modifier
            .height(Size.touchMin)
            .background(colors.surface, Radius.shape)
            .border(borderWidth, borderColor, Radius.shape)
            // 값이 바뀌면 TalkBack이 새 값을 읽어줌
            .semantics { liveRegion = LiveRegionMode.Polite },
        textStyle = SkuadTypography.Heading.copy(color = colors.text, textAlign = TextAlign.Center),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        interactionSource = interaction,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) { inner() }
        },
    )
}

@Composable
private fun StepButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = SkuadTheme.colors

    Box(
        modifier = Modifier
            .width(StepButtonWidth)
            .height(Size.touchMin)
            .clip(Radius.shape)
            .background(colors.surfaceReadonly)
            .border(Divider.thickness, colors.borderInput, Radius.shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            // 끝값이면 흐리게 (피그마에 비활성 상태가 없어 hint 색으로)
            tint = if (enabled) colors.text else colors.textHint,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun QuantityStepperPreview() {
    var arrived by remember { mutableIntStateOf(20) }

    SkuadTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            QuantityStepper(
                value = arrived,
                onValueChange = { arrived = it },
                label = "도착 수량 *",
                note = "출고 20 EA",
                error = if (arrived > 20) "출고 수량 20 EA를 넘을 수 없습니다" else null,
                max = 20,
            )
            QuantityStepper(
                value = 20,
                onValueChange = {},
                label = "도착 수량 *",
                note = "출고 20 EA",
                error = "출고 수량 20 EA를 넘을 수 없습니다",
            )
        }
    }
}
