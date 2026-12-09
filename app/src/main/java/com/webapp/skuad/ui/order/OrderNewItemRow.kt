package com.webapp.skuad.ui.order

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun OrderNewItemRow(
    name: String ,
    sku : String,
    price : Int ,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {

    Box(
        modifier = modifier.fillMaxWidth()
    ) {

        // content

        //close

    }

}

@Preview(showBackground = true)
@Composable
private fun OrderNewItemRowPreview() {
    OrderNewItemRow(
        modifier = Modifier,
        name = "",
        sku = "",
        price = 12_000,
        quantity = 12,
        onQuantityChange = {},
        onRemove = {}
    )

}