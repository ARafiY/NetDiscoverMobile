package com.netdiscover.mobile.network

import android.content.Context
import com.netdiscover.mobile.model.DiscoveredDevice
import com.netdiscover.mobile.model.DiscoveryMethod
import com.netdiscover.mobile.model.LocalNetworkInfo
import com.netdiscover.mobile.model.OpenPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class ScanProgressUpdate(
    val scannedCount: Int,
    val totalCount: Int,
    val devices: List<DiscoveredDevice>,
    val arpRestrictedByOs: Boolean = false
)

class HostDiscoveryEngine(context: Context) {

    private val mdnsSsdpDiscovery = MdnsSsdpDiscovery(context)

    fun scanSubnet(
        subnetRange: SubnetRange,
        networkInfo: LocalNetworkInfo
    ): Flow<ScanProgressUpdate> = channelFlow {
        val devicesMap = ConcurrentHashMap<String, DiscoveredDevice>()
        val total = subnetRange.hostIps.size
        val scanned = AtomicInteger(0)
        var arpRestricted = false

        fun snapshotSorted(): List<DiscoveredDevice> {
            return devicesMap.values
                .map { device ->
                    val inferredVendor = VendorInference.inferVendor(
                        existingVendor = device.vendor,
                        macAddress = device.macAddress,
                        hostname = device.hostname,
                        mdnsServices = device.mdnsServices,
                        ssdpInfo = device.ssdpInfo,
                        openPorts = device.openPorts
                    )
                    if (inferredVendor != device.vendor) device.copy(vendor = inferredVendor) else device
                }
                .sortedBy { SubnetCalculator.ipToUnsignedLong(it.ip) }
        }

        // Seed local device immediately if it falls inside the scanned network
        if (networkInfo.localIp.isNotBlank()) {
            devicesMap[networkInfo.localIp] = DiscoveredDevice(
                ip = networkInfo.localIp,
                hostname = "Bu Cihaz",
                pingMs = 0L,
                isLocalDevice = true,
                isGateway = networkInfo.localIp == networkInfo.gatewayIp,
                discoveryMethods = setOf(DiscoveryMethod.LOCAL)
            )
            send(ScanProgressUpdate(0, total, snapshotSorted(), arpRestricted))
        }

        coroutineScope {
            // 1. Run SSDP (UPnP + XML) discovery in parallel
            val ssdpJob = launch(Dispatchers.IO) {
                val ssdpDevices = mdnsSsdpDiscovery.discoverSsdp()
                var changed = false
                for ((ip, info) in ssdpDevices) {
                    devicesMap.compute(ip) { _, existing ->
                        val base = existing ?: DiscoveredDevice(
                            ip = ip,
                            isGateway = ip == networkInfo.gatewayIp,
                            isLocalDevice = ip == networkInfo.localIp
                        )
                        base.copy(
                            hostname = base.hostname ?: info.friendlyName,
                            ssdpInfo = info,
                            discoveryMethods = base.discoveryMethods + DiscoveryMethod.SSDP
                        )
                    }
                    changed = true
                }
                if (changed) {
                    send(ScanProgressUpdate(scanned.get(), total, snapshotSorted(), arpRestricted))
                }
            }

            // 2. Run mDNS (Bonjour) discovery in parallel
            val mdnsJob = launch(Dispatchers.IO) {
                val mdnsDevices = mdnsSsdpDiscovery.discoverMdns()
                var changed = false
                for ((ip, result) in mdnsDevices) {
                    devicesMap.compute(ip) { _, existing ->
                        val base = existing ?: DiscoveredDevice(
                            ip = ip,
                            isGateway = ip == networkInfo.gatewayIp,
                            isLocalDevice = ip == networkInfo.localIp
                        )
                        base.copy(
                            hostname = base.hostname ?: result.hostname,
                            mdnsServices = (base.mdnsServices + result.services).distinct(),
                            discoveryMethods = base.discoveryMethods + DiscoveryMethod.MDNS
                        )
                    }
                    changed = true
                }
                if (changed) {
                    send(ScanProgressUpdate(scanned.get(), total, snapshotSorted(), arpRestricted))
                }
            }

            // 3. Active parallel IP sweep (ICMP + quick TCP fallback for firewalled hosts)
            val semaphore = Semaphore(48)
            val sweepJobs = subnetRange.hostIps.map { ip ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        if (ip != networkInfo.localIp) {
                            val probe = probeHost(ip)
                            if (probe != null) {
                                devicesMap.compute(ip) { _, existing ->
                                    val base = existing ?: DiscoveredDevice(
                                        ip = ip,
                                        isGateway = ip == networkInfo.gatewayIp,
                                        isLocalDevice = false
                                    )
                                    val mergedPorts = (base.openPorts + probe.openPorts)
                                        .distinctBy { it.port }
                                        .sortedBy { it.port }
                                    base.copy(
                                        hostname = base.hostname ?: probe.hostname,
                                        pingMs = probe.pingMs ?: base.pingMs,
                                        openPorts = mergedPorts,
                                        discoveryMethods = base.discoveryMethods + probe.methods
                                    )
                                }
                            }
                        }
                        val count = scanned.incrementAndGet()
                        if (count % 8 == 0 || count == total) {
                            send(ScanProgressUpdate(count, total, snapshotSorted(), arpRestricted))
                        }
                    }
                }
            }

            sweepJobs.awaitAll()
            ssdpJob.join()
            mdnsJob.join()

            // 4. Query NetBIOS (UDP 137) on discovered hosts to resolve MAC & computer name without root
            val netbiosSemaphore = Semaphore(16)
            val discoveredIps = devicesMap.keys.filter { it != networkInfo.localIp }
            val netbiosJobs = discoveredIps.map { ip ->
                async(Dispatchers.IO) {
                    netbiosSemaphore.withPermit {
                        val nbInfo = NetBiosResolver.query(ip)
                        if (nbInfo != null) {
                            devicesMap.compute(ip) { _, existing ->
                                val base = existing ?: return@compute null
                                val mac = base.macAddress ?: nbInfo.macAddress
                                val vendor = base.vendor ?: OuiVendorLookup.lookupVendor(mac)
                                base.copy(
                                    hostname = base.hostname ?: nbInfo.deviceName,
                                    macAddress = mac,
                                    vendor = vendor,
                                    discoveryMethods = base.discoveryMethods + DiscoveryMethod.NETBIOS
                                )
                            }
                        }
                    }
                }
            }
            netbiosJobs.awaitAll()

            // 5. Read ARP / neighbor cache after sweep (best-effort on non-root Android)
            val arpResult = withContext(Dispatchers.IO) {
                ArpAndMacResolver.readArpTable()
            }
            arpRestricted = arpResult.isRestrictedByOs

            for ((ip, mac) in arpResult.ipToMac) {
                val vendor = OuiVendorLookup.lookupVendor(mac)
                devicesMap.compute(ip) { _, existing ->
                    val base = existing ?: DiscoveredDevice(
                        ip = ip,
                        isGateway = ip == networkInfo.gatewayIp,
                        isLocalDevice = ip == networkInfo.localIp
                    )
                    base.copy(
                        macAddress = mac,
                        vendor = vendor ?: base.vendor,
                        discoveryMethods = base.discoveryMethods + DiscoveryMethod.ARP
                    )
                }
            }

            send(ScanProgressUpdate(total, total, snapshotSorted(), arpRestricted))
        }
    }

    private data class HostProbeResult(
        val pingMs: Long?,
        val hostname: String?,
        val openPorts: List<OpenPort>,
        val methods: Set<DiscoveryMethod>
    )

    private fun probeHost(ip: String): HostProbeResult? {
        val methods = mutableSetOf<DiscoveryMethod>()
        val openPorts = mutableListOf<OpenPort>()
        var pingMs: Long? = null

        val address = try {
            InetAddress.getByName(ip)
        } catch (_: Exception) {
            return null
        }

        // Fast ICMP / Echo reachability check
        val startNanos = System.nanoTime()
        val reachable = try {
            address.isReachable(320)
        } catch (_: Exception) {
            false
        }
        val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

        if (reachable) {
            pingMs = elapsedMs
            methods.add(DiscoveryMethod.ICMP)
        } else {
            // Many devices (Windows, iOS, Android) block ICMP; probe common TCP ports
            for (port in PortScanner.quickDiscoveryPorts) {
                val portStart = System.nanoTime()
                val found = PortScanner.probePort(ip, port, timeoutMs = 180, grabBanner = false)
                if (found != null) {
                    openPorts.add(found)
                    methods.add(DiscoveryMethod.TCP)
                    if (pingMs == null) {
                        pingMs = ((System.nanoTime() - portStart) / 1_000_000L).coerceAtLeast(1L)
                    }
                    break
                }
            }
        }

        if (methods.isEmpty()) return null

        // Reverse DNS hostname resolution (only for live hosts to keep scan fast)
        val resolvedHost = try {
            val host = address.canonicalHostName
            if (host.isNotBlank() && host != ip) host else null
        } catch (_: Exception) {
            null
        }

        return HostProbeResult(
            pingMs = pingMs,
            hostname = resolvedHost,
            openPorts = openPorts,
            methods = methods
        )
    }
}
