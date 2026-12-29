package com.netdiscover.mobile.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.netdiscover.mobile.model.SsdpDeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap

data class MdnsHostResult(
    val hostname: String? = null,
    val services: Set<String> = emptySet()
)

class MdnsSsdpDiscovery(private val context: Context) {

    private val mdnsServiceTypes = listOf(
        "_http._tcp.",
        "_ssh._tcp.",
        "_smb._tcp.",
        "_workstation._tcp.",
        "_googlecast._tcp.",
        "_airplay._tcp.",
        "_ipp._tcp."
    )

    /**
     * Sends an SSDP M-SEARCH multicast probe (UPnP) and collects responding devices by IP.
     */
    suspend fun discoverSsdp(listenDurationMs: Long = 2200L): Map<String, SsdpDeviceInfo> =
        withContext(Dispatchers.IO) {
            val results = mutableMapOf<String, SsdpDeviceInfo>()
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = try {
                wifiManager?.createMulticastLock("NetDiscoverSsdpLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (_: Exception) {
                null
            }

            try {
                DatagramSocket().use { socket ->
                    socket.soTimeout = 400
                    val searchMessage = buildString {
                        append("M-SEARCH * HTTP/1.1\r\n")
                        append("HOST: 239.255.255.250:1900\r\n")
                        append("MAN: \"ssdp:discover\"\r\n")
                        append("MX: 2\r\n")
                        append("ST: ssdp:all\r\n")
                        append("\r\n")
                    }.toByteArray()

                    val group = InetAddress.getByName("239.255.255.250")
                    val packet = DatagramPacket(searchMessage, searchMessage.size, group, 1900)
                    socket.send(packet)

                    val deadline = System.currentTimeMillis() + listenDurationMs
                    val buffer = ByteArray(4096)

                    while (System.currentTimeMillis() < deadline) {
                        val receivePacket = DatagramPacket(buffer, buffer.size)
                        try {
                            socket.receive(receivePacket)
                            val sourceIp = receivePacket.address?.hostAddress ?: continue
                            val responseText = String(receivePacket.data, 0, receivePacket.length)
                            val parsed = parseSsdpResponse(responseText)
                            if (sourceIp !in results) {
                                results[sourceIp] = parsed
                            }
                        } catch (_: SocketTimeoutException) {
                            // Continue until deadline
                        }
                    }
                }
            } catch (_: Exception) {
                // Multicast might be blocked on some networks
            } finally {
                try {
                    if (multicastLock?.isHeld == true) multicastLock.release()
                } catch (_: Exception) {
                }
            }

            // Fetch UPnP XML device description in parallel for discovered Location URLs
            val enriched = coroutineScope {
                results.entries.map { (ip, info) ->
                    async {
                        val xml = info.location?.let { UpnpXmlFetcher.fetch(it) }
                        if (xml != null) {
                            ip to info.copy(
                                friendlyName = xml.friendlyName,
                                manufacturer = xml.manufacturer,
                                modelName = xml.modelName,
                                modelNumber = xml.modelNumber
                            )
                        } else {
                            ip to info
                        }
                    }
                }.awaitAll().toMap()
            }

            enriched
        }

    /**
     * Uses Android NsdManager (non-root Bonjour/mDNS) to discover local network services.
     */
    @Suppress("DEPRECATION")
    suspend fun discoverMdns(listenDurationMs: Long = 2600L): Map<String, MdnsHostResult> =
        withContext(Dispatchers.IO) {
            val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
                ?: return@withContext emptyMap()

            val results = ConcurrentHashMap<String, MdnsHostResult>()
            val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = try {
                wifiManager?.createMulticastLock("NetDiscoverMdnsLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (_: Exception) {
                null
            }

            try {
                for (serviceType in mdnsServiceTypes) {
                    val listener = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {}
                        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                            try {
                                nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                                        val host = resolved.host
                                        if (host is Inet4Address) {
                                            val ip = host.hostAddress ?: return
                                            val cleanType = resolved.serviceType.trim('.')
                                            val label = "${resolved.serviceName} ($cleanType:${resolved.port})"
                                            results.compute(ip) { _, existing ->
                                                val prevServices = existing?.services.orEmpty()
                                                MdnsHostResult(
                                                    hostname = existing?.hostname ?: resolved.serviceName,
                                                    services = prevServices + label
                                                )
                                            }
                                        }
                                    }
                                })
                            } catch (_: Exception) {
                                // NsdManager can throw if busy resolving another service
                            }
                        }

                        override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                        override fun onDiscoveryStopped(serviceType: String) {}
                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    }

                    try {
                        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                        activeListeners.add(listener)
                    } catch (_: Exception) {
                    }
                }

                delay(listenDurationMs)
            } finally {
                for (listener in activeListeners) {
                    try {
                        nsdManager.stopServiceDiscovery(listener)
                    } catch (_: Exception) {
                    }
                }
                try {
                    if (multicastLock?.isHeld == true) multicastLock.release()
                } catch (_: Exception) {
                }
            }

            results.toMap()
        }

    internal fun parseSsdpResponse(raw: String): SsdpDeviceInfo {
        var server: String? = null
        var st: String? = null
        var location: String? = null
        var usn: String? = null

        for (line in raw.lineSequence()) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim().uppercase()
            val value = line.substring(idx + 1).trim()
            when (key) {
                "SERVER" -> server = value
                "ST" -> st = value
                "LOCATION" -> location = value
                "USN" -> usn = value
            }
        }

        return SsdpDeviceInfo(
            server = server,
            searchTarget = st,
            location = location,
            usn = usn
        )
    }
}
