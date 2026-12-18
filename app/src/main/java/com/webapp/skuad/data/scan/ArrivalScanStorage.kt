package com.webapp.skuad.data.scan

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

// 확정 전까지 센 도착 수량 (SKU → 합계). 세션 저장소를 같이 써서 직접 로그아웃하거나 다른 사람이 로그인하면 지워짐 (세션 만료로는 안 지움)
@Singleton
class ArrivalScanStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    private companion object {
        val TOTALS = stringPreferencesKey("arrival_scan_totals")
        val SAVED_AT = longPreferencesKey("arrival_scan_saved_at")
    }

    private val data = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val totals: Flow<Map<String, Int>> = data.map { decode(it) }

    val savedAtFlow: Flow<Long?> = data.map { if (decode(it).isEmpty()) null else it[SAVED_AT] }

    // 마지막으로 저장한 시각, 남은 기록이 없으면 null
    suspend fun savedAt(): Long? = data.first().let { if (decode(it).isEmpty()) null else it[SAVED_AT] }

    suspend fun update(transform: (Map<String, Int>) -> Map<String, Int>) {
        dataStore.edit {
            it[TOTALS] = Json.encodeToString(transform(decode(it)))
            it[SAVED_AT] = System.currentTimeMillis()
        }
    }

    private fun decode(preferences: Preferences): Map<String, Int> =
        preferences[TOTALS]?.let { Json.decodeFromString<Map<String, Int>>(it) }.orEmpty()
}
