package com.netdiscover.mobile.model

enum class DiscoveryMethod(val label: String) {
    ICMP("ICMP"),
    TCP("TCP"),
    ARP("ARP"),
    NETBIOS("NetBIOS"),
    MDNS("mDNS"),
    SSDP("UPnP/SSDP"),
    LOCAL("Yerel")
}

data class OpenPort(
    val port: Int,
    val serviceName: String,
    val banner: String? = null
)

data class SsdpDeviceInfo(
    val server: String? = null,
    val searchTarget: String? = null,
    val location: String? = null,
    val usn: String? = null,
    val friendlyName: String? = null,
    val manufacturer: String? = null,
    val modelName: String? = null,
    val modelNumber: String? = null
)

data class DiscoveredDevice(
    val ip: String,
    val macAddress: String? = null,
    val vendor: String? = null,
    val hostname: String? = null,
    val pingMs: Long? = null,
    val isGateway: Boolean = false,
    val isLocalDevice: Boolean = false,
    val openPorts: List<OpenPort> = emptyList(),
    val mdnsServices: List<String> = emptyList(),
    val ssdpInfo: SsdpDeviceInfo? = null,
    val discoveryMethods: Set<DiscoveryMethod> = emptySet()
)

data class LocalNetworkInfo(
    val localIp: String = "",
    val prefixLength: Int = 24,
    val subnetCidr: String = "",
    val gatewayIp: String? = null,
    val interfaceName: String = "",
    val isConnected: Boolean = false
)

data class ScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val devices: List<DiscoveredDevice> = emptyList(),
    val networkInfo: LocalNetworkInfo = LocalNetworkInfo(),
    val customCidr: String = "",
    val arpRestrictedNote: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedDeviceIp: String? = null,
    val isPortScanningDevice: Boolean = false,
    val portScanProgress: Float = 0f
) {
    val progress: Float
        get() = if (totalCount > 0) (scannedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

    val selectedDevice: DiscoveredDevice?
        get() = devices.firstOrNull { it.ip == selectedDeviceIp }
}
