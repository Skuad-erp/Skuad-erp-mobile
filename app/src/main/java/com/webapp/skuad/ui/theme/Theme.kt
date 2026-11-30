package com.webapp.skuad.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Typography

// 라이트 모드 고정 (다크 모드 미지원)
private val SkuadColorScheme = lightColorScheme(
    primary = SkuadPrimary,
    onPrimary = SkuadSurface,
    secondary = SkuadPrimary,
    onSecondary = SkuadSurface,

    background = SkuadSurface,
    onBackground = SkuadText,
    surface = SkuadSurface,
    onSurface = SkuadText,
    surfaceVariant = SkuadSurfaceSubtle,
    onSurfaceVariant = SkuadTextSecondary,

    // Material3가 바텀시트·다이얼로그에 넣는 연한 색 틴트를 없애고 흰색으로 고정
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = SkuadSurface,
    surfaceContainerLow = SkuadSurface,
    surfaceContainer = SkuadSurface,
    surfaceContainerHigh = SkuadSurface,
    surfaceContainerHighest = SkuadSurface,

    outline = SkuadBorderInput,
    outlineVariant = SkuadDivider,

    error = SkuadDanger,
    onError = SkuadSurface,

    scrim = SkuadDim,
)

// Material 기본 컴포넌트(Text, Button 등)가 기본으로 쓰는 글꼴을 우리 스타일로 연결
private val SkuadMaterialTypography = Typography(
    titleLarge = SkuadTypography.Title,      // 22 SB
    titleMedium = SkuadTypography.Heading,   // 18 SB
    bodyLarge = SkuadTypography.Body,        // 16 R
    bodyMedium = SkuadTypography.Caption,    // 14 R
    bodySmall = SkuadTypography.Small,       // 13 R
    labelLarge = SkuadTypography.BodyStrong, // 16 SB (버튼 글자)
)

@Composable
fun SkuadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkuadColorScheme,
        typography = SkuadMaterialTypography,
        shapes = Shapes(
            small = Radius.shape,
            medium = Radius.shape,
            large = Radius.shape
        ),
        content = content,
    )
}