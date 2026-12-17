package com.webapp.skuad.data.sales

import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.sales.model.Lines
import com.webapp.skuad.data.sales.model.SubmitOrderRequest
import com.webapp.skuad.data.sales.model.SubmitOrderResponse
import com.webapp.skuad.data.sales.model.toOrderSummary
import com.webapp.skuad.ui.order.OrderSummary
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// 목록 한 페이지. totalPages는 다음 페이지가 있는지 판단하는 데 씀
data class OrderPage(val orders: List<OrderSummary>, val totalPages: Int)

@Singleton
class SaleRepository @Inject constructor(
    private val api: SalesApi,
) {

    suspend fun orderList(page: Int = 1, size: Int = 20): ApiResult<OrderPage> =
        when (val result = apiCall { api.ordersList(page, size) }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> ApiResult.Success(
                OrderPage(
                    orders = result.data.items.map { it.toOrderSummary() },
                    totalPages = result.data.totalPages ?: 1,
                ),
            )
        }

    // 발주 요청. 성공하면 서버가 만든 발주번호와 상태를 돌려줌
    suspend fun submit(
        desiredArrivalDate: LocalDate,
        urgent: Boolean,
        memo: String,
        lines: List<Lines>,
    ): ApiResult<SubmitOrderResponse> = apiCall {
        api.submitOrders(
            SubmitOrderRequest(
                desiredArrivalDate = desiredArrivalDate.toString(), // yyyy-MM-dd
                urgency = if (urgent) "URGENT" else "NORMAL",
                memo = memo.trim().ifEmpty { null },
                lines = lines,
            ),
        )
    }

    suspend fun detail() {

    }

    suspend fun cancel() {

    }


}