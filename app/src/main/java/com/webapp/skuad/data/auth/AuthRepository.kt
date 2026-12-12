package com.webapp.skuad.data.auth

import com.webapp.skuad.data.auth.LoginResult.*
import com.webapp.skuad.data.auth.model.LoginRequest
import com.webapp.skuad.data.local.TokenStorage
import com.webapp.skuad.data.remote.ApiResult
import com.webapp.skuad.data.remote.apiCall
import com.webapp.skuad.domain.model.Role
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LoginResult {
    data object Success : LoginResult
    data object PasswordChangeRequired : LoginResult
    data object NotAllowed : LoginResult
    data class Failure(val code: String , val msg : String ) : LoginResult
}

@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val tokenStorage: TokenStorage,
) {
    suspend fun login(epNumber: String, password: String): LoginResult {

        val result = apiCall {
            api.login(
                LoginRequest(
                    employeeNumber = epNumber,
                    password = password
                )
            )
        }

        val auth = when (result) {
            is ApiResult.Failure -> return LoginResult.Failure(result.code , result.message)
            is ApiResult.Success -> result.data
        }

        //지점 현장 직원 권환 확인
        if (Role.from(auth.user.role) != Role.BRANCH_STAFF) {
            return LoginResult.NotAllowed
        }

        tokenStorage.updateToken(auth.accessToken, auth.refreshToken)

        return if (auth.user.passwordChangeRequired) {
            LoginResult.PasswordChangeRequired
        } else {
            LoginResult.Success
        }
    }
}