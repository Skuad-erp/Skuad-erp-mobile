package com.webapp.skuad.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// M-SPLASH: 토큰 유무로 로그인 또는 메인으로 분기 (분기 로직은 인증 세션 작업에서)
@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToMain: () -> Unit,
    modifier: Modifier = Modifier,
) {
}
