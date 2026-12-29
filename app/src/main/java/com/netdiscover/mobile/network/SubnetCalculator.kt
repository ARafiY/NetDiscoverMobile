package com.netdiscover.mobile.network

data class SubnetRange(
    val cidr: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val prefixLength: Int,
    val hostIps: List<String>,
    val wasTruncated: Boolean = false
)

object SubnetCalculator {

    private const val MAX_SCAN_HOSTS = 1024

    fun ipToInt(ip: String): Int? {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return null
        var result = 0
        for (part in parts) {
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255) return null
            result = (result shl 8) or octet
        }
        return result
    }

    fun intToIp(value: Int): String {
        return "${(value ushr 24) and 0xFF}.${(value ushr 16) and 0xFF}.${(value ushr 8) and 0xFF}.${value and 0xFF}"
    }

    fun ipToUnsignedLong(ip: String): Long {
        val intVal = ipToInt(ip) ?: return Long.MAX_VALUE
        return intVal.toLong() and 0xFFFFFFFFL
    }

    fun toCidr(ip: String, prefixLength: Int): String? {
        val ipInt = ipToInt(ip) ?: return null
        if (prefixLength !in 0..32) return null
        val mask = prefixToMask(prefixLength)
        val networkInt = ipInt and mask
        return "${intToIp(networkInt)}/$prefixLength"
    }

    fun parseCidr(cidrInput: String, maxHosts: Int = MAX_SCAN_HOSTS): SubnetRange? {
        val trimmed = cidrInput.trim()
        val parts = trimmed.split("/")
        if (parts.size != 2) return null

        val ipInt = ipToInt(parts[0]) ?: return null
        val prefix = parts[1].toIntOrNull() ?: return null
        if (prefix !in 8..32) return null

        val mask = prefixToMask(prefix)
        val networkInt = ipInt and mask
        val broadcastInt = networkInt or mask.inv()

        val networkLong = networkInt.toLong() and 0xFFFFFFFFL
        val broadcastLong = broadcastInt.toLong() and 0xFFFFFFFFL

        if (prefix == 32) {
            val single = intToIp(networkInt)
            return SubnetRange(
                cidr = "$single/32",
                networkAddress = single,
                broadcastAddress = single,
                prefixLength = 32,
                hostIps = listOf(single)
            )
        }

        if (prefix == 31) {
            val hosts = listOf(intToIp(networkInt), intToIp(broadcastInt))
            return SubnetRange(
                cidr = "${intToIp(networkInt)}/31",
                networkAddress = intToIp(networkInt),
                broadcastAddress = intToIp(broadcastInt),
                prefixLength = 31,
                hostIps = hosts
            )
        }

        val firstHost = networkLong + 1
        val lastHost = broadcastLong - 1
        val totalHosts = (lastHost - firstHost + 1).coerceAtLeast(0L)
        val limitedCount = totalHosts.coerceAtMost(maxHosts.toLong()).toInt()

        val hosts = ArrayList<String>(limitedCount)
        for (i in 0 until limitedCount) {
            hosts.add(intToIp((firstHost + i).toInt()))
        }

        return SubnetRange(
            cidr = "${intToIp(networkInt)}/$prefix",
            networkAddress = intToIp(networkInt),
            broadcastAddress = intToIp(broadcastInt),
            prefixLength = prefix,
            hostIps = hosts,
            wasTruncated = totalHosts > maxHosts
        )
    }

    private fun prefixToMask(prefixLength: Int): Int {
        return when {
            prefixLength <= 0 -> 0
            prefixLength >= 32 -> -1
            else -> (-1) shl (32 - prefixLength)
        }
    }
}
