package com.webapp.skuad.ui.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

// 빠르게 스크롤해서 맨 위에 닿으면 남은 관성이 시트로 넘어가 시트가 살짝 끌렸다 돌아옴 → 관성 제거
// 손으로 끄는 건 그대로 시트로 보내서, 맨 위에서 아래로 끌어 닫기는 유지
// consumeUpward: 항상 펼쳐진 시트에서 목록 끝의 위로 끌기 · 관성을 시트로 보내지 않음 (시트가 반동해서 흔들림)
class KeepSheetStillOnFling(private val consumeUpward: Boolean = false) : NestedScrollConnection {
    private var userPulledSheet = false // 손으로 시트를 끌었는지

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumeUpward && available.y < 0f) return Offset(0f, available.y)
        if (source == NestedScrollSource.UserInput) {
            if (available.y != 0f) userPulledSheet = true
            return Offset.Zero
        }
        // 이번 제스처에서 손으로 시트를 끌었으면 관성도 막지 않음 (막으면 시트가 손 놓은 위치에 멈춤)
        return if (userPulledSheet) Offset.Zero else Offset(0f, available.y)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        // 손으로 시트를 끌었으면 남은 속도로 시트가 닫히거나 제자리로 가야 해서 그대로 넘김
        val pulled = userPulledSheet
        userPulledSheet = false
        if (consumeUpward && available.y < 0f) return available
        return if (pulled) Velocity.Zero else available
    }
}
