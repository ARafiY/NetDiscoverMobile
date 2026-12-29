package com.netdiscover.mobile.network

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

data class NetBiosInfo(
    val deviceName: String? = null,
    val macAddress: String? = null
)

object NetBiosResolver {

    // Standard RFC 1002 NetBIOS Node Status Request (NBSTAT) for wildcard name "*"
    private val NBSTAT_QUERY = byteArrayOf(
        0xA2.toByte(), 0x48, // Transaction ID
        0x00, 0x00,          // Flags: Query
        0x00, 0x01,          // Questions: 1
        0x00, 0x00,          // Answer RRs: 0
        0x00, 0x00,          // Authority RRs: 0
        0x00, 0x00,          // Additional RRs: 0
        0x20,                // Name length (32)
        // Encoded "*" padded with nulls (CKAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA)
        0x43, 0x4B, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
        0x00,                // Name terminator
        0x00, 0x21,          // Type: NBSTAT (0x0021)
        0x00, 0x01           // Class: IN (0x0001)
    )

    fun query(ip: String, timeoutMs: Int = 350): NetBiosInfo? {
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val address = InetAddress.getByName(ip)
                val sendPacket = DatagramPacket(NBSTAT_QUERY, NBSTAT_QUERY.size, address, 137)
                socket.send(sendPacket)

                val buffer = ByteArray(1024)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                socket.receive(receivePacket)
                parseResponse(receivePacket.data, receivePacket.length)
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseResponse(data: ByteArray, length: Int): NetBiosInfo? {
        // Header (12) + Name (34) + Type/Class/TTL/DataLen (10) + NumNames (1) = 57 bytes minimum
        if (length < 57) return null

        val numNames = data[56].toInt() and 0xFF
        var offset = 57
        var workstationName: String? = null
        var fallbackName: String? = null

        for (i in 0 until numNames) {
            if (offset + 18 > length) break
            val rawName = String(data, offset, 15, Charsets.US_ASCII).trim()
            val suffix = data[offset + 15].toInt() and 0xFF
            val flags = ((data[offset + 16].toInt() and 0xFF) shl 8) or (data[offset + 17].toInt() and 0xFF)
            val isGroup = (flags and 0x8000) != 0

            if (rawName.isNotBlank() && !isGroup) {
                if (suffix == 0x00 && workstationName == null) {
                    workstationName = rawName
                } else if (fallbackName == null) {
                    fallbackName = rawName
                }
            }
            offset += 18
        }

        val macAddress = if (offset + 6 <= length) {
            val mac = (0 until 6).joinToString(":") { idx ->
                "%02X".format(data[offset + idx].toInt() and 0xFF)
            }
            if (ArpAndMacResolver.isValidMac(mac)) mac else null
        } else {
            null
        }

        val finalName = workstationName ?: fallbackName
        return if (finalName != null || macAddress != null) {
            NetBiosInfo(deviceName = finalName, macAddress = macAddress)
        } else {
            null
        }
    }
}
