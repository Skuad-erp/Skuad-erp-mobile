package com.webapp.skuad.ui.scan

private const val HOLD_MILLIS = 400L
private const val GAP_MILLIS = 300L // 몇 프레임 놓치는 것은 이어서 본 것으로 침

// 같은 바코드를 잠깐 겨누고 있어야 인식함. 스치듯 지나간 것은 버림
class HoldFilter {
    private var code: String? = null
    private var since = 0L
    private var seenAt = 0L

    fun isHeld(newCode: String, now: Long): Boolean {
        if (newCode != code || now - seenAt > GAP_MILLIS) {
            code = newCode
            since = now
        }
        seenAt = now
        return now - since >= HOLD_MILLIS
    }
}
