package com.webapp.skuad.ui.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.QuantityStepper
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.text.NumberFormat
import java.util.Locale

// 발주 등록 품목 한 줄 (Figma M-ORDER-NEW line): 부품명 · SKU · 단가 · 빼기, 아래 수량 스테퍼
@Composable
fun OrderNewItemRow(
    name: String,
    sku: String,
    price: Int, // 개당, 원
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors

    // 좌우 여백은 부르는 화면이 줌
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(text = name, style = SkuadTypography.BodyStrong, color = colors.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            text = sku,
                            style = SkuadTypography.Small,
                            color = colors.textSecondary
                        )
                        Text(
                            text = stringResource(
                                R.string.order_new_unit_price,
                                NumberFormat.getIntegerInstance(Locale.KOREA).format(price),
                            ),
                            style = SkuadTypography.Small,
                            color = colors.text,
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.order_new_remove_item, name),
                        tint = colors.textSecondary,
                    )
                }
            }
            QuantityStepper(
                value = quantity,
                onValueChange = onQuantityChange,
                error = if (quantity < 1) stringResource(R.string.order_new_quantity_min) else null,
                min = 1,
            )
        }
        LineDivider()
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderNewItemRowPreview() {
    var quantity by remember { mutableIntStateOf(3) }

    SkuadTheme {
        OrderNewItemRow(
            name = "브레이크 패드 (앞)",
            sku = "BRK-PAD-F-01",
            price = 12_000,
            quantity = quantity,
            onQuantityChange = { quantity = it },
            onRemove = {},
        )
    }
}
