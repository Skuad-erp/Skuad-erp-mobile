package com.webapp.skuad.ui.component.header

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

private val SectionHeaderHeight = 48.dp

// 섹션 제목 + 오른쪽 "더보기" 같은 동작 글자 (피그마 SectionHeader: 높이 48, 위아래 여백 없음)
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    val colors = SkuadTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SectionHeaderHeight)
            .background(colors.surface)
            .padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = SkuadTypography.BodyStrong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = SkuadTypography.Caption,
                color = colors.primary,
                modifier = if (onTrailingClick != null) {
                    // 글자는 작아도 누르는 영역은 48dp 확보
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = onTrailingClick)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Preview
@Composable
private fun SectionHeaderPreview() {
    SkuadTheme {
        Column {
            SectionHeader(title = "최근 활동", trailingText = "더보기", onTrailingClick = {})
            SectionHeader(title = "최근 활동")
        }
    }
}
