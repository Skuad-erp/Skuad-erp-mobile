package com.webapp.skuad.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.Divider
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

enum class ButtonVariant {
    Primary, // 남색 채움 + 흰 글자
    Danger, // 빨강 채움 + 흰 글자
    Secondary, // 흰 배경 + 회색 테두리 + 남색 글자
    Outline, // 흰 배경 + 남색 테두리 + 남색 글자
    OutlineDanger, // 흰 배경 + 회색 테두리 + 빨간 글자 (발주 취소)
}

enum class ButtonSize { Main, Small }

private val ButtonMainHeight = 56.dp // 하단 고정 주 버튼
private val ButtonSmallHeight = 48.dp

@Composable
fun SkuadButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Main,
    enabled: Boolean = true,
    loading: Boolean = false,
    @DrawableRes icon: Int? = null,
) {

    val colors = SkuadTheme.colors
    val (container, content, border) = when (variant) {
        ButtonVariant.Primary -> Triple(colors.primary, colors.onPrimary, null)
        ButtonVariant.Danger -> Triple(colors.danger, colors.onPrimary, null)
        ButtonVariant.Secondary -> Triple(colors.surface, colors.primary, colors.borderInput)
        ButtonVariant.Outline -> Triple(colors.surface, colors.primary, colors.primary)
        ButtonVariant.OutlineDanger -> Triple(colors.surface, colors.danger, colors.borderInput)
    }

    val isActive = enabled && !loading

    Button(
        onClick = onClick,
        enabled = isActive,
        modifier = modifier.height(if (size == ButtonSize.Main) ButtonMainHeight else ButtonSmallHeight),
        shape = Radius.shape,
        border = border?.let { BorderStroke(Divider.thickness, it) },
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = colors.divider,
            disabledContentColor = colors.borderInput,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.md)
    ) {

        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(Spacing.xs))
        }

        if (icon != null && !loading) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp))
            Spacer(Modifier.width(Spacing.xs))
        }

        Text(
            text = text,
            color = LocalContentColor.current,  // 버튼이 정한 글자색(활성/비활성)을 그대로 사용
            style = if (size == ButtonSize.Main) SkuadTypography.Heading else SkuadTypography.BodyStrong,
        )

    }
}

@Preview(showBackground = true )
@Composable
private fun SkuadButtonPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            SkuadButton(text = "Primary", onClick = {}, modifier = Modifier.fillMaxWidth())
            SkuadButton(
                text = "Secondary",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
            )
            SkuadButton(
                text = "Outline",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Outline,
            )
            SkuadButton(
                text = "Danger",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Danger,
            )
            SkuadButton(
                text = "비활성",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false
            )
            SkuadButton(
                text = "처리 중…",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                loading = true
            )
            SkuadButton(
                text = "Small",
                onClick = {},
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            )
        }
    }
}