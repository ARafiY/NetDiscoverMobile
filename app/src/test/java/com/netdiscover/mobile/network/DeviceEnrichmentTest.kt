package com.netdiscover.mobile.network

import com.netdiscover.mobile.model.OpenPort
import com.netdiscover.mobile.model.SsdpDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DeviceEnrichmentTest {

    @Test
    fun parsesUpnpXmlFields() {
        val xml = """
            <?xml version="1.0"?>
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <friendlyName>Living Room TV</friendlyName>
                <manufacturer>Samsung Electronics</manufacturer>
                <modelName>UN65TU8000</modelName>
                <modelNumber>8 Series</modelNumber>
              </device>
            </root>
        """.trimIndent()

        val parsed = UpnpXmlFetcher.parseXml(xml)
        assertNotNull(parsed)
        assertEquals("Living Room TV", parsed!!.friendlyName)
        assertEquals("Samsung Electronics", parsed.manufacturer)
        assertEquals("UN65TU8000", parsed.modelName)
        assertEquals("8 Series", parsed.modelNumber)
    }

    @Test
    fun infersVendorFromSsdpAndMdnsWithoutMac() {
        val vendor = VendorInference.inferVendor(
            existingVendor = null,
            macAddress = null,
            hostname = "Samsung 8 Series (65)",
            mdnsServices = listOf("Samsung 8 Series (65) (_airplay._tcp:54108)"),
            ssdpInfo = SsdpDeviceInfo(server = "Samsung-Linux/4.1, UPnP/1.0"),
            openPorts = listOf(OpenPort(8080, "HTTP-Proxy", "WebServer"))
        )
        assertEquals("Samsung Electronics (Tahmin)", vendor)
    }

    @Test
    fun prefersUpnpXmlManufacturerOverHeuristic() {
        val vendor = VendorInference.inferVendor(
            existingVendor = null,
            macAddress = null,
            hostname = "TV",
            mdnsServices = emptyList(),
            ssdpInfo = SsdpDeviceInfo(manufacturer = "Samsung Electronics"),
            openPorts = emptyList()
        )
        assertEquals("Samsung Electronics", vendor)
    }

    @Test
    fun parsesNetBiosNodeStatusResponse() {
        // 57-byte header + 1 name entry (18 bytes) + 6-byte MAC = 81 bytes
        val data = ByteArray(81)
        data[56] = 1 // 1 name
        val nameBytes = "DESKTOP-TEST   ".toByteArray(Charsets.US_ASCII)
        System.arraycopy(nameBytes, 0, data, 57, 15)
        data[72] = 0x00 // Workstation suffix
        data[73] = 0x04 // Unique (non-group) flag
        data[74] = 0x00
        // MAC at offset 75..80: DC:A6:32:11:22:33
        data[75] = 0xDC.toByte()
        data[76] = 0xA6.toByte()
        data[77] = 0x32
        data[78] = 0x11
        data[79] = 0x22
        data[80] = 0x33

        val info = NetBiosResolver.parseResponse(data, data.size)
        assertNotNull(info)
        assertEquals("DESKTOP-TEST", info!!.deviceName)
        assertEquals("DC:A6:32:11:22:33", info.macAddress)
    }
}
