package com.webapp.skuad.ui.component

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.ui.theme.Divider
import com.webapp.skuad.ui.theme.SkuadTheme

@Composable
fun LineDivider(modifier: Modifier = Modifier) {

    HorizontalDivider(
        modifier = modifier,
        thickness = Divider.thickness,
        color = SkuadTheme.colors.divider

    )
}

@Preview
@Composable
private fun LineDividerPreview() {
    LineDivider(modifier = Modifier)
    
}