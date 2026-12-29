package com.netdiscover.mobile.network

import java.io.File

data class ArpResult(
    val ipToMac: Map<String, String>,
    val isRestrictedByOs: Boolean
)

object ArpAndMacResolver {

    private val macRegex = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")
    private const val ZERO_MAC = "00:00:00:00:00:00"

    /**
     * Best-effort non-root ARP/neighbor table reader.
     * Works on Android 9 (API 28) and below via /proc/net/arp and on some Android 10 devices via `ip neigh`.
     * On modern Android 10+ (SELinux enforced), gracefully reports restriction instead of failing.
     */
    fun readArpTable(): ArpResult {
        val resultMap = mutableMapOf<String, String>()
        var readSucceeded = false

        // 1. Try /proc/net/arp
        try {
            val arpFile = File("/proc/net/arp")
            if (arpFile.exists() && arpFile.canRead()) {
                val content = arpFile.readText()
                resultMap.putAll(parseProcNetArp(content))
                readSucceeded = true
            }
        } catch (_: Exception) {
            // Restricted by SELinux on Android 10+
        }

        // 2. Fallback: Try `ip neigh show`
        if (resultMap.isEmpty()) {
            try {
                val process = ProcessBuilder("ip", "neigh", "show")
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().use { it.readText() }
                val exitCode = process.waitFor()
                if (exitCode == 0 && output.isNotBlank() && !output.contains("Permission denied", ignoreCase = true)) {
                    val parsed = parseIpNeigh(output)
                    if (parsed.isNotEmpty()) {
                        resultMap.putAll(parsed)
                        readSucceeded = true
                    }
                }
            } catch (_: Exception) {
                // Restricted on modern Android
            }
        }

        return ArpResult(
            ipToMac = resultMap,
            isRestrictedByOs = !readSucceeded
        )
    }

    internal fun parseProcNetArp(content: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val lines = content.lineSequence().drop(1) // Skip header
        for (line in lines) {
            val tokens = line.trim().split(Regex("\\s+"))
            if (tokens.size >= 4) {
                val ip = tokens[0]
                val mac = tokens[3].uppercase()
                if (SubnetCalculator.ipToInt(ip) != null && isValidMac(mac)) {
                    map[ip] = mac
                }
            }
        }
        return map
    }

    internal fun parseIpNeigh(output: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (line in output.lineSequence()) {
            val tokens = line.trim().split(Regex("\\s+"))
            if (tokens.isEmpty()) continue
            val ip = tokens[0]
            if (SubnetCalculator.ipToInt(ip) == null) continue
            val lladdrIdx = tokens.indexOf("lladdr")
            if (lladdrIdx != -1 && lladdrIdx + 1 < tokens.size) {
                val mac = tokens[lladdrIdx + 1].uppercase()
                if (isValidMac(mac)) {
                    map[ip] = mac
                }
            }
        }
        return map
    }

    fun isValidMac(mac: String): Boolean {
        val upper = mac.uppercase()
        return macRegex.matches(upper) && upper != ZERO_MAC && upper != "FF:FF:FF:FF:FF:FF"
    }
}
