package com.webapp.skuad.ui.order

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SegmentOption
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadSegmentedControl
import com.webapp.skuad.ui.component.SkuadSelectField
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DesiredDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd (E)", Locale.KOREA)

@Composable
fun OrderRegisterScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OrderRegisterViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val desiredDate by viewModel.desiredDate.collectAsStateWithLifecycle()
    var showPartSheet by rememberSaveable { mutableStateOf(false) }
    var showDateSheet by rememberSaveable { mutableStateOf(false) }

    OrderRegisterContent(
        items = items,
        onBack = onBack,
        onAddClick = { showPartSheet = true },
        onQuantityChange = viewModel::changeQuantity,
        onRemove = viewModel::removeItem,
        desiredDate = desiredDate,
        onDesiredDateClick = { showDateSheet = true },
        modifier = modifier,
    )

    if (showPartSheet) {
        OrderSelectPartsSheet(
            parts = SamplePartOptions,
            addedSkus = items.map { it.sku }.toSet(),
            onSelect = { part ->
                viewModel.addItem(part)
                showPartSheet = false
            },
            onClose = { showPartSheet = false },
        )
    }

    if (showDateSheet) {
        OrderDesiredDateSheet(
            selected = desiredDate,
            onSelect = { date ->
                viewModel.onDesiredDateChange(date)
                showDateSheet = false
            },
            onClose = { showDateSheet = false },
        )
    }
}

@Composable
fun OrderRegisterContent(
    items: List<OrderNewItem>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onQuantityChange: (sku: String, quantity: Int) -> Unit = { _, _ -> },
    onRemove: (sku: String) -> Unit = {},
    desiredDate: LocalDate = LocalDate.now().plusDays(3),
    onDesiredDateClick: () -> Unit = {},
) {

    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
            // 입력 칸 바깥을 누르면 포커스 해제
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .imePadding(),
    ) {

        TopBar(
            title = stringResource(R.string.order_new_title),
            onBack = onBack,
        )

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            // 내용이 짧으면 화면 높이를 채워 제출 영역이 맨 아래, 길면 스크롤 끝에 위치
            val minHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .padding(start = Spacing.md, end = Spacing.md, top = Spacing.md),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    // 품목
                    AddItems(
                        items = items,
                        onAddClick = onAddClick,
                        onQuantityChange = onQuantityChange,
                        onRemove = onRemove,
                    )
                    // 공통
                    OrderSetting(
                        desiredDate = desiredDate,
                        onDesiredDateClick = onDesiredDateClick,
                    )
                }

                Column {
                    // 최종 금액 = 단가 × 수량 합
                    Text(
                        text = stringResource(
                            R.string.order_price,
                            NumberFormat.getIntegerInstance(Locale.KOREA)
                                .format(items.sumOf { it.unitPrice.toLong() * it.quantity }),
                        ),
                        style = SkuadTypography.Heading,
                        color = SkuadTheme.colors.text,
                        modifier = Modifier.padding(top = Spacing.md).fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                    //요청 제출
                    SkuadButton(
                        text = stringResource(R.string.order_new_submit),
                        onClick = {/*TODO*/ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm, bottom = Spacing.lg),
                        variant = ButtonVariant.Primary,
                        enabled = true, //TODO
                        loading = false //TODO
                    )
                }
            }
        }
    }
}

@Composable
fun AddItems(
    items: List<OrderNewItem>,
    onAddClick: () -> Unit,
    onQuantityChange: (sku: String, quantity: Int) -> Unit,
    onRemove: (sku: String) -> Unit,
    modifier: Modifier = Modifier,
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
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.order_new_items_empty),
                style = SkuadTypography.Caption,
                color = SkuadTheme.colors.textSecondary,
                modifier = Modifier.padding(vertical = Spacing.md)
            )
            LineDivider()
        } else {
            // 행마다 아래  구분선이 있어서 목록 뒤에는 따로 안 그림
            items.forEach { item ->
                key(item.sku) {
                    OrderNewItemRow(
                        name = item.name,
                        sku = item.sku,
                        price = item.unitPrice,
                        quantity = item.quantity,
                        onQuantityChange = { onQuantityChange(item.sku, it) },
                        onRemove = { onRemove(item.sku) },
                    )
                }
            }
        }
        SkuadButton(
            text = stringResource(R.string.order_new_add_item),
            onClick = onAddClick,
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
fun OrderSetting(
    desiredDate: LocalDate,
    onDesiredDateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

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
        SkuadSelectField(
            value = desiredDate.format(DesiredDateFormat),
            onClick = onDesiredDateClick,
            label = stringResource(R.string.order_new_desired_date),
            modifier = Modifier.padding(top = Spacing.md),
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
    SkuadTheme {
        OrderRegisterContent(
            items = SamplePartOptions.take(2).map { OrderNewItem(it.sku, it.name, it.unitPrice) },
        )
    }

}