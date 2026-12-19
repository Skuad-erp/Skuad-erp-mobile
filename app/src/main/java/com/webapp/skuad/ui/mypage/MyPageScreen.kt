package com.webapp.skuad.ui.mypage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.domain.model.MyProfile
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.RefreshOnReturnOrReconnect
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.ErrorScreen
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.component.row.InfoRow
import com.webapp.skuad.ui.component.row.MenuRow
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.Spacing

// M-MY: 내 정보, 비밀번호 변경, 로그아웃
@Composable
fun MyPageScreen(
    onPasswordChangeClick: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyPageViewModel = hiltViewModel(),
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    val logoutState by viewModel.logoutState.collectAsStateWithLifecycle()

    RefreshOnReturnOrReconnect(viewModel::refreshIfNeeded)

    LaunchedEffect(logoutState) {
        if (logoutState == LogoutState.Done) onLogout()
    }

    when (val state = uiState) {
        is UiState.Success -> MyPageContent(
            profile = state.data,
            onBack = onBack,
            onPasswordChangeClick = { if (logoutState != LogoutState.Loading) onPasswordChangeClick() },
            onLogoutClick = { showLogoutDialog = true },
            modifier = modifier,
        )
        UiState.Loading -> MyPageContent(
            profile = null,
            onBack = onBack,
            onPasswordChangeClick = { if (logoutState != LogoutState.Loading) onPasswordChangeClick() },
            onLogoutClick = { showLogoutDialog = true },
            modifier = modifier,
        )
        // 조회가 실패해도 로그아웃은 할 수 있어야 함
        is UiState.Error -> Column(
            modifier = modifier
                .fillMaxSize()
                .background(SkuadTheme.colors.surface)
        ) {
            TopBar(title = stringResource(R.string.my_title), onBack = onBack)
            ErrorScreen(onRetry = viewModel::load, modifier = Modifier.weight(1f))
            MenuRow(
                title = stringResource(R.string.my_logout),
                onClick = { showLogoutDialog = true },
                modifier = Modifier.padding(horizontal = Spacing.md),
            )
        }
        UiState.Empty -> Unit // 내 정보는 항상 값이 있어 비는 경우 없음
    }

    if (showLogoutDialog) {
        SkuadDialog(
            title = stringResource(R.string.my_logout_title),
            message = stringResource(R.string.my_logout_message),
            type = DialogType.Confirm,
            confirmText = stringResource(R.string.my_logout),
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            },
            onDismiss = { showLogoutDialog = false },
        )
    }

    if (logoutState == LogoutState.Failed) {
        SkuadDialog(
            title = stringResource(R.string.my_logout_error_title),
            message = stringResource(R.string.my_logout_error_message),
            type = DialogType.Alert,
            confirmText = stringResource(R.string.my_logout_close),
            onConfirm = viewModel::dismissLogoutError,
            onDismiss = viewModel::dismissLogoutError,
        )
    }
}

@Composable
fun MyPageContent(
    profile: MyProfile?,
    onPasswordChangeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
    ) {
        TopBar(title = stringResource(R.string.my_title), onBack = onBack)
        Column(
            modifier = Modifier.padding(horizontal = Spacing.md)
        ) {
            InfoRow(label = stringResource(R.string.my_name), value = profile?.name, skeletonWidth = 42.dp)
            InfoRow(label = stringResource(R.string.my_employee_no), value = profile?.employeeNo, skeletonWidth = 51.dp)
            InfoRow(label = stringResource(R.string.my_branch), value = profile?.branchName, skeletonWidth = 78.dp)
            InfoRow(label = stringResource(R.string.my_role), value = profile?.role, skeletonWidth = 60.dp)
            InfoRow(label = stringResource(R.string.my_position), value = profile?.position, skeletonWidth = 40.dp)
            InfoRow(label = stringResource(R.string.my_joined_at), value = profile?.joinedAt, skeletonWidth = 85.dp)
            InfoRow(label = stringResource(R.string.my_last_login), value = profile?.let { it.lastLoginAt ?: "-" }, skeletonWidth = 122.dp)


            MenuRow(
                title = stringResource(R.string.my_password_change),
                modifier = Modifier.padding(top = Spacing.xs),
                subMessage = profile?.passwordChangedAt?.let { stringResource(R.string.my_password_changed_at, it) },
                isLoading = profile == null,
                skeletonWidth = 131.dp,
                onClick = onPasswordChangeClick)
            MenuRow(
                title = stringResource(R.string.my_logout),
                onClick = onLogoutClick)
        }

    }
}

@Preview
@Composable
private fun MyPageScreenPreview() {
    SkuadTheme {
        MyPageContent(
            profile = MyProfile(
                name = "정민수",
                employeeNo = "BR002",
                branchName = "서울 강남지점",
                branchCode = "GN01",
                role = "지점 직원",
                position = "주임",
                joinedAt = "2026-03-02",
                lastLoginAt = "2026-11-27 09:02",
                passwordChangedAt = "2026-04-10",
            ),
            onPasswordChangeClick = {},
            onLogoutClick = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun MyPageLoadingPreview() {
    SkuadTheme {
        MyPageContent(profile = null, onPasswordChangeClick = {}, onLogoutClick = {}, onBack = {})
    }
}
