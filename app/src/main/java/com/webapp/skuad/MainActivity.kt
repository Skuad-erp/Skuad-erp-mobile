package com.webapp.skuad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.webapp.skuad.core.network.NetworkMonitor
import com.webapp.skuad.ui.component.BottomTabBar
import com.webapp.skuad.ui.component.NetworkAlertMessage
import com.webapp.skuad.ui.component.NetworkState
import com.webapp.skuad.ui.component.TabNavigation
import com.webapp.skuad.ui.navigation.Home
import com.webapp.skuad.ui.navigation.SkuadNavHost
import com.webapp.skuad.ui.navigation.toRoute
import com.webapp.skuad.ui.theme.SkuadTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentTab = TabNavigation.entries.firstOrNull { tab ->
                backStackEntry?.destination?.hasRoute(tab.toRoute()::class) == true
            }
            val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)
            // 무엇을 보여줄지(banner)와 보일지(bannerVisible)를 나눠서, 접히는 동안에도 띠가 그려지게
            var banner by remember { mutableStateOf(NetworkState.Disconnect) }
            var bannerVisible by remember { mutableStateOf(false) }
            LaunchedEffect(isOnline) {
                if (!isOnline) {
                    banner = NetworkState.Disconnect
                    bannerVisible = true
                } else if (bannerVisible) {
                    banner = NetworkState.Connect
                    delay(2.seconds)
                    bannerVisible = false
                }
            }
            // 네트워크 배너 나왔을 때 status Bar 색상 밝게
            val showBanner = currentTab != null && bannerVisible
            LaunchedEffect(showBanner) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = !showBanner
            }

            SkuadTheme {

                Scaffold(
                    topBar = {
                        AnimatedVisibility(
                            visible = showBanner,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            NetworkAlertMessage(banner)
                        }
                    },
                    bottomBar = {
                        currentTab?.let {
                            BottomTabBar(it, onClick = { tab ->
                                navController.navigate(tab.toRoute()) { // 눌린 탭으로 이
                                    popUpTo<Home> {
                                        saveState = true
                                    }  //홈 탭 위에 쌓인건 치우고 , 치운 화면 상태 저장
                                    launchSingleTop = true  // 지금 보이는 탭 새로 만들지 않음
                                    restoreState = true //이전에 저장한 상태가 있으면 복구
                                }
                            })
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    // 상태바 여백은 Scaffold 대신 화면 쪽에서 처리: 띠가 접히는 동안 위 여백이 끊기지 않게
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { padding ->
                    SkuadNavHost(
                        navController,
                        Modifier
                            .padding(padding)
                            .consumeWindowInsets(padding)
                            .statusBarsPadding() // 띠 높이가 상태바보다 크면 0, 작아지면 모자란 만큼만
                    )
                }
            }
        }
    }
}
