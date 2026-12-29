package com.netdiscover.mobile.network

import com.netdiscover.mobile.model.OpenPort
import com.netdiscover.mobile.model.SsdpDeviceInfo

object VendorInference {

    private val keywordRules: List<Pair<Regex, String>> = listOf(
        Regex("samsung", RegexOption.IGNORE_CASE) to "Samsung Electronics",
        Regex("apple|airplay|airport|macbook|iphone|ipad|homepod", RegexOption.IGNORE_CASE) to "Apple, Inc.",
        Regex("google|chromecast|googlecast|nest", RegexOption.IGNORE_CASE) to "Google, Inc.",
        Regex("xiaomi|redmi|mi\\s?box|mi\\s?tv", RegexOption.IGNORE_CASE) to "Xiaomi Communications",
        Regex("huawei", RegexOption.IGNORE_CASE) to "Huawei Technologies",
        Regex("tp-link|tplink", RegexOption.IGNORE_CASE) to "TP-Link Technologies",
        Regex("asus", RegexOption.IGNORE_CASE) to "ASUSTek Computer",
        Regex("zyxel", RegexOption.IGNORE_CASE) to "Zyxel Communications",
        Regex("keenetic", RegexOption.IGNORE_CASE) to "Keenetic Limited",
        Regex("zte", RegexOption.IGNORE_CASE) to "ZTE Corporation",
        Regex("lg\\s?electronics|webos|lg-tv", RegexOption.IGNORE_CASE) to "LG Electronics",
        Regex("sony|bravia|playstation", RegexOption.IGNORE_CASE) to "Sony Corporation",
        Regex("philips|hue", RegexOption.IGNORE_CASE) to "Philips",
        Regex("sonos", RegexOption.IGNORE_CASE) to "Sonos, Inc.",
        Regex("synology", RegexOption.IGNORE_CASE) to "Synology Inc.",
        Regex("qnap", RegexOption.IGNORE_CASE) to "QNAP Systems",
        Regex("raspberrypi|raspbian", RegexOption.IGNORE_CASE) to "Raspberry Pi",
        Regex("mikrotik|routeros", RegexOption.IGNORE_CASE) to "MikroTik",
        Regex("ubiquiti|unifi", RegexOption.IGNORE_CASE) to "Ubiquiti Inc.",
        Regex("cisco", RegexOption.IGNORE_CASE) to "Cisco Systems",
        Regex("hp\\s|hewlett|laserjet|deskjet|officejet", RegexOption.IGNORE_CASE) to "HP Inc.",
        Regex("epson", RegexOption.IGNORE_CASE) to "Seiko Epson",
        Regex("canon", RegexOption.IGNORE_CASE) to "Canon Inc.",
        Regex("brother", RegexOption.IGNORE_CASE) to "Brother Industries",
        Regex("microsoft|windows|xbox", RegexOption.IGNORE_CASE) to "Microsoft Corporation",
        Regex("amazon|kindle|firetv|echo", RegexOption.IGNORE_CASE) to "Amazon Technologies"
    )

    fun inferVendor(
        existingVendor: String?,
        macAddress: String?,
        hostname: String?,
        mdnsServices: List<String>,
        ssdpInfo: SsdpDeviceInfo?,
        openPorts: List<OpenPort>
    ): String? {
        if (!existingVendor.isNullOrBlank()) return existingVendor

        // 1. Try OUI lookup if MAC is available
        OuiVendorLookup.lookupVendor(macAddress)?.let { return it }

        // 2. Direct UPnP XML manufacturer field
        ssdpInfo?.manufacturer?.takeIf { it.isNotBlank() }?.let { return it }

        // 3. Keyword match across collected metadata
        val corpus = buildString {
            hostname?.let { append(it).append(' ') }
            mdnsServices.forEach { append(it).append(' ') }
            ssdpInfo?.friendlyName?.let { append(it).append(' ') }
            ssdpInfo?.modelName?.let { append(it).append(' ') }
            ssdpInfo?.server?.let { append(it).append(' ') }
            openPorts.forEach { it.banner?.let { b -> append(b).append(' ') } }
        }

        if (corpus.isBlank()) return null

        for ((regex, vendor) in keywordRules) {
            if (regex.containsMatchIn(corpus)) {
                return "$vendor (Tahmin)"
            }
        }

        return null
    }
}
