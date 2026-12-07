package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

private val EmptyStateButtonGap = 21.dp

// 제목 + 설명 + (선택) 버튼을 가운데 정렬. 빈 목록 · 불러오기 실패에 공용 (Figma EmptyState)
@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EmptyStateButtonGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = title, style = SkuadTypography.Heading, textAlign = TextAlign.Center)
            Text(
                text = description,
                style = SkuadTypography.Caption,
                color = SkuadTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (actionText != null) {
            SkuadButton(
                text = actionText,
                onClick = onAction,
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            )
        }
    }
}

// 화면 전체 불러오기 실패 (Figma 21:4512 M-COMMON 공용 오류 화면)
@Composable
fun ErrorScreen(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            title = stringResource(R.string.common_error_title),
            description = stringResource(R.string.common_error_desc),
            actionText = stringResource(R.string.common_retry),
            onAction = onRetry,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorScreenPreview() {
    SkuadTheme {
        ErrorScreen(onRetry = {}, modifier = Modifier.size(360.dp, 640.dp))
    }
}
