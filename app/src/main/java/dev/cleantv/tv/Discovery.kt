package dev.cleantv.tv

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Collections

data class FoundDevice(
    val host: String,
    val port: Int,
    val name: String,
    val via: String,
)

/**
 * Two ways of finding a TV: mDNS for TVs advertising wireless debugging, and a
 * quick /24 sweep for TVs that only expose the classic port 5555.
 */
class Discovery(private val context: Context) {

    suspend fun find(windowMs: Long = 6000L): List<FoundDevice> = coroutineScope {
        val found = LinkedHashMap<String, FoundDevice>()
        val lock = Any()
        val onFound: (FoundDevice) -> Unit = { device ->
            synchronized(lock) {
                val key = "${device.host}:${device.port}"
                if (!found.containsKey(key)) found[key] = device
            }
        }

        val mdns = launch(Dispatchers.IO) { discoverMdns(onFound) }
        val sweep = launch(Dispatchers.IO) { sweepLocalNetwork(onFound) }
        delay(windowMs)
        mdns.cancel()
        sweep.cancel()
        synchronized(lock) { found.values.toList() }
    }

    @Suppress("DEPRECATION")
    private suspend fun discoverMdns(onFound: (FoundDevice) -> Unit) = withContext(Dispatchers.IO) {
        val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return@withContext
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        try {
            listOf("_adb-tls-connect._tcp", "_adb._tcp").forEach { type ->
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(serviceType: String) = Unit
                    override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                    override fun onDiscoveryStopped(serviceType: String) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

                    override fun onServiceFound(info: NsdServiceInfo) {
                        runCatching {
                            nsd.resolveService(info, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                    val host = serviceInfo.host?.hostAddress ?: return
                                    onFound(
                                        FoundDevice(
                                            host = host,
                                            port = serviceInfo.port,
                                            name = serviceInfo.serviceName.ifBlank { host },
                                            via = "mDNS",
                                        ),
                                    )
                                }
                            })
                        }
                    }
                }
                listeners += listener
                runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }
            }
            awaitCancellation()
        } finally {
            listeners.forEach { listener -> runCatching { nsd.stopServiceDiscovery(listener) } }
        }
    }

    private suspend fun sweepLocalNetwork(onFound: (FoundDevice) -> Unit) = coroutineScope {
        val prefixes = localAddresses()
            .mapNotNull { address ->
                val parts = address.split('.')
                if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}" else null
            }
            .distinct()

        if (prefixes.isEmpty()) return@coroutineScope

        val targets = prefixes.flatMap { prefix -> (1..254).map { "$prefix.$it" } }.distinct()
        val gate = Semaphore(48)
        targets.map { host ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    if (probe(host, 5555)) {
                        onFound(FoundDevice(host = host, port = 5555, name = host, via = "network"))
                    }
                }
            }
        }.awaitAll()
    }

    private fun probe(host: String, port: Int): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 400)
            true
        }
    } catch (_: Throwable) {
        false
    }

    private fun localAddresses(): List<String> = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .flatMap { network -> Collections.list(network.inetAddresses) }
            .filterIsInstance<Inet4Address>()
            .filter { !it.isLoopbackAddress && it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
            .filter { it.isNotBlank() }
    }.getOrDefault(emptyList())
}
