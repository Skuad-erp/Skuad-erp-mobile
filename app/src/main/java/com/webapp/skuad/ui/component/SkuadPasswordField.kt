package com.webapp.skuad.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.webapp.skuad.R
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography

// 비밀번호 입력칸: 오른쪽 "표시 / 숨기기"로 글자를 보이거나 가림
@Composable
fun SkuadPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    var visible by rememberSaveable { mutableStateOf(false) }

    SkuadTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = label,
        placeholder = placeholder,
        error = error,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus() // 포커스를 풀고 키보드 닫기
                onDone()
            },
        ),
        trailing = {
            Text(
                text = stringResource(if (visible) R.string.login_password_hide else R.string.login_password_show),
                style = SkuadTypography.BodyStrong,
                color = SkuadTheme.colors.primary,
                modifier = Modifier.clickable(role = Role.Button) { visible = !visible },
            )
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun SkuadPasswordFieldPreview() {
    SkuadTheme {
        SkuadPasswordField(value = "12345678", onValueChange = {}, label = "비밀번호")
    }
}
