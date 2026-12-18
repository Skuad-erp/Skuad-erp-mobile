package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

enum class TextFieldSize { Main, Large }

private val TextFieldLargeMinHeight = 72.dp

@Composable
fun SkuadTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    helper: String? = null,
    error: String? = null,
    size: TextFieldSize = TextFieldSize.Main,
    singleLine: Boolean = true,
    maxLength: Int? = null,
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    // 한 줄이면 완료 버튼, 여러 줄이면 줄바꿈. 완료를 누르면 포커스를 풀고 키보드를 내림
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
    keyboardActions: KeyboardActions? = null,
    trailing: @Composable (() -> Unit)? = null,
) {

    val focusManager = LocalFocusManager.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val active = focused && !readOnly
    val colors = SkuadTheme.colors
    val borderColor = when {
        error != null -> colors.danger
        active -> colors.primary
        else -> colors.borderInput
    }
    val borderWidth = if (active && error == null) 2.dp else 1.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        label?.let {
            Text(
                it,
                style = SkuadTypography.Caption,
                color = colors.textSecondary
            )
        }
        BasicTextField(
            value = value,
            // 붙여넣기로 넘쳐도 최대 길이까지만 받음
            onValueChange = { onValueChange(if (maxLength != null) it.take(maxLength) else it) },
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            textStyle = SkuadTypography.Body.copy(color = colors.text),
            cursorBrush = SolidColor(colors.primary),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions ?: KeyboardActions(onDone = { focusManager.clearFocus() }),
            interactionSource = interaction,
            decorationBox = { inner ->

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (size == TextFieldSize.Large) TextFieldLargeMinHeight else Size.touchMin)
                        .border(borderWidth, borderColor, Radius.shape)
                        .background(if (readOnly) colors.surfaceReadonly else colors.surface, Radius.shape)
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(placeholder, style = SkuadTypography.Body, color = colors.textHint)
                        }
                        inner()
                    }
                    trailing?.invoke()
                }
            }
        )
        // 아래 줄: 왼쪽 에러/도움말, 오른쪽 글자 수
        if (error != null || helper != null || maxLength != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = error ?: helper.orEmpty(),
                    style = SkuadTypography.Small,
                    color = if (error != null) colors.danger else colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (maxLength != null) {
                    Text(
                        text = "${value.length} / $maxLength",
                        style = SkuadTypography.Small,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkuadTextFieldPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SkuadTextField(
                value = "",
                onValueChange = {},
                label = "부품명",
                placeholder = "부품명을 입력하세요"
            )
            SkuadTextField(value = "볼트 M8", onValueChange = {}, label = "부품명", helper = "최대 20자")
            SkuadTextField(value = "-3", onValueChange = {}, label = "수량", error = "1 이상 입력하세요")
            SkuadTextField(
                value = "",
                onValueChange = {},
                placeholder = "Large",
                size = TextFieldSize.Large
            )
            SkuadTextField(
                value = "",
                onValueChange = {},
                label = "메모 * (기타 선택 시 필수 · 최대 500자)",
                placeholder = "어떤 차이인지 적어 주세요",
                error = "기타를 고르면 메모를 입력해야 확정할 수 있습니다",
                singleLine = false,
                maxLength = 500,
            )
            SkuadTextField(value = "BR002", onValueChange = {}, label = "사번", readOnly = true)
        }
    }
}