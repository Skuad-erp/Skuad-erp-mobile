package com.webapp.skuad.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

@Composable
fun ActionCard(
    title: String,
    description: String,
    @DrawableRes icon: Int,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize : Dp = 32.dp,
    titleStyle: TextStyle = SkuadTypography.Heading,
    subTitleStyle: TextStyle = SkuadTypography.Caption,
) {
    val colors = SkuadTheme.colors

    Column(
        modifier = modifier
            .clip(Radius.shape)
            .background(color)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(space = Spacing.xxs , alignment = Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null, // 제목을 읽으면 충분
            tint = colors.onPrimary,
            modifier = Modifier.size(iconSize),
        )
        Text(
            text = title,
            style = titleStyle,
            color = colors.onPrimary,
            modifier = Modifier.padding(top = Spacing.sm),
        )
        Text(text = description, style = subTitleStyle, color = colors.onPrimarySecondary)
    }
}