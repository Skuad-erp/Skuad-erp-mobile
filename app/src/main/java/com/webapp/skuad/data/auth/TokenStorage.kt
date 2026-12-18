package com.webapp.skuad.data.auth

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.webapp.skuad.data.cache.CacheDao
import com.webapp.skuad.data.drafts.DraftDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

//DataStore에 토큰 저장 / 읽기
@Singleton
class TokenStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val draftDao: DraftDao,
    private val cacheDao: CacheDao,
) {

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val BRANCH_NAME = stringPreferencesKey("branch_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val TENANCY_CODE = stringPreferencesKey("tenancy_code") // 내 지점 코드. 발주가 내 지점 것인지 비교
        val OWNER = stringPreferencesKey("owner_employee_number") // 저장된 작업 기록의 주인
    }

    // 강제 비밀번호 변경 중에만 쓰는 토큰. 메모리에만 있어서 앱을 끄면 로그인부터 다시 시작
    @Volatile
    private var pendingAccessToken: String? = null

    fun holdTemporarily(access: String) {
        pendingAccessToken = access
    }

    // 상단에 보여 줄 소속 이름. 저장해 둬서 오프라인으로 켜도 보임
    val branchName: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[BRANCH_NAME] }

    // 오프라인에서 홈 인사말에 쓸 이름
    val userName: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[USER_NAME] }

    suspend fun tenancyCode(): String? = read()[TENANCY_CODE]

    suspend fun saveProfile(employeeNumber: String, userName: String, branchName: String?) {
        dataStore.edit {
            if (it[OWNER] == employeeNumber) {  // 응답의 사번이 지금 로그인한 사번관 같은지.
                it[USER_NAME] = userName
                if (branchName != null) it[BRANCH_NAME] = branchName
            }
        }
    }

    suspend fun accessToken(): String? = pendingAccessToken ?: read()[ACCESS_TOKEN]

    // 토큰과 주인을 한 번에 읽어야 서로 다른 계정 것이 섞이지 않음
    suspend fun tokenWithOwner(): Pair<String?, String?> {
        val prefs = read()
        return (pendingAccessToken ?: prefs[ACCESS_TOKEN]) to prefs[OWNER]
    }

    suspend fun refreshToken(): String? = read()[REFRESH_TOKEN]

    private suspend fun read(): Preferences {
        return dataStore.data
            .catch {
                if (it is IOException)
                    emit(emptyPreferences())
                else
                    throw it
            }
            .first()
    }

    suspend fun updateToken(access: String, refresh: String) {
        pendingAccessToken = null

        dataStore.edit {
            it[ACCESS_TOKEN] = access
            it[REFRESH_TOKEN] = refresh
        }
    }

    // 재발급 결과 저장. 그 사이 로그아웃이나 다시 로그인해서 토큰이 바뀌었으면 저장하지 않고 false
    suspend fun replaceTokens(usedRefresh: String, access: String, refresh: String): Boolean {
        var replaced = false
        dataStore.edit {
            if (it[REFRESH_TOKEN] == usedRefresh) {
                it[ACCESS_TOKEN] = access
                it[REFRESH_TOKEN] = refresh
                replaced = true
            }
        }
        return replaced
    }

    // 세션 만료: 토큰만 지우고 확정 전 작업 기록은 남김
    suspend fun clearTokens(userRefresh: String): Boolean {
        var cleared = false
        dataStore.edit {
            if (it[REFRESH_TOKEN] == userRefresh) {
                it.remove(ACCESS_TOKEN)
                it.remove(REFRESH_TOKEN)
                cleared = true
            }
        }
        return cleared
    }

    // 다른 사람이 로그인하면 이전 사람의 작업 기록을 지움
    suspend fun claim(employeeNumber: String, tenancyCode: String) {
        dataStore.edit {
            if (it[OWNER] != employeeNumber) {
                draftDao.deleteAll() // 이전 사람의 임시 저장 · 캐시도 같이
                cacheDao.deleteAll()
                it.clear()
            }
            it[OWNER] = employeeNumber
            it[TENANCY_CODE] = tenancyCode
        }
    }

    // 직접 로그아웃: 작업 기록까지 전부 지움
    suspend fun clear(owner: String?) {
        dataStore.edit {
            if(it[OWNER] == owner) {
                pendingAccessToken = null
                draftDao.deleteAll()
                cacheDao.deleteAll()
                it.clear()
            }
        }
    }

}
