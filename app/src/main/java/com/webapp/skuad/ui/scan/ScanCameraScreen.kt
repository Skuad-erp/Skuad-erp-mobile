package com.webapp.skuad.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ScanCameraScreen(
    scanMode: ScanMode,
    modifier: Modifier = Modifier
) {

}

@Preview
@Composable
private fun ScanCameraScreenPreview() {
    ScanCameraScreen(scanMode = ScanMode.Arrival, modifier = Modifier)

}