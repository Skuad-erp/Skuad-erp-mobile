package com.webapp.skuad.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadTextField
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-LOGIN: 사번 + 비밀번호 로그인

private val TitleTextStyle =
    SkuadTypography.Title.copy(
        fontSize = 28.sp,
        lineHeight = 33.sp,
        fontWeight = FontWeight.SemiBold
    )
private val ContentTopPadding = 100.dp

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onPasswordChangeRequired: () -> Unit, // PENDING 계정: 비밀번호 변경 강제
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LoginContent(
        id = uiState.id,
        onIdChange = viewModel::onIdChange,
        password = uiState.password,
        onPasswordChange = viewModel::onPasswordChange,
        isEnable = uiState.canSubmit,
        isLoading = uiState.isLoading,
        error = uiState.error,
        passwordError = uiState.passwordError,
        onSubmit = onPasswordChangeRequired, // TODO: 로그인 API 연결 시 viewModel::login으로 되돌리기
        modifier = modifier,
    )
}

@Composable
private fun LoginContent(
    id: String,
    onIdChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isEnable: Boolean,
    isLoading: Boolean,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null, // 로그인 실패 문구. 있으면 하단 안내 문구 대신 표시
    passwordError: String? = null, // 비밀번호 칸 바로 아래 표시 (400)
) {

    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } } // 빈 곳을 탭하면 키보드 닫기
            .imePadding() // 키보드가 올라와도 버튼까지 스크롤할 수 있게
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.md, top = ContentTopPadding, end = Spacing.md, bottom = Spacing.md),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                text = stringResource(R.string.login_title),
                style = TitleTextStyle,
                color = SkuadTheme.colors.text
            )
            Text(
                text = stringResource(R.string.login_desc),
                style = SkuadTypography.Small,
                color = SkuadTheme.colors.textSecondary
            )
        }

        Spacer(Modifier.height(40.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            SkuadTextField(
                value = id,
                onValueChange = onIdChange,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.login_id_label),
                placeholder = stringResource(R.string.login_id_placeholder),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                ),
            )

            SkuadTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.login_password_label),
                placeholder = stringResource(R.string.login_password_placeholder),
                error = passwordError,
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        defaultKeyboardAction(ImeAction.Done) // 키보드 닫기
                        if (isEnable && !isLoading) onSubmit()
                    }
                ),
                trailing = {
                    Text(
                        text = stringResource(
                            if (passwordVisible) R.string.login_password_hide else R.string.login_password_show
                        ),
                        style = SkuadTypography.BodyStrong,
                        color = SkuadTheme.colors.primary,
                        modifier = Modifier.clickable(role = Role.Button) {
                            passwordVisible = !passwordVisible
                        }
                    )
                }
            )
        }

        Spacer(Modifier.height(Spacing.xl))

        SkuadButton(
            text = stringResource(R.string.login_submit),
            onClick = onSubmit,
            enabled = isEnable,
            loading = isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = error ?: stringResource(R.string.login_help),
            style = SkuadTypography.Small,
            color = if (error != null) SkuadTheme.colors.danger else SkuadTheme.colors.textSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {

    SkuadTheme {
        LoginContent(
            id = "",
            onIdChange = {},
            password = "",
            onPasswordChange = {},
            onSubmit = {},
            isEnable = false,
            isLoading = false,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenErrorPreview() {

    SkuadTheme {
        LoginContent(
            id = "BR002",
            onIdChange = {},
            password = "12345678",
            onPasswordChange = {},
            onSubmit = {},
            isEnable = true,
            isLoading = false,
            error = "사번 또는 비밀번호가 일치하지 않습니다",
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPasswordErrorPreview() {

    SkuadTheme {
        LoginContent(
            id = "BR002",
            onIdChange = {},
            password = "12345678",
            onPasswordChange = {},
            onSubmit = {},
            isEnable = true,
            isLoading = false,
            passwordError = "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.",
        )
    }
}
