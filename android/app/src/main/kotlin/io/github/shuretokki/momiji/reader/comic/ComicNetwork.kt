package io.github.shuretokki.momiji.reader.comic

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/**
 * Observe whether comic loading should use a smaller prefetch window.
 *
 * Collection registers a default network callback and removes that
 * callback when collection ends.
 *
 * @return Flow of metering changes, with true for a metered or lost
 *     network, or a single true if no manager is available.
 */
internal fun ConnectivityManager?.observeMetering(): Flow<Boolean> {
    val net = this ?: return flowOf(true)
    return callbackFlow<Boolean> {
        val _ = trySend(net.isActiveNetworkMetered)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                caps: NetworkCapabilities
            ) {
                val _ = trySend(
                    !caps.hasCapability(NET_CAPABILITY_NOT_METERED)
                )
            }

            override fun onLost(network: Network) {
                val _ = trySend(true)
            }
        }
        net.registerDefaultNetworkCallback(callback)
        awaitClose { net.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
