package com.netdiscover.mobile.network

import com.netdiscover.mobile.model.OpenPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

object PortScanner {

    val commonPorts: Map<Int, String> = linkedMapOf(
        21 to "FTP",
        22 to "SSH",
        23 to "Telnet",
        25 to "SMTP",
        53 to "DNS",
        80 to "HTTP",
        110 to "POP3",
        135 to "MSRPC",
        139 to "NetBIOS",
        143 to "IMAP",
        443 to "HTTPS",
        445 to "SMB",
        548 to "AFP",
        554 to "RTSP",
        631 to "IPP/CUPS",
        1883 to "MQTT",
        3306 to "MySQL",
        3389 to "RDP",
        5000 to "UPnP/Web",
        5353 to "mDNS",
        5432 to "PostgreSQL",
        5900 to "VNC",
        6379 to "Redis",
        8000 to "HTTP-Alt",
        8080 to "HTTP-Proxy",
        8443 to "HTTPS-Alt",
        9100 to "JetDirect/Printer"
    )

    // Lightweight probe ports used during host discovery when ICMP is blocked by firewalls
    val quickDiscoveryPorts = listOf(80, 443, 22, 445, 135, 8080, 62078)

    fun probePort(ip: String, port: Int, timeoutMs: Int = 300, grabBanner: Boolean = false): OpenPort? {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                val banner = if (grabBanner) readBanner(socket, port) else null
                OpenPort(
                    port = port,
                    serviceName = commonPorts[port] ?: "TCP/$port",
                    banner = banner
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun scanPorts(
        ip: String,
        ports: List<Int> = commonPorts.keys.toList(),
        timeoutMs: Int = 400,
        concurrency: Int = 16,
        onProgress: (Float) -> Unit = {}
    ): List<OpenPort> = withContext(Dispatchers.IO) {
        if (ports.isEmpty()) return@withContext emptyList()
        val semaphore = Semaphore(concurrency)
        val completed = AtomicInteger(0)
        val total = ports.size

        coroutineScope {
            ports.map { port ->
                async {
                    semaphore.withPermit {
                        val open = probePort(ip, port, timeoutMs = timeoutMs, grabBanner = true)
                        val done = completed.incrementAndGet()
                        onProgress(done.toFloat() / total.toFloat())
                        open
                    }
                }
            }.awaitAll()
                .filterNotNull()
                .sortedBy { it.port }
        }
    }

    private fun readBanner(socket: Socket, port: Int): String? {
        return try {
            socket.soTimeout = 350
            if (port == 80 || port == 8000 || port == 8080 || port == 5000) {
                val request = "HEAD / HTTP/1.0\r\nHost: local\r\n\r\n"
                socket.getOutputStream().write(request.toByteArray())
                socket.getOutputStream().flush()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                var serverHeader: String? = null
                var statusLine: String? = null
                for (i in 0 until 8) {
                    val line = reader.readLine() ?: break
                    if (i == 0) statusLine = line.trim()
                    if (line.startsWith("Server:", ignoreCase = true)) {
                        serverHeader = line.substringAfter(":").trim()
                        break
                    }
                }
                serverHeader ?: statusLine
            } else if (port == 21 || port == 22 || port == 25 || port == 110 || port == 143) {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                reader.readLine()?.trim()?.take(80)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
