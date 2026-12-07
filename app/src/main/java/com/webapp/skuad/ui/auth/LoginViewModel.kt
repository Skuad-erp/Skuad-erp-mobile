package com.webapp.skuad.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.data.local.TokenStorage
import com.webapp.skuad.data.remote.model.AuthResponse
import com.webapp.skuad.data.remote.model.AuthUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class LoginUiState(
    val id: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val passwordError: String? = null,
) {
    val canSubmit: Boolean get() = id.isNotBlank() && password.isNotEmpty()
}

sealed interface LoginDestination {
    data object Main : LoginDestination
    data object PasswordChange : LoginDestination
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val tokenStorage: TokenStorage,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // 로그인 성공 후 이동할 곳. null이면 아직 로그인 전
    private val _destination = MutableStateFlow<LoginDestination?>(null)
    val destination: StateFlow<LoginDestination?> = _destination.asStateFlow()

    fun onIdChange(id: String) = _uiState.update { it.copy(id = id) }

    fun onPasswordChange(password: String) = _uiState.update { it.copy(password = password, passwordError = null) }

    fun login() {
        if (_uiState.value.isLoading) return // 연타 방지

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            // TODO : 로그인 API 전까지 가짜 응답(토큰은 UUID), API 연결 시 호출 결과로 교체
            val response = AuthResponse(
                tokenType = "Bearer",
                accessToken = UUID.randomUUID().toString(),
                accessTokenExpiresAt = "",
                refreshToken = UUID.randomUUID().toString(),
                refreshTokenExpiresAt = "",
                user = AuthUser(
                    employeeNumber = _uiState.value.id,
                    name = "정민수",
                    role = "BRANCH_STAFF",
                    tenancyType = "BRANCH",
                    tenancyCode = "WH-BR-001",
                    status = "ACTIVE",
                    passwordChangeRequired = false, // 강제 변경 화면 보려면 true
                ),
            )

            // TODO: API 연결 시 토큰 저장 전에 권한 확인(BRANCH_STAFF 외 login_permission_error)
            // TODO: 강제 변경이면 토큰을 메모리에만 두고, 비밀번호 변경(AU-04) 응답의 새 토큰을 저장
            tokenStorage.updateToken(response.accessToken, response.refreshToken)
            _uiState.update { it.copy(isLoading = false) }
            _destination.value =
                if (response.user.passwordChangeRequired) LoginDestination.PasswordChange
                else LoginDestination.Main
        }
    }
}
