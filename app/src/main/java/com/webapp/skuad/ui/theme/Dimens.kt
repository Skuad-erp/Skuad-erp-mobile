package com.webapp.skuad.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// 간격: 4·8 단위
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp // 화면 좌우 여백
    val lg = 24.dp
    val xl = 32.dp
}

// 모서리: 6으로 통일
object Radius {
    val default = 6.dp
    val shape = RoundedCornerShape(default)
}

// 구분선
object Divider {
    val thickness = 1.dp
}

// 크기 규칙
object Size {
    val touchMin = 48.dp // 누르는 요소 최소
    val button = 48.dp
    val buttonMain = 56.dp // 하단 고정 주 버튼
    val rowMin = 56.dp // 목록 행 56~72
    val textFieldMax = 72.dp
}