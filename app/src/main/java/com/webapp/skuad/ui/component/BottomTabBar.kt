package com.webapp.skuad.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography

enum class TabNavigation(@DrawableRes val icon: Int, @StringRes val label: Int) {
    Home(icon = R.drawable.ic_home, label = R.string.nav_home),
    Scan(icon = R.drawable.ic_scan, label = R.string.nav_scan),
    Stock(icon = R.drawable.ic_stock, label = R.string.nav_stock),
    Order(icon = R.drawable.ic_order, label = R.string.nav_order),
}

private val TabBarHeight = 63.dp
private val IndicatorHeight = 3.dp

@Composable
fun BottomTabBar(
    selectedTab: TabNavigation,
    onClick: (TabNavigation) -> Unit,
    modifier: Modifier = Modifier,
) {

    // 바 전체 위에 구분선 한 줄, 그 아래 탭들
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SkuadTheme.colors.surface),
    ) {
        LineDivider()
        Row(
            modifier = Modifier
                .height(TabBarHeight)
                .selectableGroup()
        ) {
            TabNavigation.entries.forEach { tab ->
                BottomTabItem(
                    tab = tab,
                    isSelected = tab == selectedTab,
                    modifier = Modifier.weight(1f),
                ) {
                    onClick(tab)
                }
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: TabNavigation,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // drawBehind 안에서는 @Composable을 못 읽으므로 색을 밖에서 먼저 받아 둠
    val colors = SkuadTheme.colors
    val contentColor = if (isSelected) colors.primary else colors.textSecondary

    Column(
        modifier = modifier
            .fillMaxHeight()
            // 선택된 탭 위쪽에 막대 표시 (색만으로는 구분이 약해서)
            .drawBehind {
                if (isSelected) {
                    val barWidth = size.width / 2
                    drawRect(
                        color = colors.primary,
                        topLeft = Offset((size.width - barWidth) / 2, 0f),
                        size = Size(barWidth, IndicatorHeight.toPx()),
                    )
                }
            }
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = null, // 아래 라벨을 TalkBack이 읽음
            tint = contentColor,
        )
        Text(
            text = stringResource(tab.label),
            style = if (isSelected) SkuadTypography.BodyStrong else SkuadTypography.Body,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


// 인터랙티브 모드에서 탭을 눌러 선택이 바뀌는지 확인
@Preview(showBackground = true)
@Composable
private fun BottomTabBarPreview() {
    var selected by remember { mutableStateOf(TabNavigation.Home) }
    SkuadTheme {
        BottomTabBar(selectedTab = selected, onClick = { selected = it })
    }
}