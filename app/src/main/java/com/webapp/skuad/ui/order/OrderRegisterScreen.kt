package com.webapp.skuad.ui.order

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SegmentOption
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadSegmentedControl
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

@Composable
fun OrderRegisterScreen(modifier: Modifier = Modifier) {

}

@Composable
fun OrderRegisterContent(modifier: Modifier = Modifier) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
    ) {

        TopBar(
            title = stringResource(R.string.order_new_title),
            onBack = {/*TODO*/ },
        )

        Column(
            modifier = Modifier
                .padding(Spacing.md)
                .verticalScroll(rememberScrollState())

        ) {
            // 품목
            AddItems()
            // 공통
            OrderSetting()
            //요청 제출
            SkuadButton(
                text = stringResource(R.string.order_new_submit),
                onClick = {/*TODO*/ },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.sm),
                variant = ButtonVariant.Primary,
                enabled = true, //TODO
                loading = false //TODO
            )
        }
    }
}

@Composable
fun AddItems(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {

        Text(
            text = stringResource(R.string.order_new_items),
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
            modifier = Modifier.padding(vertical = Spacing.xxs)
        )
        LineDivider()
        //TODO 뷰모델 연결
        if (true) {   // TODO 변경 추가한 품목이 없을 때
            Text(
                text = stringResource(R.string.order_new_items_empty),
                style = SkuadTypography.Caption,
                color = SkuadTheme.colors.textSecondary,
                modifier = Modifier.padding(vertical = Spacing.md)
            )
        } else {
            //TODO 리스트
        }
        LineDivider()
        SkuadButton(
            text = stringResource(R.string.order_new_add_item),
            onClick = {/*TODO*/ },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.sm),
            variant = ButtonVariant.Outline,
            enabled = true, //TODO
            loading = false //TODO
        )
    }
}

@Composable
fun OrderSetting(modifier: Modifier = Modifier) {

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {

        //긴급도
        var selected by remember { mutableStateOf("normal") }
        SkuadSegmentedControl(
            options = listOf(
                SegmentOption("normal", stringResource(R.string.order_urgency_normal)),
                SegmentOption("urgent", stringResource(R.string.order_urgency_urgent))
            ),
            selected = selected,
            onSelected = { selected = it },
            label = stringResource(R.string.order_new_urgency),
        )

        //도착 희망일
        Text(
            text = stringResource(R.string.order_new_desired_date),
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
            modifier = Modifier.padding(vertical = Spacing.md)
        )
        

        //메모
        Text(
            text = stringResource(R.string.order_new_memo),
            style = SkuadTypography.Caption,
            color = SkuadTheme.colors.textSecondary,
            modifier = Modifier.padding(vertical = Spacing.md)
        )

        SkuadTextField(
            value = "", //TODO
            onValueChange = {/*TODO*/ },
            placeholder = stringResource(R.string.order_new_memo_placeholder)
        )
    }
}

@Preview
@Composable
private fun OrderRegisterScreenPreview() {
    OrderRegisterContent(modifier = Modifier)

}