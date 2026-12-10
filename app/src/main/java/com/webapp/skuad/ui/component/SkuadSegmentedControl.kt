package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.Divider
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 세그먼트 한 칸: key로 선택을 구분
data class SegmentOption<T>(
    val key: T,
    val label: String,
)

// 바깥 테두리(6) 안쪽 4만큼 들어간 칸이라 칸 모서리는 4 (Figma segmented)
private val SegmentShape = RoundedCornerShape(4.dp)

// 둘 중 하나처럼 몇 개 안 되는 값을 바로 고르는 칸 (Figma 발주 등록 "긴급도")
@Composable
fun <T> SkuadSegmentedControl(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = SkuadTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        label?.let {
            Text(
                text = it,
                style = SkuadTypography.Caption,
                color = colors.textSecondary,
                modifier = Modifier.semantics { heading() },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Size.touchMin)
                .clip(Radius.shape)
                .background(if (enabled) colors.surface else colors.surfaceReadonly)
                .border(Divider.thickness, colors.borderInput, Radius.shape)
                .padding(Spacing.xxs)
                .selectableGroup(), // TalkBack: "2개 중 1번째" 처럼 읽힘
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            options.forEach { option ->
                val isSelected = option.key == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(SegmentShape)
                        .background(if (isSelected) colors.primary else colors.surface)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelected(option.key) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.label,
                        style = if (isSelected) SkuadTypography.BodyStrong else SkuadTypography.Body,
                        color = if (isSelected) colors.onPrimary else colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkuadSegmentedControlPreview() {
    SkuadTheme {
        var selected by remember { mutableStateOf("normal") }
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SkuadSegmentedControl(
                options = listOf(SegmentOption("normal", "일반"), SegmentOption("urgent", "긴급")),
                selected = selected,
                onSelected = { selected = it },
                label = "긴급도 *",
            )
            SkuadSegmentedControl(
                options = listOf(SegmentOption("normal", "일반"), SegmentOption("urgent", "긴급")),
                selected = "urgent",
                onSelected = {},
                enabled = false,
            )
        }
    }
}
