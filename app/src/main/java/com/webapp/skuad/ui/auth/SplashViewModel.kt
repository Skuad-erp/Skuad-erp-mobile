package com.webapp.skuad.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.data.local.TokenStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

sealed interface SplashDestination {
    data object Login : SplashDestination
    data object Main : SplashDestination
}

private val SplashMinDuration = 1.seconds

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val tokenStorage: TokenStorage,
) : ViewModel() {

    // null = 아직 판단 중 (스플래시 유지)
    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            delay(SplashMinDuration)
            // 토큰 유효성은 서버가 판단(401)
            _destination.value =
                if (tokenStorage.refreshToken() != null) SplashDestination.Main else SplashDestination.Login
        }
    }
}
