package com.webapp.skuad.ui.component.row

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

private val ChevronSize = 16.dp

// 눌러서 다른 화면으로 가는 메뉴 한 줄 (제목 + ›, 아래 구분선). 좌우 여백은 부모가 줌
@Composable
fun MenuRow(
    title: String,
    modifier: Modifier = Modifier,
    subMessage : String? = null,
    isLoading: Boolean = false, // true면 subMessage 자리에 막대
    skeletonWidth: Dp = 80.dp,
    minHeight: Dp = Size.touchMin,
    onClick: () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clickable(role = Role.Button, onClick = onClick),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = SkuadTypography.BodyStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (isLoading) {
                SkeletonBox(skeletonWidth)
            } else {
                subMessage?.let {
                    Text(
                        text = it,
                        style = SkuadTypography.Caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null, // 제목을 읽으면 충분
                tint = SkuadTheme.colors.textSecondary,
                modifier = Modifier.size(ChevronSize),
            )
        }
        LineDivider()
    }
}

@Preview(showBackground = true)
@Composable
private fun MenuRowPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier
                .background(SkuadTheme.colors.surface)
                .padding(horizontal = Spacing.md),
        ) {
            MenuRow(title = "재고 조회", onClick = {})
            MenuRow(title = "입출고 내역", subMessage = "마지막 변경 2026-04-10", onClick = {})
            MenuRow(title = "비밀번호 변경", isLoading = true, onClick = {})
        }
    }
}
