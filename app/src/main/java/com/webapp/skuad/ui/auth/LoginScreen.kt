package com.webapp.skuad.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// M-LOGIN: 사번 + 비밀번호 로그인
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onPasswordChangeRequired: () -> Unit, // PENDING 계정: 비밀번호 변경 강제
    modifier: Modifier = Modifier,
) {
}
