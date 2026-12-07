package com.webapp.skuad.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

@Composable
fun SkuadToast(
    text: String,
    modifier: Modifier = Modifier
) {

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SkuadTheme.colors.text, Radius.shape)
            .padding(Spacing.md),
    ) {

        Text(text = text, color = SkuadTheme.colors.onPrimary, style = SkuadTypography.Body)
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SkuadToastPreview() {
    SkuadToast(text = " 도착 확정 ", modifier = Modifier)

}