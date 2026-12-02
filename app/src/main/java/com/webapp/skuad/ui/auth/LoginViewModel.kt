package com.webapp.skuad.ui.auth

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

@HiltViewModel
class LoginViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onIdChange(id: String) = _uiState.update { it.copy(id = id) }

    fun onPasswordChange(password: String) = _uiState.update { it.copy(password = password, passwordError = null) }

    fun login() {
        // TODO: 로그인 API 연결
    }
}
