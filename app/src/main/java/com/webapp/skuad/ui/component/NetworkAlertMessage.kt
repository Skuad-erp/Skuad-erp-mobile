package com.webapp.skuad.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.Size
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

enum class NetworkState(
    @param:DrawableRes val icon: Int,
    @param:StringRes val message: Int,
    @param:StringRes val subMessage: Int
) {
    Disconnect(
        R.drawable.ic_wifi_off,
        R.string.network_offline_title,
        R.string.network_offline_desc
    ),
    Connect(
        R.drawable.ic_wifi,
        R.string.network_reconnected_title,
        R.string.network_reconnected_desc
    ),
}

private val NetworkState.color: Color
    @Composable get() = when (this) {
        NetworkState.Disconnect -> SkuadTheme.colors.warning
        NetworkState.Connect -> SkuadTheme.colors.primary
    }

private val BarHeight = 56.dp

@Composable
fun NetworkAlertMessage(
    state: NetworkState,
    modifier: Modifier = Modifier
) {


    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(state.color)       // 1. 상태바 영역까지 색 칠하기
            .statusBarsPadding()           // 2. 상태바 높이만큼 내용을 아래로
            .heightIn(min = BarHeight)     // 3. 상태바 아래 내용 영역이 56dp
            .padding(horizontal = Spacing.md)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {

        Icon(
            painter = painterResource(state.icon),
            contentDescription = null, // 제목을 읽으면 충분
            tint = SkuadTheme.colors.onPrimary,
            modifier = Modifier.size(Size.icon),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
        ) {

            Text(
                text = stringResource(state.message),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.BodyStrong
            )
            Text(
                text = stringResource(state.subMessage),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Caption
            )
        }
    }
}

@Preview
@Composable
private fun NetworkAlertMessagePreview() {

    SkuadTheme {
        Column() {

            NetworkAlertMessage(state = NetworkState.Disconnect, modifier = Modifier)
            NetworkAlertMessage(state = NetworkState.Connect, modifier = Modifier)

        }
    }

}