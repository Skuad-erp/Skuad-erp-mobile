package com.webapp.skuad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.webapp.skuad.core.network.NetworkMonitor
import com.webapp.skuad.data.auth.AuthRepository
import com.webapp.skuad.ui.component.BottomTabBar
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.NetworkAlertMessage
import com.webapp.skuad.ui.component.LocalReconnectCount
import com.webapp.skuad.ui.component.NetworkState
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.component.TabNavigation
import com.webapp.skuad.ui.component.header.LocalBranchLabel
import com.webapp.skuad.ui.navigation.Login
import com.webapp.skuad.ui.navigation.MyPage
import com.webapp.skuad.ui.navigation.SkuadNavHost
import com.webapp.skuad.ui.navigation.clearSavedTabs
import com.webapp.skuad.ui.navigation.navigateToTab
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

    @Inject
    lateinit var authRepository: AuthRepository

    private val appUpdateManager by lazy { AppUpdateManagerFactory.create(this) }
    private val updateLauncher = registerForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        callback = { result ->
            if (result.resultCode != RESULT_OK) {
                finish()
            }
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentTab = TabNavigation.entries.firstOrNull { tab ->
                backStackEntry?.destination?.hasRoute(tab.toRoute()::class) == true
            } // 마이페이지는 탭이 아니지만 바를 보여주고 홈을 선택 표시 (Figma M-MY)
                ?: TabNavigation.Home.takeIf { backStackEntry?.destination?.hasRoute<MyPage>() == true }
            val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)
            // 무엇을 보여줄지(banner)와 보일지(bannerVisible)를 나눠서, 접히는 동안에도 띠가 그려지게
            var banner by remember { mutableStateOf(NetworkState.Disconnect) }
            var bannerVisible by remember { mutableStateOf(false) }
            var reconnectCount by remember { mutableIntStateOf(0) } // 화면들이 새로고침할 때를 알기 위해

            // 재발급까지 거절되면 로그인 화면으로 보내고 이유를 알림
            var showSessionExpired by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                authRepository.sessionExpired.collect {
                    navController.clearSavedTabs()
                    navController.navigate(Login) {
                        popUpTo(navController.graph.id) { inclusive = true } // 화면 전부 지움
                        launchSingleTop = true
                    }
                    showSessionExpired = true
                }
            }

            // 상단 지점 이름. 지점명이나 홈의 이름이 저장돼 있지 않으면 탭 화면에 들어올 때 가져옴
            val branchName by authRepository.branchName.collectAsStateWithLifecycle(initialValue = null)
            val userName by authRepository.userName.collectAsStateWithLifecycle(initialValue = null)
            val inTabs = currentTab != null
            val profileMissing = branchName == null || userName == null
            LaunchedEffect(inTabs, isOnline, profileMissing) {
                if (inTabs && profileMissing) authRepository.userMe()
            }

            LaunchedEffect(isOnline) {
                if (!isOnline) {
                    banner = NetworkState.Disconnect
                    bannerVisible = true
                } else if (bannerVisible) {
                    reconnectCount++
                    banner = NetworkState.Connect
                    delay(2.seconds)
                    bannerVisible = false
                }
            }
            // 네트워크 배너 나왔을 때 status Bar 색상 밝게
            val showBanner = bannerVisible
            LaunchedEffect(showBanner) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = !showBanner
            }

            // 탭 화면의 아래 여백. 바가 사라져도 값이 남아, 나가는 화면 크기가 그대로
            var tabBarHeight by remember { mutableStateOf(0.dp) }
            val density = LocalDensity.current

            SkuadTheme {

                if (showSessionExpired) {
                    SkuadDialog(
                        title = stringResource(R.string.session_expired_title),
                        message = stringResource(R.string.session_expired_message),
                        type = DialogType.Alert,
                        onConfirm = { showSessionExpired = false },
                        onDismiss = { showSessionExpired = false },
                    )
                }

                CompositionLocalProvider(
                    LocalBranchLabel provides branchName,
                    LocalReconnectCount provides reconnectCount,
                ) {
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
                                BottomTabBar(
                                    it,
                                    onClick = navController::navigateToTab,
                                    modifier = Modifier.onSizeChanged { size ->
                                        tabBarHeight = with(density) { size.height.toDp() }
                                    },
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        // 상태바 여백은 Scaffold 대신 화면 쪽에서 처리: 띠가 접히는 동안 위 여백이 끊기지 않게
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { padding ->
                        // 아래 여백은 탭 화면이 각자 가짐
                        val topPadding = PaddingValues(top = padding.calculateTopPadding())
                        SkuadNavHost(
                            navController,
                            tabBarHeight,
                            Modifier
                                .padding(topPadding)
                                .consumeWindowInsets(topPadding)
                                .statusBarsPadding() // 띠 높이가 상태바보다 크면 0, 작아지면 모자란 만큼만
                        )
                    }
                }
            }
        }
    }

    private fun checkUpdate() {
        appUpdateManager.appUpdateInfo.addOnSuccessListener(this) { info ->
            val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

            val inProgress =
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            if (available || inProgress) {
                appUpdateManager.startUpdateFlowForResult(
                    info, updateLauncher, AppUpdateOptions.newBuilder(
                        AppUpdateType.IMMEDIATE
                    ).build()
                )
            }

        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFinishing) checkUpdate()
    }
}
