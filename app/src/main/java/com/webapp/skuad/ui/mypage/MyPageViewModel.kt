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

enum class LogoutState { Idle, Loading, Failed, Done }

@HiltViewModel
class MyPageViewModel @Inject constructor(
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
        // shortcut: 내 정보 API 전까지 샘플 데이터, API 연결 시 호출 결과로 Success / Error
        _uiState.value = UiState.Success(
            MyProfile(
                name = "정민수",
                employeeNo = "BR002",
                branchName = "서울 강남지점",
                branchCode = "GN01",
                role = "지점 직원",
                position = "주임",
                joinedAt = "2026-03-02",
                lastLoginAt = "2026-11-27 09:02",
                passwordChangedAt = "2026-04-10",
            )
        )
    }

    private val _logoutState = MutableStateFlow(LogoutState.Idle)
    val logoutState: StateFlow<LogoutState> = _logoutState.asStateFlow()

    fun logout() {

        if (_logoutState.value == LogoutState.Loading) return    // 중복 방지

        viewModelScope.launch {
            _logoutState.value = LogoutState.Loading
            // TODO: 서버 로그아웃 API 연결 시 호출하고, 실패하면 로그아웃 실패 다이얼로그 상태로
            tokenStorage.clear()
            _logoutState.value = LogoutState.Done
        }
    }

    fun dismissLogoutError() {
        _logoutState.value = LogoutState.Idle
    }

}
