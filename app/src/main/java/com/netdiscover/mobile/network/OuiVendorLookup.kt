package com.netdiscover.mobile.network

object OuiVendorLookup {

    private val ouiMap: Map<String, String> = mapOf(
        // Apple
        "00:03:93" to "Apple, Inc.",
        "00:1B:63" to "Apple, Inc.",
        "00:25:00" to "Apple, Inc.",
        "04:0C:CE" to "Apple, Inc.",
        "14:10:9F" to "Apple, Inc.",
        "28:CF:E9" to "Apple, Inc.",
        "3C:07:54" to "Apple, Inc.",
        "40:B3:95" to "Apple, Inc.",
        "60:F8:1D" to "Apple, Inc.",
        "78:31:C1" to "Apple, Inc.",
        "8C:85:90" to "Apple, Inc.",
        "A4:5E:60" to "Apple, Inc.",
        "AC:BC:32" to "Apple, Inc.",
        "BC:52:B7" to "Apple, Inc.",
        "D0:25:98" to "Apple, Inc.",
        "F0:18:98" to "Apple, Inc.",
        // Samsung
        "00:16:32" to "Samsung Electronics",
        "00:24:54" to "Samsung Electronics",
        "18:3A:2D" to "Samsung Electronics",
        "34:23:BA" to "Samsung Electronics",
        "50:01:BB" to "Samsung Electronics",
        "64:B3:10" to "Samsung Electronics",
        "78:47:1D" to "Samsung Electronics",
        "8C:77:12" to "Samsung Electronics",
        "A0:CC:2B" to "Samsung Electronics",
        "BC:72:B1" to "Samsung Electronics",
        "CC:07:AB" to "Samsung Electronics",
        "E4:92:FB" to "Samsung Electronics",
        // Xiaomi
        "0C:1D:AF" to "Xiaomi Communications",
        "14:F6:5A" to "Xiaomi Communications",
        "28:6C:07" to "Xiaomi Communications",
        "34:CE:00" to "Xiaomi Communications",
        "50:64:2B" to "Xiaomi Communications",
        "64:09:80" to "Xiaomi Communications",
        "7C:1D:D9" to "Xiaomi Communications",
        "98:FA:E3" to "Xiaomi Communications",
        "F8:A4:5F" to "Xiaomi Communications",
        // Huawei & ZTE (Popular ISP modems in Turkey)
        "00:1E:10" to "Huawei Technologies",
        "04:F9:38" to "Huawei Technologies",
        "14:B9:68" to "Huawei Technologies",
        "24:69:A5" to "Huawei Technologies",
        "48:46:FB" to "Huawei Technologies",
        "70:72:3C" to "Huawei Technologies",
        "88:53:D4" to "Huawei Technologies",
        "AC:E2:15" to "Huawei Technologies",
        "E0:24:7F" to "Huawei Technologies",
        "00:19:C6" to "ZTE Corporation",
        "2C:95:7F" to "ZTE Corporation",
        "34:4B:50" to "ZTE Corporation",
        "54:22:F8" to "ZTE Corporation",
        "78:31:2B" to "ZTE Corporation",
        "B4:98:42" to "ZTE Corporation",
        // TP-Link
        "00:27:19" to "TP-Link Technologies",
        "14:CC:20" to "TP-Link Technologies",
        "30:B5:C2" to "TP-Link Technologies",
        "50:C7:BF" to "TP-Link Technologies",
        "60:E3:27" to "TP-Link Technologies",
        "74:DA:88" to "TP-Link Technologies",
        "98:DA:C4" to "TP-Link Technologies",
        "B0:BE:76" to "TP-Link Technologies",
        "C0:25:E9" to "TP-Link Technologies",
        "E8:DE:27" to "TP-Link Technologies",
        "F4:F2:6D" to "TP-Link Technologies",
        // Asus & Zyxel & Keenetic & Netgear & D-Link
        "04:92:26" to "ASUSTek Computer",
        "10:C3:7B" to "ASUSTek Computer",
        "2C:56:DC" to "ASUSTek Computer",
        "50:46:5D" to "ASUSTek Computer",
        "74:D0:2B" to "ASUSTek Computer",
        "AC:9E:17" to "ASUSTek Computer",
        "00:13:49" to "Zyxel Communications",
        "10:7B:EF" to "Zyxel Communications",
        "40:4A:03" to "Zyxel Communications",
        "98:0D:67" to "Zyxel Communications",
        "50:FF:20" to "Keenetic Limited",
        "00:1B:2F" to "NETGEAR",
        "28:C6:8E" to "NETGEAR",
        "A0:40:A0" to "NETGEAR",
        "00:1B:11" to "D-Link Corporation",
        "1C:7E:E5" to "D-Link Corporation",
        // Cisco, Ubiquiti, MikroTik
        "00:0C:29" to "VMware, Inc.",
        "00:50:56" to "VMware, Inc.",
        "08:00:27" to "Oracle VirtualBox",
        "52:54:00" to "QEMU / KVM",
        "00:1A:A1" to "Cisco Systems",
        "00:24:14" to "Cisco Systems",
        "F4:CF:E2" to "Cisco Systems",
        "04:18:D6" to "Ubiquiti Inc.",
        "18:E8:29" to "Ubiquiti Inc.",
        "24:A4:3C" to "Ubiquiti Inc.",
        "74:83:C2" to "Ubiquiti Inc.",
        "80:2A:A8" to "Ubiquiti Inc.",
        "F0:9F:C2" to "Ubiquiti Inc.",
        "00:0C:42" to "MikroTik",
        "4C:5E:0C" to "MikroTik",
        "64:D1:54" to "MikroTik",
        "B8:69:F4" to "MikroTik",
        "D4:CA:6D" to "MikroTik",
        // Raspberry Pi & Espressif (IoT)
        "B8:27:EB" to "Raspberry Pi Foundation",
        "DC:A6:32" to "Raspberry Pi Trading",
        "E4:5F:01" to "Raspberry Pi Trading",
        "28:CD:C1" to "Raspberry Pi Trading",
        "D8:3A:DD" to "Raspberry Pi Trading",
        "24:0A:C4" to "Espressif (ESP32/ESP8266)",
        "30:AE:A4" to "Espressif (ESP32/ESP8266)",
        "84:CC:A8" to "Espressif (ESP32/ESP8266)",
        "A4:CF:12" to "Espressif (ESP32/ESP8266)",
        "EC:FA:BC" to "Espressif (ESP32/ESP8266)",
        // Intel, Realtek, Dell, HP, Lenovo, Google, Sony, Amazon, Microsoft
        "00:1B:21" to "Intel Corporate",
        "3C:A9:F4" to "Intel Corporate",
        "5C:51:4F" to "Intel Corporate",
        "7C:7A:91" to "Intel Corporate",
        "A4:34:D9" to "Intel Corporate",
        "F8:16:54" to "Intel Corporate",
        "00:E0:4C" to "Realtek Semiconductor",
        "52:54:AB" to "Realtek Semiconductor",
        "00:14:22" to "Dell Inc.",
        "18:03:73" to "Dell Inc.",
        "F8:BC:12" to "Dell Inc.",
        "00:1A:4B" to "Hewlett Packard",
        "3C:D9:2B" to "Hewlett Packard",
        "9C:8E:99" to "Hewlett Packard",
        "00:21:CC" to "Lenovo",
        "54:EE:75" to "Lenovo",
        "F0:76:1C" to "Lenovo",
        "3C:5A:B4" to "Google, Inc.",
        "54:60:09" to "Google, Inc.",
        "F4:F5:D8" to "Google, Inc.",
        "00:1D:BA" to "Sony Corporation",
        "FC:0F:E6" to "Sony Interactive (PlayStation)",
        "40:B4:CD" to "Amazon Technologies",
        "74:C2:46" to "Amazon Technologies",
        "00:50:F2" to "Microsoft Corporation",
        "28:18:78" to "Microsoft Corporation",
        "00:17:88" to "Philips Lighting (Hue)",
        "00:0E:58" to "Sonos, Inc.",
        "00:1F:32" to "Nintendo Co., Ltd."
    )

    fun normalizeMac(mac: String): String? {
        val hexOnly = mac.trim().replace(Regex("[^0-9A-Fa-f]"), "").uppercase()
        if (hexOnly.length < 6) return null
        val pairs = hexOnly.chunked(2)
        return pairs.joinToString(":")
    }

    fun lookupVendor(mac: String?): String? {
        if (mac.isNullOrBlank()) return null
        val normalized = normalizeMac(mac) ?: return null
        val prefix = normalized.take(8) // XX:XX:XX
        if (prefix.length < 8) return null

        ouiMap[prefix]?.let { return it }

        // Check locally administered bit (second least-significant bit of first octet)
        // Modern iOS/Android devices use randomized private MAC addresses on Wi-Fi.
        val firstOctet = prefix.substring(0, 2).toIntOrNull(16)
        if (firstOctet != null && (firstOctet and 0x02) != 0) {
            return "Rastgele / Özel MAC (Randomized)"
        }

        return null
    }
}
