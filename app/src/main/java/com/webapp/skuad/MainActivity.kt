package com.webapp.skuad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.webapp.skuad.ui.component.BottomTabBar
import com.webapp.skuad.ui.component.TabNavigation
import com.webapp.skuad.ui.navigation.Home
import com.webapp.skuad.ui.navigation.SkuadNavHost
import com.webapp.skuad.ui.navigation.toRoute
import com.webapp.skuad.ui.theme.SkuadTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentTab = TabNavigation.entries.firstOrNull { tab ->
                backStackEntry?.destination?.hasRoute(tab.toRoute()::class) == true
            }
            SkuadTheme {

                Scaffold(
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
                        .navigationBarsPadding()
                ) { padding ->
                    SkuadNavHost(navController, Modifier.padding(padding).consumeWindowInsets(padding))
                }
            }
        }
    }
}
