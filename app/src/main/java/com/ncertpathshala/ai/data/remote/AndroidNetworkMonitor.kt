package com.ncertpathshala.ai.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import com.ncertpathshala.ai.domain.repository.NetworkMonitor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow

class AndroidNetworkMonitor(private val context: Context) : NetworkMonitor {
    override fun available(): Flow<Unit> {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return emptyFlow()
        return callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(Unit)
                }
            }
            manager.registerDefaultNetworkCallback(callback)
            awaitClose { manager.unregisterNetworkCallback(callback) }
        }
    }
}
