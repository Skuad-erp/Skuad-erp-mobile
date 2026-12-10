package com.webapp.skuad.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SkuadColors(
    // 주색 · 버튼 · 선택
    val primary: Color, // color/primary
    val onPrimary: Color, // 주색 위 글자
    val onPrimarySecondary: Color, // color/on-primary-secondary : 주색 위 보조 글자
    val usage: Color, // 현장 사용(출고) : 카드 · 화면 강조

    // 글자
    val text: Color, // color/text : 본문 글자
    val textSecondary: Color, // color/text-secondary : 보조 글자
    val textHint: Color, // color/text-hint : 안내·placeholder

    // 선 · 테두리
    val divider: Color, // color/divider : 구분선, 비활성 버튼 배경
    val borderInput: Color, // color/border-input : 입력칸·보조 버튼 테두리

    // 배경
    val surface: Color, // 흰색 : 기본 배경
    val surfaceSubtle: Color, // color/surface-subtle : 표 머리·사이드바
    val surfaceReadonly: Color, // color/surface-readonly : 읽기 전용 입력
    val navSelected: Color, // color/nav-selected : 사이드바 선택

    // 상태
    val warning: Color, // color/warning : 부족(안전재고 미만)
    val danger: Color, // color/danger : 없음·반려·에러, 위험 버튼

    // 오버레이
    val dim: Color, // 모달·바텀시트 뒤 dim
)

val LightSkuadColors = SkuadColors(
    primary = Color(0xFF1F3A5F),
    onPrimary = Color(0xFFFFFFFF),
    onPrimarySecondary = Color(0xFFD6DEE8),
    usage = Color(0xFF0F6B5C),
    text = Color(0xFF1E2329),
    textSecondary = Color(0xFF5B6470),
    textHint = Color(0xFF687079),
    divider = Color(0xFFE3E6EA),
    borderInput = Color(0xFF8A929C),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF6F7F9),
    surfaceReadonly = Color(0xFFF3F5F7),
    navSelected = Color(0xFFE4EAF1),
    warning = Color(0xFF9A5B00),
    danger = Color(0xFFB42318),
    dim = Color(0x731E2329), // #1E2329, 45%
)

val LocalSkuadColors = staticCompositionLocalOf { LightSkuadColors }
