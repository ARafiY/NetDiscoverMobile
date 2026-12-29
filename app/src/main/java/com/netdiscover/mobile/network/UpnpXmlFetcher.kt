package com.netdiscover.mobile.network

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

data class UpnpXmlInfo(
    val friendlyName: String? = null,
    val manufacturer: String? = null,
    val modelName: String? = null,
    val modelNumber: String? = null
)

object UpnpXmlFetcher {

    fun fetch(locationUrl: String, timeoutMs: Int = 1500): UpnpXmlInfo? {
        return try {
            val url = URL(locationUrl)
            if (url.protocol != "http" && url.protocol != "https") return null
            val hostAddr = InetAddress.getByName(url.host)
            // Only fetch from local/private network addresses
            if (!hostAddr.isSiteLocalAddress && !hostAddr.isLinkLocalAddress) return null

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = false
            }

            try {
                if (conn.responseCode !in 200..299) return null
                val xml = conn.inputStream.bufferedReader().use { reader ->
                    val chars = CharArray(32768)
                    val read = reader.read(chars)
                    if (read > 0) String(chars, 0, read) else ""
                }
                parseXml(xml)
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseXml(xml: String): UpnpXmlInfo? {
        if (xml.isBlank()) return null
        val friendlyName = extractTag(xml, "friendlyName")
        val manufacturer = extractTag(xml, "manufacturer")
        val modelName = extractTag(xml, "modelName")
        val modelNumber = extractTag(xml, "modelNumber")

        return if (friendlyName != null || manufacturer != null || modelName != null || modelNumber != null) {
            UpnpXmlInfo(
                friendlyName = friendlyName,
                manufacturer = manufacturer,
                modelName = modelName,
                modelNumber = modelNumber
            )
        } else {
            null
        }
    }

    private fun extractTag(xml: String, tagName: String): String? {
        val regex = Regex("<(?:[a-zA-Z0-9_-]+:)?$tagName\\b[^>]*>([^<]+)</(?:[a-zA-Z0-9_-]+:)?$tagName>", RegexOption.IGNORE_CASE)
        val value = regex.find(xml)?.groupValues?.getOrNull(1)?.trim()
        return value?.takeIf { it.isNotBlank() }
    }
}
