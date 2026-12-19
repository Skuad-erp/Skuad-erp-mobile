package com.webapp.skuad.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiErrorTest {
    private fun message(json: String) = Json.decodeFromString<ApiError>(json).displayMessage

    @Test
    fun nestedDetailsKeepTheMessage() {
        assertEquals("재고 부족", message("""{"code":"STOCK_INSUFFICIENT","message":"재고 부족","details":{"lines":[{"currentQuantity":1}]}}"""))
        assertEquals("점검 중", message("""{"code":"SO_DEPENDENCY_UNAVAILABLE","message":"점검 중","details":{"service":"item"}}"""))
    }

    @Test
    fun validationErrorShowsFieldMessages() {
        assertEquals("수량 오류", message("""{"code":"VALIDATION_ERROR","message":"입력 오류","details":{"quantity":"수량 오류"}}"""))
    }
}
