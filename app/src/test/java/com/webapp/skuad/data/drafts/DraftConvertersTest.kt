package com.webapp.skuad.data.drafts

import com.webapp.skuad.ui.scan.usage.UsageReason
import org.junit.Assert.assertEquals
import org.junit.Test

class DraftConvertersTest {
    private val converters = DraftConverters()

    @Test
    fun 모든_사유가_저장_후_그대로_돌아옴() {
        UsageReason.entries.forEach {
            assertEquals(it, converters.toReason(converters.fromReason(it)))
        }
    }

    @Test
    fun 모르는_이름은_기타로() {
        assertEquals(UsageReason.Other, converters.toReason("UNKNOWN"))
    }
}
