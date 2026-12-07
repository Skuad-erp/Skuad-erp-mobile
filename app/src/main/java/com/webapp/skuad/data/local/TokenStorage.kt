package com.webapp.skuad.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

//DataStore에 토큰 저장 / 읽기
@Singleton
class TokenStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }

    suspend fun accessToken() : String? = read()[ACCESS_TOKEN]
    suspend fun refreshToken() : String? = read()[REFRESH_TOKEN]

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

        dataStore.edit {
            it[ACCESS_TOKEN] = access
            it[REFRESH_TOKEN] = refresh
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

}
