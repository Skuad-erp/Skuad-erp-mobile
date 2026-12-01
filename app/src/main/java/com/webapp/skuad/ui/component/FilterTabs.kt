package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.component.row.StockStatus
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import com.webapp.skuad.ui.theme.Size as Dimens

// 탭 한 칸: key로 선택을 구분, color를 지정하면 선택과 상관없이 그 색 (예: 부족/없음)
data class FilterTab<T>(
    val key: T,
    val label: String,
    val count: Int? = null,
    val color: Color = Color.Unspecified,
)

private val IndicatorHeight = 3.dp

// shortcut: 막대 폭은 스크린샷 기준 탭 폭의 80%, 피그마 수치 확인되면 교체
private const val IndicatorWidthFraction = 0.8f

@Composable
fun <T> FilterTabs(
    tabs: List<FilterTab<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SkuadTheme.colors.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.touchMin)
                .selectableGroup(),
        ) {
            tabs.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab.key == selected,
                    modifier = Modifier.weight(1f),
                ) {
                    onSelected(tab.key)
                }
            }
        }
        LineDivider()
    }
}

@Composable
private fun <T> TabItem(
    tab: FilterTab<T>,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // drawBehind 안에서는 @Composable을 못 읽으므로 색을 밖에서 먼저 받아 둠
    val colors = SkuadTheme.colors
    val contentColor = tab.color.takeOrElse { if (isSelected) colors.primary else colors.textSecondary }

    Box(
        modifier = modifier
            .fillMaxHeight()
            // 선택 표시는 탭 색과 상관없이 항상 primary 막대 (색만으로 구분하지 않음)
            .drawBehind {
                if (isSelected) {
                    val barWidth = size.width * IndicatorWidthFraction
                    val barHeight = IndicatorHeight.toPx()
                    drawRect(
                        color = colors.primary,
                        topLeft = Offset((size.width - barWidth) / 2, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                    )
                }
            }
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tab.count?.let { "${tab.label} $it" } ?: tab.label,
            // 선택돼도 굵기 고정 → 글자 폭이 바뀌어 옆 탭이 흔들리지 않음
            style = SkuadTypography.BodyStrong,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// 인터랙티브 모드에서 눌러 선택이 바뀌는지 확인
@Preview(showBackground = true)
@Composable
private fun FilterTabsPreview() {
    // 색 있는 탭: 재고 상태별 (전체는 null)
    var status by remember { mutableStateOf<StockStatus?>(null) }
    // 색 없는 탭: 기본(선택 primary / 나머지 회색)
    var period by remember { mutableStateOf("all") }

    SkuadTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            FilterTabs(
                tabs = listOf(
                    FilterTab(null, "전체", 86),
                    FilterTab(StockStatus.Low, "부족", 4, SkuadTheme.colors.warning),
                    FilterTab(StockStatus.Out, "없음", 1, SkuadTheme.colors.danger),
                ),
                selected = status,
                onSelected = { status = it },
            )
            FilterTabs(
                tabs = listOf(
                    FilterTab("all", "전체", 7),
                    FilterTab("in", "입고", 4),
                    FilterTab("out", "출고", 3),
                ),
                selected = period,
                onSelected = { period = it },
            )
        }
    }
}
