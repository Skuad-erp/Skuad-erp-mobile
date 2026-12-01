package com.webapp.skuad.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.Spacing

private val TrackWidth = 48.dp
private val TrackHeight = 28.dp
private val KnobSize = 22.dp
private val KnobPadding = 3.dp
private const val DisabledAlpha = 0.4f

// 켜짐/꺼짐 스위치 (피그마 Switch: 트랙 48×28, 손잡이 22)
// onCheckedChange가 null이면 스위치는 표시만 함 → 행 전체를 toggleable로 만들 때 사용
@Composable
fun SkuadSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SkuadTheme.colors
    val trackColor by animateColorAsState(if (checked) colors.primary else colors.borderInput, label = "track")
    val knobOffset by animateDpAsState(
        if (checked) TrackWidth - KnobSize - KnobPadding * 2 else 0.dp,
        label = "knob",
    )

    Box(
        modifier = modifier
            .then(
                if (onCheckedChange != null) {
                    // 트랙은 28dp라 누르는 영역은 48dp로 확보
                    Modifier
                        .minimumInteractiveComponentSize()
                        .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                } else {
                    Modifier
                },
            )
            .size(TrackWidth, TrackHeight)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .background(trackColor, CircleShape)
            .padding(KnobPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = knobOffset)
                .size(KnobSize)
                .background(colors.surface, CircleShape),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SkuadSwitchPreview() {
    var on by remember { mutableStateOf(true) }

    SkuadTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // 인터랙티브 모드에서 눌러 애니메이션 확인
            SkuadSwitch(checked = on, onCheckedChange = { on = it })
            SkuadSwitch(checked = false, onCheckedChange = {})
            SkuadSwitch(checked = true, onCheckedChange = {}, enabled = false)
        }
    }
}
