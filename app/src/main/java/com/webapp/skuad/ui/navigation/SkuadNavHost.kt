package com.webapp.skuad.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.webapp.skuad.ui.auth.LoginScreen
import com.webapp.skuad.ui.auth.PasswordChangeScreen
import com.webapp.skuad.ui.auth.SplashScreen
import com.webapp.skuad.ui.component.TabNavigation
import com.webapp.skuad.ui.drafts.DraftsScreen
import com.webapp.skuad.ui.home.HomeScreen
import com.webapp.skuad.ui.mypage.MyPageScreen
import com.webapp.skuad.ui.order.OrderDetailScreen
import com.webapp.skuad.ui.order.OrderListScreen
import com.webapp.skuad.ui.order.OrderRegisterScreen
import com.webapp.skuad.ui.scan.ScanCameraScreen
import com.webapp.skuad.ui.scan.ScanManualInputScreen
import com.webapp.skuad.ui.scan.ScanMode
import com.webapp.skuad.ui.scan.ScanScreen
import com.webapp.skuad.ui.scan.usage.UsageConfirmScreen
import com.webapp.skuad.ui.scan.usage.UsageViewModel
import com.webapp.skuad.ui.stock.StockHistoryScreen
import com.webapp.skuad.ui.stock.StockScreen

private const val ANIM_DURATION = 200
private const val PICKED_SKU = "pickedSku"

@Composable
fun SkuadNavHost(
    navController: NavHostController,
    tabBarHeight: Dp,
    modifier: Modifier = Modifier
) {

    NavHost(
        navController = navController,
        startDestination = AuthGraph,
        modifier = modifier,
        enterTransition = { fadeIn(tween(ANIM_DURATION)) },
        exitTransition = { fadeOut(tween(ANIM_DURATION)) },
        popEnterTransition = { fadeIn(tween(ANIM_DURATION)) },
        popExitTransition = { fadeOut(tween(ANIM_DURATION)) },
        // 제스처 뒤로가기 기본값(화면이 작아짐) 대신 뒤로 가기 버튼처럼 페이드
        predictivePopExitTransition = { fadeOut(tween(ANIM_DURATION)) },
    ) {
        authGraph(navController)
        mainGraph(navController, tabBarHeight)
    }
}

private fun NavGraphBuilder.authGraph(navController: NavHostController) {

    navigation<AuthGraph>(startDestination = Splash) {
        composable<Splash> {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Login) {
                        popUpTo<Splash> { inclusive = true }
                    }
                },
                onNavigateToMain = {
                    navController.navigateToMain()
                }
            )
        }
        composable<Login> {
            LoginScreen(
                onLoginSuccess = { navController.navigateToMain() },
                onPasswordChangeRequired = {
                    navController.navigate(PasswordChange(forced = true)) {
                        popUpTo<Login> { inclusive = true } // 로그인 화면까지 지우기 (inclusive : 로그인도 포함해서)
                    }
                },
            )
        }
        composable<PasswordChange> { entry ->
            val route = entry.toRoute<PasswordChange>()       // forced 값 꺼내기
            PasswordChangeScreen(
                forced = route.forced,
                onChanged = {
                    if (route.forced)
                        navController.navigateToMain()
                    else
                        navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
                // 강제 변경은 로그인 화면이 백스택에 없어서 새로 이동
                onLogout = {
                    navController.navigate(Login) {
                        launchSingleTop = true // 세션 만료 이동과 겹쳐도 로그인 화면은 한 장만
                        popUpTo<PasswordChange> { inclusive = true }
                    }
                },
            )
        }
    }
}

// 탭 바가 보이는 화면만 바 높이만큼 비움
@Composable
private fun TabContent(tabBarHeight: Dp, content: @Composable () -> Unit) {
    val padding = PaddingValues(bottom = tabBarHeight)
    Box(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
    ) { content() }
}

private fun NavGraphBuilder.mainGraph(navController: NavHostController, tabBarHeight: Dp) {
    navigation<MainGraph>(startDestination = Home) {
        composable<Home> {
            TabContent(tabBarHeight) {
                HomeScreen(
                    onArrivalCheckClick = { mode -> navController.navigate(ScanCamera(mode)) },
                    onStockSearchClick = { navController.navigateToTab(TabNavigation.Stock) },
                    onStockHistoryClick = { navController.navigate(StockHistory()) },
                    onOrderRequestClick = { navController.navigateToTab(TabNavigation.Order) },
                    onMyPageClick = { navController.navigate(MyPage) { launchSingleTop = true } },
                    onDraftsClick = { navController.navigate(Drafts) },
                )
            }
        }
        composable<Scan> {
            TabContent(tabBarHeight) {
                ScanScreen(
                    onScanModeSelected = { mode -> navController.navigate(ScanCamera(mode)) }
                )
            }
        }
        composable<ScanCamera> { entry ->
            val mode = entry.toRoute<ScanCamera>().mode
            val pickedSku by entry.savedStateHandle.getStateFlow<String?>(PICKED_SKU, null)
                .collectAsStateWithLifecycle()
            ScanCameraScreen(
                scanMode = mode,
                onBack = { navController.popBackStack() },
                onManualInputClick = { navController.navigate(ScanManualInput(mode)) },
                pickedSku = pickedSku,
                onPickedSkuHandled = { entry.savedStateHandle[PICKED_SKU] = null },
                onUsageScanned = { sku -> navController.navigate(UsageConfirm(sku)) },
            )
        }
        // sku는 UsageViewModel이 SavedStateHandle에서 직접 꺼냄
        composable<UsageConfirm> {
            val viewModel: UsageViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            fun goToUsageCamera() {
                val cameraBack = navController.popBackStack<ScanCamera>(inclusive = false)
                if (!cameraBack) {
                    navController.navigate(ScanCamera(ScanMode.Usage)) {
                        popUpTo<UsageConfirm> { inclusive = true }
                    }
                }
            }
            UsageConfirmScreen(
                sku = state.sku,
                name = state.name,
                stock = state.stock,
                unit = state.unit,
                stockKnown = state.stockKnown,
                draft = state.draft,
                registering = state.registering,
                result = state.result,
                error = state.error,
                draftSaved = state.draftSaved,
                onErrorDismiss = {
                    if (state.alreadyProcessed) navController.popBackStack(Home, inclusive = false) else viewModel.dismissError()
                },
                onDraftSavedConfirm = { navController.popBackStack(Home, inclusive = false) },
                onBack = { navController.popBackStack() },
                onRescan = ::goToUsageCamera,
                onRegister = viewModel::register,
                onContinue = ::goToUsageCamera,
                onHome = { navController.popBackStack(Home, inclusive = false) },
                onRequestOrder = { navController.navigate(OrderRegister) },
            )

        }
        composable<Drafts> {
            DraftsScreen(
                onBack = { navController.popBackStack() },
                onArrivalClick = { navController.navigate(ScanCamera(ScanMode.Arrival)) },
                onUsageClick = { draft -> navController.navigate(UsageConfirm(draft.sku, draft.id)) },
            )
        }
        composable<ScanManualInput> { entry ->
            ScanManualInputScreen(
                onBack = { navController.popBackStack() },
                onSelect = { part ->
                    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            PICKED_SKU,
                            part.sku
                        )
                        navController.popBackStack()
                    }
                },
            )
        }
        composable<Stock> {
            TabContent(tabBarHeight) {
                StockScreen(
                    onShowAllHistory = { sku -> navController.navigate(StockHistory(sku)) }
                )
            }
        }
        // sku는 StockHistoryViewModel이 SavedStateHandle에서 직접 꺼냄
        composable<StockHistory> {
            StockHistoryScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderRegister> {
            OrderRegisterScreen(onBack = { navController.popBackStack() })
        }
        // orderNo는 OrderDetailViewModel이 SavedStateHandle에서 직접 꺼냄
        composable<OrderDetail> {
            OrderDetailScreen(
                onBack = { navController.popBackStack() },
                onArrivalCheck = { orderNo ->
                    navController.navigate(
                        ScanCamera(
                            ScanMode.Arrival,
                            orderNo
                        )
                    )
                },
            )
        }
        composable<OrderList> { entry ->
            TabContent(tabBarHeight) {
                // 페이드 중인 목록은 눌리지 않게: 홈에서 두 번 누르면 두 번째 탭이 목록 행에 닿아 상세가 열림
                fun ifResumed(action: () -> Unit) {
                    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) action()
                }
                OrderListScreen(
                    onOrderClick = { orderNo ->
                        ifResumed {
                            navController.navigate(
                                OrderDetail(
                                    orderNo
                                )
                            )
                        }
                    },
                    onRegisterClick = { ifResumed { navController.navigate(OrderRegister) } },
                )
            }
        }
        composable<MyPage> {
            TabContent(tabBarHeight) {
                MyPageScreen(
                    // 두 번 눌러도 홈까지 빠지지 않게 마이페이지만 닫음
                    onBack = { navController.popBackStack<MyPage>(inclusive = true) },
                    onPasswordChangeClick = { navController.navigate(PasswordChange(forced = false)) },
                    // 메인 화면을 모두 지워서 로그인에서 뒤로가기로 돌아오지 않게
                    onLogout = {
                        navController.clearSavedTabs()
                        navController.navigate(Login) {
                            launchSingleTop = true // 세션 만료 이동과 겹쳐도 로그인 화면은 한 장만
                            popUpTo<MainGraph> {
                                inclusive = true
                            }
                        }
                    },
                )
            }
        }
    }
}

// 탭 이동 때 저장해 둔 화면 상태(ViewModel 포함)를 지움: 다른 계정이 로그인했을 때 이전 계정의 목록이 복구되지 않게
fun NavHostController.clearSavedTabs() {
    clearBackStack<Scan>()
    clearBackStack<Stock>()
    clearBackStack<StockHistory>()
    clearBackStack<OrderList>()
}

// 하단 탭 누를 때와 같은 방식으로 탭 이동 (하단 탭 선택 표시도 같이 바뀜)
fun NavHostController.navigateToTab(tab: TabNavigation) {
    navigate(tab.toRoute()) {
        popUpTo<Home> { saveState = true } // 홈 탭 위에 쌓인 건 치우고, 치운 화면 상태 저장
        launchSingleTop = true // 지금 보이는 탭 새로 만들지 않음
        // 홈은 복구하지 않음: 홈에서 들어간 마이페이지가 다시 살아나 홈으로 못 돌아감
        restoreState = tab != TabNavigation.Home
    }
}

// 인증 화면을 백스택에서 전부 지우고 메인으로 → 홈에서 뒤로가기 누르면 앱 종료
fun NavHostController.navigateToMain() {
    navigate(MainGraph) {
        popUpTo<AuthGraph> { inclusive = true }
    }
}
