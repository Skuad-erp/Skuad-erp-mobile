package com.webapp.skuad.ui.component.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 탭 최상위 화면 머리: 위에 지점 정보(보조), 아래에 화면 제목
@Composable
fun AppHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = SkuadTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        subtitle?.let { Text(it, style = SkuadTypography.Caption, color = colors.textSecondary) }
        Text(title, style = SkuadTypography.Title, modifier = Modifier.semantics { heading() })
    }
}

@Preview(showBackground = true)
@Composable
private fun AppHeaderPreview() {
    SkuadTheme {
        AppHeader(title = "재고", subtitle = "서울 강남지점 · GN01")
    }
}
