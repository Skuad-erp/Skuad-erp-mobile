package com.webapp.skuad.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Material 기본 컴포넌트(Button, Dialog 등)가 쓰는 색을 SkuadColors에서 연결
// 다크 모드 추가 시 darkColorScheme 버전도 함께 만들 것
private fun SkuadColors.toMaterialColorScheme(): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    secondary = primary,
    onSecondary = onPrimary,

    background = surface,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = surfaceSubtle,
    onSurfaceVariant = textSecondary,

    // Material3가 바텀시트·다이얼로그에 넣는 연한 색 틴트를 없애고 배경색으로 고정
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,

    outline = borderInput,
    outlineVariant = divider,

    error = danger,
    onError = onPrimary,

    scrim = dim,
)

// Material 기본 컴포넌트(Text, Button 등)가 기본으로 쓰는 글꼴을 우리 스타일로 연결
private val SkuadMaterialTypography = Typography(
    titleLarge = SkuadTypography.Title, // 22 SB
    titleMedium = SkuadTypography.Heading, // 18 SB
    bodyLarge = SkuadTypography.Body, // 16 R
    bodyMedium = SkuadTypography.Caption, // 14 R
    bodySmall = SkuadTypography.Small, // 13 R
    labelLarge = SkuadTypography.BodyStrong, // 16 SB (버튼 글자)
)

@Composable
fun SkuadTheme(content: @Composable () -> Unit) {
    val colors = LightSkuadColors // 다크 모드 추가 시: if (isSystemInDarkTheme()) DarkSkuadColors else LightSkuadColors

    CompositionLocalProvider(
        LocalSkuadColors provides colors,
        LocalContentColor provides colors.text, // 색을 지정하지 않은 Text의 기본 글자색
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = SkuadMaterialTypography,
            shapes = Shapes(
                small = Radius.shape,
                medium = Radius.shape,
                large = Radius.shape,
            ),
            content = content,
        )
    }
}

object SkuadTheme {
    val colors: SkuadColors
        @Composable @ReadOnlyComposable
        get() = LocalSkuadColors.current
}
