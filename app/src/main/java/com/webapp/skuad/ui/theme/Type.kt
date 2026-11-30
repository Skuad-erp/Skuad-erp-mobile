package com.webapp.skuad.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.webapp.skuad.R

val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold)
)

// Figma처럼 글자 위아래 여백을 빼고, 줄 높이 안에서 가운데 정렬
private val SkuadBase = TextStyle(
    fontFamily = Pretendard,
    color = SkuadText,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

object SkuadTypography {

    // app/title · 22 SemiBold · 화면 제목, 인사
    val Title =
        SkuadBase.copy(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)

    // app/heading · 18 SemiBold · 상단 제목, 카드, 주 버튼
    val Heading =
        SkuadBase.copy(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)

    // app/body-strong · 16 SemiBold · 목록 제목, 수량, 탭
    val BodyStrong =
        SkuadBase.copy(fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)

    // app/body · 16 Regular · 본문, 입력값
    val Body = SkuadBase.copy(fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal)

    // app/caption · 14 Regular · 라벨, 보조 설명
    val Caption =
        SkuadBase.copy(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal)

    // app/small · 13 Regular · 부품 코드, 날짜, 그룹 라벨
    val Small = SkuadBase.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
}