package com.netdiscover.mobile.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.netdiscover.mobile.model.LocalNetworkInfo
import java.net.Inet4Address
import java.net.NetworkInterface

class NetworkInfoProvider(private val context: Context) {

    fun getLocalNetworkInfo(): LocalNetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return LocalNetworkInfo()

        val activeNetwork = cm.activeNetwork
        val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifiOrEthernet = capabilities != null && (
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )

        val linkProperties = activeNetwork?.let { cm.getLinkProperties(it) }

        if (linkProperties != null) {
            val ipv4LinkAddr = linkProperties.linkAddresses
                .firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }

            val localIp = ipv4LinkAddr?.address?.hostAddress
            val prefixLength = ipv4LinkAddr?.prefixLength ?: 24

            val gatewayIp = linkProperties.routes
                .firstOrNull { route ->
                    route.isDefaultRoute && route.gateway is Inet4Address
                }
                ?.gateway
                ?.hostAddress

            if (localIp != null) {
                val cidr = SubnetCalculator.toCidr(localIp, prefixLength) ?: "$localIp/24"
                return LocalNetworkInfo(
                    localIp = localIp,
                    prefixLength = prefixLength,
                    subnetCidr = cidr,
                    gatewayIp = gatewayIp,
                    interfaceName = linkProperties.interfaceName ?: "wlan0",
                    isConnected = isWifiOrEthernet || localIp.isNotEmpty()
                )
            }
        }

        // Fallback to NetworkInterface enumeration
        return readFromNetworkInterfaces()
    }

    private fun readFromNetworkInterfaces(): LocalNetworkInfo {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (ifaceAddr in ni.interfaceAddresses) {
                    val addr = ifaceAddr.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val prefix = ifaceAddr.networkPrefixLength.toInt().coerceIn(8, 32)
                        val cidr = SubnetCalculator.toCidr(ip, prefix) ?: "$ip/24"
                        return LocalNetworkInfo(
                            localIp = ip,
                            prefixLength = prefix,
                            subnetCidr = cidr,
                            gatewayIp = null,
                            interfaceName = ni.name,
                            isConnected = true
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore
        }
        return LocalNetworkInfo(isConnected = false)
    }
}
