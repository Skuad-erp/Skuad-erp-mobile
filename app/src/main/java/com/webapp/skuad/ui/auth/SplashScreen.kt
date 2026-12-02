package com.webapp.skuad.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.BuildConfig
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-SPLASH: 토큰 유무로 로그인 또는 메인으로 분기

private val LogoTextStyle =
    SkuadTypography.Title.copy(
        fontSize = 40.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Bold
    )

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToMain: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()

    LaunchedEffect(destination) {
        when (destination) {
            SplashDestination.Login -> onNavigateToLogin()
            SplashDestination.Main -> onNavigateToMain()
            null -> Unit
        }
    }

    SplashContent(modifier)
}

@Composable
private fun SplashContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.primary),
    ) {

        Column(
            modifier = Modifier.align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = stringResource(R.string.app_name),
                color = SkuadTheme.colors.onPrimary,
                style = LogoTextStyle
            )

            Text(
                text = stringResource(R.string.splash_logo_sub),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Caption
            )

        }

        Text(
            text = BuildConfig.VERSION_NAME,
            color = SkuadTheme.colors.onPrimary,
            style = SkuadTypography.Caption,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()          // 하단 시스템 바(제스처 바)에 가리지 않게
                .padding(bottom = Spacing.lg),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    SkuadTheme {
        SplashContent()
    }
}
