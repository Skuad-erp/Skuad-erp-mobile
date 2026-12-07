package com.webapp.skuad.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext context: Context
) {

    private val connectManager = context.getSystemService(ConnectivityManager::class.java)

    val isOnline: Flow<Boolean> = callbackFlow {    // 콜백으로 오는 이벤트를 FLOW로 변경
        val callback = object : ConnectivityManager.NetworkCallback() {

            override fun onCapabilitiesChanged( // 네트워크 변경 시
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                //trySend : 값을 flow로 흘려보냄
                trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))    // NET_CAPABILITY_VALIDATED : 시스템이 실제로 인터넷 접속 했는지
            }

            override fun onLost(network: Network) { // 네트워크 끊겼을 때

                trySend(false)
            }
        }

        // 시작할 때 한번 확인 ( 콜백이 반응 안할 때 대응 )
        trySend(
            connectManager.getNetworkCapabilities(connectManager.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        )

        connectManager.registerDefaultNetworkCallback(callback) // 콜백 등록
        awaitClose { connectManager.unregisterNetworkCallback(callback) }   // 구독 해제 (아무도 구독 하지 않았을 때)

    }.distinctUntilChanged()    // 같은 값이 연달아 오면 거름
}