package com.netdiscover.mobile.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OuiVendorLookupTest {

    @Test
    fun resolvesKnownVendorsWithDifferentFormats() {
        assertEquals("Raspberry Pi Trading", OuiVendorLookup.lookupVendor("dc:a6:32:11:22:33"))
        assertEquals("Apple, Inc.", OuiVendorLookup.lookupVendor("28-CF-E9-AA-BB-CC"))
        assertEquals("TP-Link Technologies", OuiVendorLookup.lookupVendor("50C7BF"))
    }

    @Test
    fun detectsLocallyAdministeredRandomizedMac() {
        // 0x02 bit set in first octet => locally administered / randomized MAC
        assertEquals(
            "Rastgele / Özel MAC (Randomized)",
            OuiVendorLookup.lookupVendor("02:11:22:33:44:55")
        )
    }

    @Test
    fun returnsNullForInvalidOrTooShortInput() {
        assertNull(OuiVendorLookup.lookupVendor(""))
        assertNull(OuiVendorLookup.lookupVendor("AB:CD"))
        assertNull(OuiVendorLookup.lookupVendor(null))
    }
}
