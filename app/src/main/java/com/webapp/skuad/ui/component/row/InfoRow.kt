package com.webapp.skuad.ui.component.row

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkeletonBox
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 읽기 전용 정보 한 줄: 왼쪽 라벨 · 오른쪽 값, 아래 구분선. 좌우 여백은 부모(카드)가 줌
@Composable
fun InfoRow(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
    skeletonWidth: Dp = 80.dp, // value가 null(로딩 중)일 때 막대 길이
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md)
                // TalkBack이 "이름, 정민수"로 한 번에 읽도록 묶음
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = SkuadTypography.Caption, color = SkuadTheme.colors.textSecondary)
            if(value != null) {
                Text(
                    text = value,
                    style = SkuadTypography.BodyStrong,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f)) // 막대를 오른쪽 끝으로
                SkeletonBox(skeletonWidth)
            }
        }
        LineDivider()
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoRowPreview() {
    SkuadTheme {
        Column(
            modifier = Modifier
                .padding(Spacing.md)
                .background(SkuadTheme.colors.surface, Radius.shape)
                .padding(horizontal = Spacing.md),
        ) {
            InfoRow(label = "이름", value = "정민수")
            InfoRow(label = "지점", value = "서울 강남지점 · GN01")
            InfoRow(label = "직급", value = null)
        }
    }
}
