package com.netdiscover.mobile.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ArpParserTest {

    @Test
    fun parsesProcNetArpAndFiltersZeroMac() {
        val sample = """
            IP address       HW type     Flags       HW address            Mask     Device
            192.168.1.1      0x1         0x2         50:c7:bf:12:34:56     *        wlan0
            192.168.1.2      0x1         0x0         00:00:00:00:00:00     *        wlan0
            192.168.1.42     0x1         0x2         dc:a6:32:aa:bb:cc     *        wlan0
        """.trimIndent()

        val result = ArpAndMacResolver.parseProcNetArp(sample)
        assertEquals(2, result.size)
        assertEquals("50:C7:BF:12:34:56", result["192.168.1.1"])
        assertEquals("DC:A6:32:AA:BB:CC", result["192.168.1.42"])
        assertFalse(result.containsKey("192.168.1.2"))
    }

    @Test
    fun parsesIpNeighOutput() {
        val sample = """
            192.168.1.1 dev wlan0 lladdr 14:cc:20:ab:cd:ef REACHABLE
            192.168.1.50 dev wlan0 FAILED
            192.168.1.88 dev wlan0 lladdr b8:27:eb:01:02:03 STALE
        """.trimIndent()

        val result = ArpAndMacResolver.parseIpNeigh(sample)
        assertEquals(2, result.size)
        assertEquals("14:CC:20:AB:CD:EF", result["192.168.1.1"])
        assertEquals("B8:27:EB:01:02:03", result["192.168.1.88"])
    }
}
