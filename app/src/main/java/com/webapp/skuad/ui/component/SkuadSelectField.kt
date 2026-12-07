package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.Divider
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 눌러서 목록을 여는 선택 칸. 목록(바텀시트 등)은 onClick에서 부르는 쪽이 띄움
@Composable
fun SkuadSelectField(
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    helper: String? = null,
    enabled: Boolean = true,
) {
    val colors = SkuadTheme.colors

    Column(
        // TalkBack이 "발주, SO-2026-0003 · 출고됨, 드롭다운 목록"처럼 한 번에 읽도록 묶음
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        label?.let { Text(it, style = SkuadTypography.Caption, color = colors.textSecondary) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Size.touchMin)
                .clip(Radius.shape)
                .background(if (enabled) colors.surface else colors.surfaceReadonly)
                .border(Divider.thickness, colors.borderInput, Radius.shape)
                .clickable(enabled = enabled, role = Role.DropdownList, onClick = onClick)
                .padding(horizontal = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value ?: placeholder,
                style = SkuadTypography.Body,
                color = if (value != null) colors.text else colors.textHint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_caret_down),
                contentDescription = null, // Role.DropdownList가 이미 "드롭다운"을 알려줌
                tint = colors.textSecondary,
            )
        }
        helper?.let { Text(it, style = SkuadTypography.Small, color = colors.textSecondary) }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkuadSelectFieldPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SkuadSelectField(
                value = "SO-2026-0003 · 출고됨",
                onClick = {},
                label = "발주",
                helper = "이 발주의 품목만 확인할 수 있습니다",
            )
            SkuadSelectField(value = null, onClick = {}, label = "발주", placeholder = "발주를 선택하세요")
            SkuadSelectField(value = "SO-2026-0003 · 출고됨", onClick = {}, label = "발주", enabled = false)
        }
    }
}
