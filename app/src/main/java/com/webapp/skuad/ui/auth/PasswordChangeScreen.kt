package com.webapp.skuad.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// M-PW: 비밀번호 변경. forced = 로그인 직후 강제 변경(뒤로가기 불가), false = 마이에서 자율 변경
@Composable
fun PasswordChangeScreen(
    forced: Boolean,
    onChanged: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
}
