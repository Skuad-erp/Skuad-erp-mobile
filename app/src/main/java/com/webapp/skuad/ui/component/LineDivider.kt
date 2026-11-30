package com.webapp.skuad.ui.component

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.ui.theme.Divider

@Composable
fun LineDivider(modifier: Modifier = Modifier) {

    HorizontalDivider(
        modifier = modifier,
        thickness = Divider.thickness,
        color = MaterialTheme.colorScheme.outlineVariant

    )
}

@Preview
@Composable
private fun LineDividerPreview() {
    LineDivider(modifier = Modifier)
    
}