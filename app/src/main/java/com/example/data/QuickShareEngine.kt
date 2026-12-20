package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest

class QuickShareEngine(
    private val context: Context,
    private val receivedDir: File
) {
    companion object {
        const val DISCOVERY_PORT = 45888
        const val TRANSFER_PORT = 45889
        private const val BEACON_PREFIX = "NEXFILEO_PEER:"
    }

    private val _peers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val peers: StateFlow<List<DiscoveredPeer>> = _peers.asStateFlow()

    private val _transfers = MutableStateFlow<List<ShareTransferItem>>(emptyList())
    val transfers: StateFlow<List<ShareTransferItem>> = _transfers.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready on local network")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var discoverySocket: DatagramSocket? = null

    @Volatile
    private var running = false

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "0.0.0.0"
                    }
                }
            }
            "Not connected"
        } catch (_: Exception) {
            "Not connected"
        }
    }

    fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun isMobileDataConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    suspend fun startReceiver() = withContext(Dispatchers.IO) {
        if (running) return@withContext
        running = true
        _isListening.value = true
        _statusMessage.value = "Listening at ${getLocalIpAddress()}:$TRANSFER_PORT"

        // Broadcast beacon + receive TCP files
        Thread { broadcastLoop() }.start()
        Thread { serverAcceptLoop() }.start()
    }

    suspend fun startSenderDiscovery() = withContext(Dispatchers.IO) {
        if (running) return@withContext
        running = true
        _isListening.value = true
        _peers.value = emptyList()
        _statusMessage.value = "Scanning local Wi-Fi & hotspot…"

        Thread { listenBeaconLoop() }.start()
    }

    fun stopAll() {
        running = false
        _isListening.value = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        try {
            discoverySocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        discoverySocket = null
        _statusMessage.value = "Stopped"
    }

    private fun broadcastLoop() {
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".replace(":", " ")
        val message = "$BEACON_PREFIX$deviceName:$TRANSFER_PORT".toByteArray(Charsets.UTF_8)
        try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val targets = listOf("255.255.255.255", "192.168.43.255")
                while (running) {
                    for (host in targets) {
                        try {
                            val packet = DatagramPacket(message, message.size, InetAddress.getByName(host), DISCOVERY_PORT)
                            socket.send(packet)
                        } catch (_: Exception) {
                        }
                    }
                    Thread.sleep(1500L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun listenBeaconLoop() {
        try {
            val ds = DatagramSocket(null).apply {
                reuseAddress = true
                bind(InetSocketAddress(DISCOVERY_PORT))
                soTimeout = 2000
            }
            discoverySocket = ds
            val buf = ByteArray(512)
            while (running) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    ds.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (text.startsWith(BEACON_PREFIX)) {
                        val parts = text.removePrefix(BEACON_PREFIX).split(":")
                        val name = parts.getOrNull(0) ?: "NexFileO Device"
                        val port = parts.getOrNull(1)?.toIntOrNull() ?: TRANSFER_PORT
                        val host = packet.address.hostAddress ?: continue
                        val current = _peers.value.filterNot { it.host == host }.toMutableList()
                        current.add(DiscoveredPeer(name, host, port, System.currentTimeMillis()))
                        _peers.value = current
                    }
                } catch (_: Exception) {
                    // timeout tick
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun serverAcceptLoop() {
        try {
            val ss = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(TRANSFER_PORT))
            }
            serverSocket = ss
            receivedDir.mkdirs()
            while (running) {
                val client = ss.accept()
                Thread { handleIncomingClient(client) }.start()
            }
        } catch (_: Exception) {
            if (running) _statusMessage.value = "Receiver port busy"
        }
    }

    private fun handleIncomingClient(socket: Socket) {
        try {
            socket.use { s ->
                val dis = DataInputStream(s.getInputStream())
                val fileCount = dis.readInt()
                for (i in 0 until fileCount) {
                    val rawName = dis.readUTF()
                    val safeName = File(rawName).name.ifBlank { "received_${System.currentTimeMillis()}" }
                    val fileSize = dis.readLong()
                    val expectedHash = dis.readUTF()

                    val id = "rx_${System.currentTimeMillis()}_$i"
                    updateTransfer(
                        ShareTransferItem(
                            id = id,
                            fileName = safeName,
                            totalBytes = fileSize,
                            statusText = "Receiving…"
                        )
                    )

                    val outFile = uniqueTarget(receivedDir, safeName)
                    val digest = MessageDigest.getInstance("SHA-256")
                    var received = 0L
                    FileOutputStream(outFile).use { fos ->
                        val buffer = ByteArray(64 * 1024)
                        while (received < fileSize) {
                            val toRead = minOf(buffer.size.toLong(), fileSize - received).toInt()
                            val n = dis.read(buffer, 0, toRead)
                            if (n == -1) break
                            fos.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            received += n
                            updateTransfer(
                                ShareTransferItem(
                                    id = id,
                                    fileName = safeName,
                                    totalBytes = fileSize,
                                    transferredBytes = received,
                                    statusText = "${((received * 100L) / fileSize.coerceAtLeast(1L))}%"
                                )
                            )
                        }
                    }

                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    val verified = actualHash == expectedHash
                    updateTransfer(
                        ShareTransferItem(
                            id = id,
                            fileName = safeName,
                            totalBytes = fileSize,
                            transferredBytes = received,
                            sha256 = actualHash.take(12),
                            isComplete = verified,
                            isFailed = !verified,
                            statusText = if (verified) "Verified ✓" else "Hash mismatch"
                        )
                    )
                }
                _statusMessage.value = "Received $fileCount file(s)"
            }
        } catch (_: Exception) {
            _statusMessage.value = "Connection interrupted"
        }
    }

    suspend fun sendFiles(host: String, port: Int, files: List<NexFileItem>) = withContext(Dispatchers.IO) {
        if (files.isEmpty()) return@withContext
        _statusMessage.value = "Connecting to $host…"
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 5000)
                val dos = DataOutputStream(socket.getOutputStream())
                val sendable = files.filter { !it.isDirectory && !it.isSaf }
                dos.writeInt(sendable.size)

                for ((i, item) in sendable.withIndex()) {
                    val file = File(item.path)
                    if (!file.exists()) continue
                    val id = "tx_${System.currentTimeMillis()}_$i"
                    val hash = fileSha256(file)
                    dos.writeUTF(file.name)
                    dos.writeLong(file.length())
                    dos.writeUTF(hash)

                    var sent = 0L
                    updateTransfer(ShareTransferItem(id, file.name, file.length(), 0L, statusText = "Sending…"))
                    FileInputStream(file).use { fis ->
                        val buffer = ByteArray(64 * 1024)
                        var n = fis.read(buffer)
                        while (n != -1) {
                            dos.write(buffer, 0, n)
                            sent += n
                            updateTransfer(
                                ShareTransferItem(
                                    id = id,
                                    fileName = file.name,
                                    totalBytes = file.length(),
                                    transferredBytes = sent,
                                    statusText = "${((sent * 100L) / file.length().coerceAtLeast(1L))}%"
                                )
                            )
                            n = fis.read(buffer)
                        }
                    }
                    dos.flush()
                    updateTransfer(
                        ShareTransferItem(
                            id = id,
                            fileName = file.name,
                            totalBytes = file.length(),
                            transferredBytes = sent,
                            sha256 = hash.take(12),
                            isComplete = true,
                            statusText = "Sent ✓"
                        )
                    )
                }
                _statusMessage.value = "Transfer completed!"
            }
        } catch (e: Exception) {
            _statusMessage.value = "Send failed: ${e.message ?: "Host unreachable"}"
        }
    }

    private fun updateTransfer(item: ShareTransferItem) {
        val list = _transfers.value.toMutableList()
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) list[idx] = item else list.add(0, item)
        _transfers.value = list
    }

    private fun fileSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(64 * 1024)
            var n = fis.read(buf)
            while (n != -1) {
                md.update(buf, 0, n)
                n = fis.read(buf)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun uniqueTarget(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($i)$ext")
            i++
        }
        return candidate
    }
}
