package com.mizan.bulldm.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import javax.inject.Inject
import javax.inject.Singleton

data class NetworkStatus(
    val isConnected: Boolean,
    val isWifiOrEthernet: Boolean,
)

@Singleton
class ConnectivityObserver @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _status = MutableStateFlow(currentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.value = currentStatus()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            _status.value = evaluateCapabilities(networkCapabilities)
        }

        override fun onLost(network: Network) {
            _status.value = currentStatus()
        }
    }

    init {
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }

    fun isNetworkAvailable(wifiOnly: Boolean): Boolean {
        val current = currentStatus()
        _status.value = current
        return if (wifiOnly) current.isConnected && current.isWifiOrEthernet else current.isConnected
    }

    suspend fun awaitNetworkAvailable(
        wifiOnly: Boolean,
        timeoutMs: Long = 20_000L,
        pollIntervalMs: Long = 500L,
    ): Boolean {
        if (isNetworkAvailable(wifiOnly)) return true
        val deadlineMs = System.currentTimeMillis() + timeoutMs
        while (currentCoroutineContext().isActive && System.currentTimeMillis() < deadlineMs) {
            delay(pollIntervalMs)
            if (isNetworkAvailable(wifiOnly)) return true
        }
        return isNetworkAvailable(wifiOnly)
    }

    private fun currentStatus(): NetworkStatus {
        val active = connectivityManager.activeNetwork ?: return NetworkStatus(false, false)
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return NetworkStatus(false, false)
        return evaluateCapabilities(caps)
    }

    private fun evaluateCapabilities(caps: NetworkCapabilities): NetworkStatus {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val wifiOrEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        return NetworkStatus(
            isConnected = hasInternet,
            isWifiOrEthernet = wifiOrEth,
        )
    }
}
