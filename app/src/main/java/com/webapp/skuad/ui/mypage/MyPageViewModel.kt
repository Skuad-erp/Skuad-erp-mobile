package com.webapp.skuad.ui.mypage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.data.local.TokenStorage
import com.webapp.skuad.domain.model.MyProfile
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyPageViewModel @Inject constructor(
    private val tokenStorage: TokenStorage,
) : ViewModel() {

    // TODO: 내 정보 API 연결 시 init에서 불러와 Success / Error로 바꾸기
    private val _uiState = MutableStateFlow<UiState<MyProfile>>(UiState.Loading)
    val uiState: StateFlow<UiState<MyProfile>> = _uiState.asStateFlow()

    // true가 되면 화면이 로그인으로 이동
    private val _loggedOut = MutableStateFlow(false)
    val loggedOut: StateFlow<Boolean> = _loggedOut.asStateFlow()

    fun logout() {
        viewModelScope.launch {
            // TODO: 서버 로그아웃 API 연결 시 호출하고, 실패하면 로그아웃 실패 다이얼로그 상태로
            tokenStorage.clear()
            _loggedOut.value = true
        }
    }
}
