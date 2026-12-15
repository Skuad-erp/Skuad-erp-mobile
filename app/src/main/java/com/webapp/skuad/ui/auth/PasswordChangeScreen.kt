package com.webapp.skuad.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.SkuadPasswordField
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing

// M-PW: 비밀번호 변경. forced = 로그인 직후 강제 변경(뒤로가기 대신 로그아웃), false = 마이에서 자율 변경
@Composable
fun PasswordChangeScreen(
    forced: Boolean,
    onChanged: () -> Unit,
    onBack: () -> Unit, // 자율: 뒤로가기
    onLogout: () -> Unit, // 강제: 로그아웃
    modifier: Modifier = Modifier,
    viewModel: PasswordChangeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loggedOut by viewModel.loggedOut.collectAsStateWithLifecycle()

    LaunchedEffect(loggedOut) {
        if (loggedOut) onLogout()
    }
    // 변경에 성공했을 때만 다음 화면으로
    LaunchedEffect(uiState.changed) {
        if (uiState.changed) onChanged()
    }

    PasswordChangeContent(
        forced = forced,
        uiState = uiState,
        onCurrentChange = viewModel::onCurrentChange,
        onNewChange = viewModel::onNewChange,
        onConfirmChange = viewModel::onConfirmChange,
        onSubmit = viewModel::submit,
        onBack = onBack,
        onLogout = viewModel::logout,
        modifier = modifier,
    )
}

@Composable
private fun PasswordChangeContent(
    forced: Boolean,
    uiState: PasswordChangeUiState,
    onCurrentChange: (String) -> Unit,
    onNewChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } } // 빈 곳을 탭하면 키보드 닫기
            .imePadding(),
    ) {
        TopBar(
            title = stringResource(R.string.pw_title),
            onBack = if (forced) null else onBack,
            trailing = if (forced) {
                {
                    Text(
                        text = stringResource(R.string.pw_logout),
                        style = SkuadTypography.BodyStrong,
                        color = SkuadTheme.colors.textSecondary,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onLogout),
                    )
                }
            } else {
                null
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md),
        ) {
            Text(
                text = stringResource(if (forced) R.string.pw_desc_forced else R.string.pw_desc),
                style = SkuadTypography.Small,
                color = SkuadTheme.colors.textSecondary,
            )

            Spacer(Modifier.height(48.dp))

            Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                SkuadPasswordField(
                    value = uiState.current,
                    onValueChange = onCurrentChange,
                    label = stringResource(if (forced) R.string.pw_current_label_forced else R.string.pw_current_label),
                )
                SkuadPasswordField(
                    value = uiState.new,
                    onValueChange = onNewChange,
                    label = stringResource(R.string.pw_new_label),
                )
                SkuadPasswordField(
                    value = uiState.confirm,
                    onValueChange = onConfirmChange,
                    label = stringResource(R.string.pw_confirm_label),
                    placeholder = stringResource(R.string.pw_confirm_placeholder),
                    error = if (uiState.isConfirmMismatch) stringResource(R.string.pw_confirm_mismatch) else null,
                    imeAction = ImeAction.Done,
                    onDone = { if (uiState.canSubmit) onSubmit() },
                )
            }

            Column(
                modifier = Modifier.padding(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                val metRules = uiState.metRules
                PasswordRule.entries.forEach { rule ->
                    PasswordRuleRow(label = stringResource(rule.label), isMet = rule in metRules)
                }
            }
        }

        uiState.error?.let {
            Text(
                text = it.ifBlank { stringResource(R.string.common_error_desc) },
                style = SkuadTypography.Caption,
                color = SkuadTheme.colors.danger,
                modifier = Modifier.padding(horizontal = Spacing.md),
            )
        }

        SkuadButton(
            text = stringResource(R.string.pw_submit),
            onClick = onSubmit,
            enabled = uiState.canSubmit && !uiState.submitting,
            loading = uiState.submitting,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.md, top = Spacing.xs, bottom = Spacing.lg),
        )
    }
}

// 조건 한 줄: 충족 ✓ 남색 / 미충족 – 회색
@Composable
private fun PasswordRuleRow(label: String, isMet: Boolean) {
    val state = stringResource(if (isMet) R.string.pw_rule_met else R.string.pw_rule_unmet)
    val color = if (isMet) SkuadTheme.colors.primary else SkuadTheme.colors.textSecondary

    Row(modifier = Modifier.semantics(mergeDescendants = true) { stateDescription = state }) {
        Text(
            text = if (isMet) "✓" else "–",
            style = SkuadTypography.Caption,
            color = color,
            modifier = Modifier
                .width(20.dp)
                .clearAndSetSemantics {}, // 기호 대신 "충족 / 미충족"으로 읽음
        )
        Text(text = label, style = SkuadTypography.Caption, color = color)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PasswordChangeForcedPreview() {
    SkuadTheme {
        PasswordChangeContent(
            forced = true,
            uiState = PasswordChangeUiState(current = "old12345", new = "password"),
            onCurrentChange = {},
            onNewChange = {},
            onConfirmChange = {},
            onSubmit = {},
            onBack = {},
            onLogout = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PasswordChangePreview() {
    SkuadTheme {
        PasswordChangeContent(
            forced = false,
            uiState = PasswordChangeUiState(current = "old12345", new = "new12345", confirm = "new12345"),
            onCurrentChange = {},
            onNewChange = {},
            onConfirmChange = {},
            onSubmit = {},
            onBack = {},
            onLogout = {},
        )
    }
}
