package com.webapp.skuad.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme

private val SkeletonShape = RoundedCornerShape(4.dp)
private val ShimmerBandWidth = 80.dp // 빛 띠 폭
private const val ShimmerDurationMillis = 1200

// 로딩 중 값 자리를 채우는 회색 막대. 왼쪽 → 오른쪽으로 빛 띠가 지나감
@Composable
fun SkeletonBox(width: Dp, modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.loading)
    val base = SkuadTheme.colors.divider
    val highlight = SkuadTheme.colors.surfaceSubtle

    val progress = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ShimmerDurationMillis, easing = LinearEasing)),
        label = "shimmer",
    )

    Box(
        modifier
            .semantics { contentDescription = loading } // TalkBack: "이름, 불러오는 중"
            .size(width = width, height = 14.dp)
            .clip(SkeletonShape)
            .drawBehind {
                // 그리기 단계에서만 값을 읽어서, 매 프레임 다시 그리기만 하고 리컴포지션은 없음
                val band = ShimmerBandWidth.toPx()
                val x = -band + (size.width + band * 2) * progress.value
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(x - band / 2, 0f),
                        end = Offset(x + band / 2, 0f),
                    ),
                )
            },
    )
}

@Preview
@Composable
private fun SkeletonBoxPreview() {
    SkuadTheme {
        SkeletonBox(width = 80.dp)
    }
}
