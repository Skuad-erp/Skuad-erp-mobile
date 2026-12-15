package com.webapp.skuad.data.auth

import dagger.Lazy
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject

class TokenAuthenticator @Inject constructor(
    private val authRepository: Lazy<AuthRepository>,
    private val tokenStorage: TokenStorage,
) : Authenticator {

    // 401이면 OkHttp가 부름. 요청을 돌려주면 다시 보내고, null이면 포기
    override fun authenticate(route: Route?, response: Response): Request? {

        val request = response.request

        //로그인 실패(401)은 비밀번호 오류 . priorResponse가 있으면 이미 한번 요청 보낸 것
        if (request.url.encodedPath.endsWith("/login") || response.priorResponse != null) {
            return null
        }

        // 그 사이 다른 사람이 로그인했으면 그 사람 토큰으로 다시 보내지 않음
        if (request.tag(String::class.java) != runBlocking { tokenStorage.owner() }) return null

        val failedToken = request.header("Authorization")?.removePrefix("Bearer ") //만료 토큰
        val newToken = synchronized(this) { //동시에 여러 요청이 401이어도 한번에 하나씩
            runBlocking {
                val current = tokenStorage.accessToken()
                // 다른 요청이 이미 갱신했으면 그 토큰을 그대로 사용
                if (current != null && current != failedToken)
                    current// 앞 요청이 이미 갱신 됐으면
                else
                    authRepository.get().refresh()//재발급
            }
        } ?: return null    //재발급 실패

        return request.newBuilder().header("Authorization", "Bearer $newToken").build()//원래 요청에 토큰만 바꿔서 다시 보냄.
    }
}