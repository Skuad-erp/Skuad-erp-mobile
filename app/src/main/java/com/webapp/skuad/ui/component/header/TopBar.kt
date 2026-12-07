package com.webapp.skuad.ui.component.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

private val TopBarHeight = 56.dp

// 하위 화면 상단: 뒤로가기(없으면 숨김) + 제목 + 오른쪽 동작
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(TopBarHeight)
            .background(colors.surface)
            .padding(start = if (onBack != null) Spacing.xxs else Spacing.md, end = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 아이콘은 작아도 누르는 영역은 48dp 유지 (IconButton 기본)
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = "뒤로 가기",
                    tint = colors.text,
                )
            }
        }
        Text(
            text = title,
            style = SkuadTypography.Heading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Preview(showBackground = true)
@Composable
private fun TopBarPreview() {
    SkuadTheme {
        TopBar(title = "도착 확인", onBack = {})
    }
}
