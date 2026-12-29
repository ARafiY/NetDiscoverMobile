package com.netdiscover.mobile.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetCalculatorTest {

    @Test
    fun parseStandardSlash24Cidr() {
        val range = SubnetCalculator.parseCidr("192.168.1.45/24")
        assertNotNull(range)
        assertEquals("192.168.1.0/24", range!!.cidr)
        assertEquals("192.168.1.0", range.networkAddress)
        assertEquals("192.168.1.255", range.broadcastAddress)
        assertEquals(254, range.hostIps.size)
        assertEquals("192.168.1.1", range.hostIps.first())
        assertEquals("192.168.1.254", range.hostIps.last())
        assertFalse(range.wasTruncated)
    }

    @Test
    fun parseLargeCidrTruncatesSafely() {
        val range = SubnetCalculator.parseCidr("10.0.0.1/16", maxHosts = 512)
        assertNotNull(range)
        assertEquals(512, range!!.hostIps.size)
        assertTrue(range.wasTruncated)
    }

    @Test
    fun rejectsInvalidCidr() {
        assertNull(SubnetCalculator.parseCidr("999.168.1.1/24"))
        assertNull(SubnetCalculator.parseCidr("192.168.1.1"))
        assertNull(SubnetCalculator.parseCidr("192.168.1.1/33"))
    }

    @Test
    fun sortsIpv4Numerically() {
        val ips = listOf("192.168.1.100", "192.168.1.2", "192.168.1.10", "192.168.1.1")
        val sorted = ips.sortedBy { SubnetCalculator.ipToUnsignedLong(it) }
        assertEquals(
            listOf("192.168.1.1", "192.168.1.2", "192.168.1.10", "192.168.1.100"),
            sorted
        )
    }
}
