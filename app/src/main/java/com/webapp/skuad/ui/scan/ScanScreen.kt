package com.webapp.skuad.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ActionCard
import com.webapp.skuad.ui.component.header.AppHeader
import com.webapp.skuad.ui.navigation.Scan
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// 바코드 스캔 (도착 확인 ① 스캔)
@Composable
fun ScanScreen(modifier: Modifier = Modifier, onScanModeSelected: (mode: ScanMode) -> Unit) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface),
    ) {
        AppHeader(title = stringResource(R.string.nav_scan))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs), // 디자인 간격 8dp
        ) {
            ActionCard(
                title = stringResource(R.string.home_arrival_check),
                description = stringResource(R.string.home_arrival_check_desc),
                icon = R.drawable.ic_arrival,
                color = SkuadTheme.colors.primary,
                iconSize = 48.dp,
                titleStyle = SkuadTypography.Title,
                subTitleStyle = SkuadTypography.Body,
                onClick = { onScanModeSelected(ScanMode.Arrival) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            ActionCard(
                title = stringResource(R.string.home_usage_check),
                description = stringResource(R.string.home_usage_check_desc),
                icon = R.drawable.ic_use,
                color = SkuadTheme.colors.usage,
                iconSize = 48.dp,
                titleStyle = SkuadTypography.Title,
                subTitleStyle = SkuadTypography.Body,
                onClick = { onScanModeSelected(ScanMode.Usage) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Preview
@Composable
private fun ScanScreenPreview() {
    SkuadTheme {
        ScanScreen(onScanModeSelected = {})
    }
}