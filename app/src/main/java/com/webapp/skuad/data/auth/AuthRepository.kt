package com.webapp.skuad.data.auth

import com.webapp.skuad.core.di.NoAuth
import com.webapp.skuad.core.network.ApiResponse
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.core.network.apiCall
import com.webapp.skuad.data.auth.model.LoginRequest
import com.webapp.skuad.data.auth.model.PasswordRequest
import com.webapp.skuad.data.auth.model.TokenRefreshRequest
import com.webapp.skuad.data.auth.model.toMyProfile
import com.webapp.skuad.domain.model.MyProfile
import com.webapp.skuad.domain.model.Role
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LoginResult {
    data object Success : LoginResult
    data object PasswordChangeRequired : LoginResult
    data object NotAllowed : LoginResult
    data class Failure(val code: Int?, val msg: String) : LoginResult
}

@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,   //기본
    @NoAuth private val refreshApi: AuthApi,   //재발급 용
    private val tokenStorage: TokenStorage,
) {
    // 재발급이 거절됐을 때만 알림. 직접 로그아웃은 해당 없음
    private val _sessionExpired = Channel<Unit>(Channel.CONFLATED)
    val sessionExpired = _sessionExpired.receiveAsFlow()
    val branchName = tokenStorage.branchName
    val userName = tokenStorage.userName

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
            is ApiResult.Failure -> return LoginResult.Failure(result.code, result.message)
            is ApiResult.Success -> result.data
        }

        //지점 현장 직원 권환 확인
        if (Role.from(auth.user.role) != Role.BRANCH_STAFF) {
            return LoginResult.NotAllowed
        }

        tokenStorage.claim(auth.user.employeeNumber, auth.user.tenancyCode)
        return if (auth.user.passwordChangeRequired) {
            tokenStorage.holdTemporarily(auth.accessToken) // 비밀번호를 바꾸기 전에는 저장하지 않음
            LoginResult.PasswordChangeRequired
        } else {
            tokenStorage.updateToken(auth.accessToken, auth.refreshToken)
            LoginResult.Success
        }
    }

    suspend fun refresh(): String? {

        val refreshToken = tokenStorage.refreshToken() ?: return null

        val result = apiCall {
            refreshApi.refresh(TokenRefreshRequest(refreshToken = refreshToken))
        }

        return when (result) {
            is ApiResult.Failure -> {
                if (result.code == 401 || result.code == 403) {
                    if (tokenStorage.clearTokens(refreshToken)) {
                        _sessionExpired.trySend(Unit)
                    }
                }
                null
            }

            is ApiResult.Success -> {
                val saved = tokenStorage.replaceTokens(
                    refreshToken,
                    result.data.accessToken,
                    result.data.refreshToken
                )
                if (saved) result.data.accessToken else null
            }
        }
    }

    suspend fun userMe(): ApiResult<MyProfile> {

        return when (val result = apiCall { api.userMe() }) {
            is ApiResult.Failure -> result                                  // 실패는 그대로 전달
            is ApiResult.Success -> {
                val user = result.data
                val tenancies = apiCall { api.tenancies() }
                // 이름을 못 가져와도 내 정보는 보여 줌
                val name = (tenancies as? ApiResult.Success)?.data?.items
                    ?.firstOrNull { it.code == user.tenancyCode }?.name
                try {
                    tokenStorage.saveProfile(user.employeeNumber, user.name, name)
                } catch (e: IOException) {
                    return ApiResult.Failure(null, e.message.orEmpty())
                }
                ApiResult.Success(user.toMyProfile(name ?: user.tenancyCode))
            }

        }
    }

    suspend fun logout(): Boolean {

        val owner = tokenStorage.tokenWithOwner().second    //요청 전에 읽음

        val result = apiCall {
            val response = api.logout()
            ApiResponse(response.success, Unit, response.error) //  성공 시 데이터가 null 이라 unit으로 채움
        }

        val loggedOut = result is ApiResult.Success || tokenStorage.accessToken() == null
        if (loggedOut) tokenStorage.clear(owner)
        return loggedOut
    }

    suspend fun updatePassword(
        currentPw: String,
        newPw: String,
        newPwConfirm: String
    ): ApiResult<Unit> {

        return when (val result = apiCall {
            api.updatePassword(
                PasswordRequest(
                    currentPw,
                    newPw,
                    newPwConfirm
                )
            )
        }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> {
                tokenStorage.updateToken(result.data.accessToken, result.data.refreshToken)
                ApiResult.Success(Unit)
            }
        }
    }

}