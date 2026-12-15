package com.webapp.skuad.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.R
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// 새 비밀번호 조건. 화면에는 선언한 순서대로 나옴
enum class PasswordRule(@param:StringRes val label: Int) {
    Length(R.string.pw_rule_length),
    Letter(R.string.pw_rule_letter),
    Digit(R.string.pw_rule_digit),
    Different(R.string.pw_rule_different),
    MaxBytes(R.string.pw_rule_max_bytes),
    ;

    fun isMet(current: String, new: String): Boolean = new.isNotEmpty() && when (this) {
        Length -> new.length in 8..64
        Letter -> new.any { it in 'a'..'z' || it in 'A'..'Z' }
        Digit -> new.any { it in '0'..'9' }
        Different -> current.isNotEmpty() && new != current // 현재 비밀번호를 입력해야 비교 가능
        MaxBytes -> new.toByteArray().size <= 72
    }
}

data class PasswordChangeUiState(
    val current: String = "",
    val new: String = "",
    val confirm: String = "",
    val submitting: Boolean = false,
    val changed: Boolean = false,   // true면 화면이 다음으로 이동
    val error: String? = null, // 서버 문구. ""면 화면이 일반 오류 문구를 보여 줌
) {
    val metRules: Set<PasswordRule>
        get() = PasswordRule.entries.filter { it.isMet(current, new) }.toSet()
    val isConfirmMismatch: Boolean get() = confirm.isNotEmpty() && confirm != new
    val canSubmit: Boolean get() = metRules.size == PasswordRule.entries.size && confirm == new
}

@HiltViewModel
class PasswordChangeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PasswordChangeUiState())
    val uiState: StateFlow<PasswordChangeUiState> = _uiState.asStateFlow()

    fun onCurrentChange(value: String) = _uiState.update { it.copy(current = value) }

    fun onNewChange(value: String) = _uiState.update { it.copy(new = value) }

    fun onConfirmChange(value: String) = _uiState.update { it.copy(confirm = value) }

    // true가 되면 화면이 로그인으로 이동
    private val _loggedOut = MutableStateFlow(false)
    val loggedOut: StateFlow<Boolean> = _loggedOut.asStateFlow()

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit || state.submitting) return // 연타 방지

        viewModelScope.launch {
            _uiState.update { it.copy(submitting = true, error = null) }
            when (val result =
                authRepository.updatePassword(state.current, state.new, state.confirm)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        submitting = false,
                        changed = true
                    )
                }

                is ApiResult.Failure -> _uiState.update {
                    it.copy(submitting = false, error = result.message)
                }
            }
        }
    }

    fun logout() {

        if (_uiState.value.submitting) return    //변경과 로그아웃은 동시에 하지 않음

        viewModelScope.launch {

            _uiState.update { it.copy(submitting = true, error = null) }
            if (authRepository.logout()) {
                _loggedOut.value = true
            } else {
                _uiState.update { it.copy(submitting = false, error = "") }
            }
        }
    }
}
