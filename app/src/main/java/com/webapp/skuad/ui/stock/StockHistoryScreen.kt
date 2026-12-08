package com.webapp.skuad.ui.stock

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun StockHistoryScreen(modifier: Modifier = Modifier, sku: String, onBack: () -> Unit) {
    
}

@Preview
@Composable
private fun StockHistoryScreenPreview() {
    StockHistoryScreen(sku = "BRK-PAD-F-01", onBack = {})
    
}