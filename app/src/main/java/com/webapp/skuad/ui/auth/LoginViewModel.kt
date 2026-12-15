package com.webapp.skuad.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.R
import com.webapp.skuad.data.auth.AuthRepository
import com.webapp.skuad.data.auth.LoginResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val id: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMsg: String? = null,          // 서버가 준 실패 문구
    @StringRes val errorRes: Int? = null,  // 앱 리소스 문구 (서버 문구가 없을 때)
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
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // 로그인 성공 후 이동할 곳. null이면 아직 로그인 전
    private val _destination = MutableStateFlow<LoginDestination?>(null)
    val destination: StateFlow<LoginDestination?> = _destination.asStateFlow()

    fun onIdChange(id: String) = _uiState.update { it.copy(id = id) }

    fun onPasswordChange(password: String) =
        _uiState.update { it.copy(password = password, passwordError = null) }

    fun login() {
        if (_uiState.value.isLoading) return // 연타 방지

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMsg = null, errorRes = null) }

            val result = authRepository.login(
                epNumber = _uiState.value.id,
                password = _uiState.value.password
            )

            _uiState.update { it.copy(isLoading = false) }
            when (result) {
                is LoginResult.Failure ->
                    if (result.msg.isBlank()) setErrorRes(R.string.common_error_desc) else setErrorMsg(result.msg)
                LoginResult.NotAllowed -> setErrorRes(R.string.login_permission_error)
                LoginResult.PasswordChangeRequired -> _destination.value =
                    LoginDestination.PasswordChange

                LoginResult.Success -> _destination.value = LoginDestination.Main
            }
        }
    }

    fun userMe() {

    }

    private fun setErrorMsg(msg: String) = _uiState.update { it.copy(errorMsg = msg, errorRes = null) }

    private fun setErrorRes(@StringRes res: Int) = _uiState.update { it.copy(errorMsg = null, errorRes = res) }
}
