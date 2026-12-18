package com.webapp.skuad.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

// 연결이 다시 돌아온 횟수. MainActivity가 올리고, 화면은 값이 바뀌면 새로고침
val LocalReconnectCount = compositionLocalOf { 0 }

// 화면으로 돌아왔을 때와, 보는 중에 연결이 돌아왔을 때 onRefresh를 부름
// 처음 들어올 때도 한 번 불리므로 onRefresh는 처음 불러오는 중이면 아무것도 하지 않아야 함
@Composable
fun RefreshOnReturnOrReconnect(onRefresh: () -> Unit) {
    val refresh by rememberUpdatedState(onRefresh)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }

    val count = LocalReconnectCount.current
    val countOnEnter = remember { count } // 들어오기 전에 있던 복구는 처음 불러오는 것과 겹치므로 무시
    LaunchedEffect(count) {
        if (count != countOnEnter) refresh()
    }
}
