package com.webapp.skuad.ui.mypage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.auth.AuthRepository
import com.webapp.skuad.data.auth.TokenStorage
import com.webapp.skuad.domain.model.MyProfile
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LogoutState { Idle, Loading, Failed, Done }

@HiltViewModel
class MyPageViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenStorage: TokenStorage,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MyProfile>>(UiState.Loading)
    val uiState: StateFlow<UiState<MyProfile>> = _uiState.asStateFlow()

    init {
        load()
    }

    // 처음 진입, 오류 화면 "다시 시도"에서 호출
    fun load() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = authRepository.userMe()) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Failure -> UiState.Error(
                    when (result.code) {
                        401 -> AppError.Unauthorized
                        null -> AppError.Network
                        else -> AppError.Unknown(result.message)
                    },
                )
            }
        }
    }


    // 화면으로 돌아왔거나 연결이 돌아왔을 때 (비밀번호 변경 날짜 갱신). 보던 정보는 두고 다시 읽음
    fun refreshIfNeeded() {
        when (_uiState.value) {
            is UiState.Success -> viewModelScope.launch {
                val result = authRepository.userMe()
                if (result is ApiResult.Success) _uiState.value = UiState.Success(result.data)
            }
            is UiState.Error -> load()
            else -> Unit // 처음 불러오는 중
        }
    }

    private val _logoutState = MutableStateFlow(LogoutState.Idle)
    val logoutState: StateFlow<LogoutState> = _logoutState.asStateFlow()

    fun logout() {

        if (_logoutState.value == LogoutState.Loading) return    // 중복 방지

        viewModelScope.launch {
            _logoutState.value = LogoutState.Loading
            _logoutState.value =
                if (authRepository.logout()) LogoutState.Done else LogoutState.Failed
        }
    }

    fun dismissLogoutError() {
        _logoutState.value = LogoutState.Idle
    }

}
