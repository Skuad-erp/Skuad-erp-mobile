package com.webapp.skuad.ui.scan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldFilterTest {
    @Test
    fun acceptsOnlyAfterHoldingSameCode() {
        val filter = HoldFilter()
        assertFalse(filter.isHeld("A", 0))
        assertFalse(filter.isHeld("A", 300))
        assertTrue(filter.isHeld("A", 600))
    }

    @Test
    fun restartsWhenCodeChangesOrIsLost() {
        val filter = HoldFilter()
        filter.isHeld("A", 0)
        filter.isHeld("B", 300)
        assertFalse(filter.isHeld("A", 600)) // 다른 값이 끼면 처음부터
        assertFalse(filter.isHeld("A", 1_200)) // 300ms 넘게 놓쳐도 처음부터
    }
}
