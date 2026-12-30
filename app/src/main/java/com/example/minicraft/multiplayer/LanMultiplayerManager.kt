package com.example.minicraft.multiplayer

import com.example.minicraft.core.BlockType
import com.example.minicraft.core.DiscoveredHostUi
import com.example.minicraft.core.MultiplayerUiState
import com.example.minicraft.core.RemotePlayerInfo
import com.example.minicraft.world.Chunk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Real offline LAN / Wi-Fi Hotspot Multiplayer Engine.
 * Uses direct local TCP sockets + UDP LAN discovery beacons (zero internet server required).
 * All packets are newline-delimited JSON with protocol version, session token check, and bounds validation.
 */
class LanMultiplayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var beaconJob: Job? = null
    private var discoveryJob: Job? = null
    private var acceptJob: Job? = null

    private val clientSessions = ConcurrentHashMap<String, ClientConnection>()
    val remotePlayers = ConcurrentHashMap<String, RemotePlayerInfo>()
    private val discoveredMap = ConcurrentHashMap<String, DiscoveredHostUi>()

    private val bytesSent = AtomicLong(0L)
    private val bytesReceived = AtomicLong(0L)

    @Volatile var localPlayerId: String = UUID.randomUUID().toString().take(8)
    @Volatile var localPlayerName: String = "Player"
    @Volatile var isHosting: Boolean = false
        private set
    @Volatile var isConnected: Boolean = false
        private set
    @Volatile var isConnecting: Boolean = false
        private set
    @Volatile var activeSessionToken: String = ""
        private set
    @Volatile var activeHostAddress: String = ""
        private set
    @Volatile var statusMessage: String = ""
        private set
    @Volatile var lastError: String? = null
        private set
    @Volatile var worldSeed: Long = 0L
    @Volatile var worldName: String = "ROYO CRAFT ™"
    @Volatile private var cachedLocalIp: String = "127.0.0.1"

    // Callbacks wired into GameEngine
    var onRemoteBlockEdit: ((x: Int, y: Int, z: Int, block: BlockType) -> Unit)? = null
    var onWorldSyncReceived: ((seed: Long, timeOfDay: Float, deltas: List<BlockDeltaPacket>) -> Unit)? = null
    var onRequestInitialSync: (() -> Pair<Float, List<BlockDeltaPacket>>)? = null
    var onStateChanged: ((MultiplayerUiState) -> Unit)? = null

    private var lastMoveSendMs = 0L
    private var lastBlockRateWindowMs = 0L
    private var blockEditsInWindow = 0

    data class BlockDeltaPacket(val x: Int, val y: Int, val z: Int, val blockId: Byte)

    private class ClientConnection(
        val id: String,
        val socket: Socket,
        val writer: BufferedWriter,
        var name: String = "Guest",
    )

    fun getLocalIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (ip.isNotBlank()) {
                            cachedLocalIp = ip
                            return@runCatching ip
                        }
                    }
                }
            }
            cachedLocalIp
        }.getOrDefault(cachedLocalIp)
    }

    fun startHosting(
        hostName: String,
        worldName: String,
        seed: Long,
        port: Int = DEFAULT_PORT,
    ): Int {
        disconnect()
        this.localPlayerName = hostName.trim().ifBlank { "Host" }
        this.worldName = worldName
        this.worldSeed = seed
        this.activeSessionToken = UUID.randomUUID().toString().take(12)
        this.lastError = null

        return try {
            val server = ServerSocket()
            server.reuseAddress = true
            server.bind(InetSocketAddress(port))
            val boundPort = server.localPort
            serverSocket = server
            isHosting = true
            isConnected = true
            activeHostAddress = "${getLocalIpAddress()}:$boundPort"
            statusMessage = "Hosting on $activeHostAddress"
            notifyState()

            acceptJob = scope.launch {
                while (isActive && isHosting) {
                    try {
                        val sock = server.accept()
                        handleIncomingClient(sock)
                    } catch (_: Exception) {
                        if (!isHosting) break
                    }
                }
            }

            // Broadcast LAN beacon for automatic Wi-Fi/Hotspot discovery
            beaconJob = scope.launch {
                val ds = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return@launch
                try {
                    while (isActive && isHosting) {
                        val payload = JSONObject()
                            .put("proto", PROTOCOL_VERSION)
                            .put("kind", "BEACON")
                            .put("name", localPlayerName)
                            .put("world", worldName)
                            .put("port", boundPort)
                            .put("players", clientSessions.size + 1)
                            .toString()
                            .toByteArray(Charsets.UTF_8)
                        runCatching {
                            val packet = DatagramPacket(payload, payload.size, InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT)
                            ds.send(packet)
                        }
                        delay(2000L)
                    }
                } finally {
                    ds.close()
                }
            }
            boundPort
        } catch (e: Exception) {
            lastError = e.message ?: "Failed to start LAN server"
            statusMessage = "Host error"
            isHosting = false
            isConnected = false
            notifyState()
            -1
        }
    }

    fun startDiscovery() {
        discoveryJob?.cancel()
        discoveredMap.clear()
        discoveryJob = scope.launch {
            val ds = runCatching {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(DISCOVERY_PORT))
                    soTimeout = 1500
                }
            }.getOrNull() ?: return@launch
            try {
                val buf = ByteArray(1024)
                while (isActive) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        ds.receive(pkt)
                        val text = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val json = JSONObject(text)
                        if (json.optInt("proto") == PROTOCOL_VERSION && json.optString("kind") == "BEACON") {
                            val ip = pkt.address.hostAddress ?: continue
                            if (isHosting && ip == cachedLocalIp) continue
                            val port = json.optInt("port", DEFAULT_PORT)
                            val entry = DiscoveredHostUi(
                                name = json.optString("name", "Host"),
                                hostIp = ip,
                                port = port,
                                worldName = json.optString("world", "World"),
                                playerCount = json.optInt("players", 1),
                            )
                            discoveredMap["$ip:$port"] = entry
                            notifyState()
                        }
                    } catch (_: Exception) {
                        // Timeout expected during poll loop
                    }
                }
            } finally {
                ds.close()
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
    }

    fun joinHost(hostIp: String, playerName: String, port: Int = DEFAULT_PORT) {
        disconnect()
        val cleanIp = hostIp.trim().substringBefore(":")
        val parsedPort = hostIp.trim().substringAfter(":", port.toString()).toIntOrNull() ?: port
        if (cleanIp.isBlank()) {
            lastError = "Invalid host address"
            notifyState()
            return
        }
        this.localPlayerName = playerName.trim().ifBlank { "Guest" }
        this.isConnecting = true
        this.lastError = null
        this.activeHostAddress = "$cleanIp:$parsedPort"
        this.statusMessage = "Connecting..."
        notifyState()

        scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(cleanIp, parsedPort), 4000)
                sock.tcpNoDelay = true
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                clientSocket = sock
                clientWriter = writer
                isConnecting = false
                isConnected = true
                statusMessage = "Connected to $cleanIp:$parsedPort"
                notifyState()

                // Send JOIN handshake
                sendRaw(writer, JSONObject()
                    .put("proto", PROTOCOL_VERSION)
                    .put("type", "JOIN")
                    .put("id", localPlayerId)
                    .put("name", localPlayerName)
                    .toString())

                while (isActive && isConnected) {
                    val line = reader.readLine() ?: break
                    bytesReceived.addAndGet(line.length.toLong())
                    handleClientMessage(line)
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Connection lost"
            } finally {
                isConnecting = false
                isConnected = false
                remotePlayers.clear()
                statusMessage = "Disconnected"
                notifyState()
            }
        }
    }

    private fun handleIncomingClient(sock: Socket) {
        scope.launch {
            val connId = UUID.randomUUID().toString().take(8)
            var conn: ClientConnection? = null
            try {
                sock.tcpNoDelay = true
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                conn = ClientConnection(connId, sock, writer)
                clientSessions[connId] = conn

                while (isActive && isHosting) {
                    val line = reader.readLine() ?: break
                    if (line.length > 65536) continue // reject oversized malformed frames
                    bytesReceived.addAndGet(line.length.toLong())
                    handleHostMessage(conn, line)
                }
            } catch (_: Exception) {
                // Client disconnected cleanly or dropped
            } finally {
                clientSessions.remove(connId)
                remotePlayers.remove(connId)
                broadcastJson(JSONObject()
                    .put("proto", PROTOCOL_VERSION)
                    .put("type", "LEAVE")
                    .put("token", activeSessionToken)
                    .put("id", connId))
                runCatching { sock.close() }
                notifyState()
            }
        }
    }

    private fun handleHostMessage(conn: ClientConnection, raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (json.optInt("proto") != PROTOCOL_VERSION) return
        val type = json.optString("type")

        when (type) {
            "JOIN" -> {
                val safeName = json.optString("name", "Guest").take(20)
                conn.name = safeName
                val syncPair = onRequestInitialSync?.invoke() ?: Pair(0.4f, emptyList())
                val deltaArr = org.json.JSONArray()
                syncPair.second.take(2500).forEach { d ->
                    deltaArr.put(org.json.JSONArray().put(d.x).put(d.y).put(d.z).put(d.blockId.toInt()))
                }
                sendRaw(conn.writer, JSONObject()
                    .put("proto", PROTOCOL_VERSION)
                    .put("type", "WELCOME")
                    .put("token", activeSessionToken)
                    .put("hostId", localPlayerId)
                    .put("hostName", localPlayerName)
                    .put("worldName", worldName)
                    .put("seed", worldSeed)
                    .put("time", syncPair.first.toDouble())
                    .put("deltas", deltaArr)
                    .toString())
                remotePlayers[conn.id] = RemotePlayerInfo(conn.id, safeName, 0.5f, 30f, 0.5f, 0f, false)
                notifyState()
            }
            "MOVE" -> {
                if (json.optString("token") != activeSessionToken) return
                val x = json.optDouble("x", Double.NaN).toFloat()
                val y = json.optDouble("y", Double.NaN).toFloat()
                val z = json.optDouble("z", Double.NaN).toFloat()
                val yaw = json.optDouble("yaw", 0.0).toFloat()
                if (!x.isFinite() || !y.isFinite() || !z.isFinite() || y < -10f || y > Chunk.SIZE_Y + 40f) return
                remotePlayers[conn.id] = RemotePlayerInfo(conn.id, conn.name, x, y, z, yaw, false)
                broadcastJson(JSONObject()
                    .put("proto", PROTOCOL_VERSION)
                    .put("type", "MOVE")
                    .put("token", activeSessionToken)
                    .put("id", conn.id)
                    .put("name", conn.name)
                    .put("x", x.toDouble())
                    .put("y", y.toDouble())
                    .put("z", z.toDouble())
                    .put("yaw", yaw.toDouble()), excludeId = conn.id)
            }
            "BLOCK" -> {
                if (json.optString("token") != activeSessionToken) return
                if (!allowBlockEditRate()) return
                val x = json.optInt("x", Int.MIN_VALUE)
                val y = json.optInt("y", -1)
                val z = json.optInt("z", Int.MIN_VALUE)
                val blockId = json.optInt("b", 0).toByte()
                if (y !in 0 until Chunk.SIZE_Y || x == Int.MIN_VALUE || z == Int.MIN_VALUE) return
                val block = BlockType.fromId(blockId)
                onRemoteBlockEdit?.invoke(x, y, z, block)
                broadcastJson(JSONObject()
                    .put("proto", PROTOCOL_VERSION)
                    .put("type", "BLOCK")
                    .put("token", activeSessionToken)
                    .put("x", x).put("y", y).put("z", z).put("b", block.id.toInt()), excludeId = conn.id)
            }
        }
    }

    private fun handleClientMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (json.optInt("proto") != PROTOCOL_VERSION) return
        val type = json.optString("type")

        when (type) {
            "WELCOME" -> {
                activeSessionToken = json.optString("token")
                val seed = json.optLong("seed")
                val time = json.optDouble("time", 0.4).toFloat()
                val hostId = json.optString("hostId")
                val hostName = json.optString("hostName", "Host")
                val deltas = mutableListOf<BlockDeltaPacket>()
                val arr = json.optJSONArray("deltas")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val row = arr.optJSONArray(i) ?: continue
                        deltas.add(BlockDeltaPacket(row.optInt(0), row.optInt(1), row.optInt(2), row.optInt(3).toByte()))
                    }
                }
                remotePlayers[hostId] = RemotePlayerInfo(hostId, hostName, 0.5f, 30f, 0.5f, 0f, true)
                onWorldSyncReceived?.invoke(seed, time, deltas)
                notifyState()
            }
            "MOVE" -> {
                if (json.optString("token") != activeSessionToken) return
                val id = json.optString("id")
                val name = json.optString("name", "Player")
                val x = json.optDouble("x", 0.0).toFloat()
                val y = json.optDouble("y", 30.0).toFloat()
                val z = json.optDouble("z", 0.0).toFloat()
                val yaw = json.optDouble("yaw", 0.0).toFloat()
                if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return
                val isHostFlag = json.optBoolean("host", false)
                remotePlayers[id] = RemotePlayerInfo(id, name, x, y, z, yaw, isHostFlag)
                notifyState()
            }
            "BLOCK" -> {
                if (json.optString("token") != activeSessionToken) return
                val x = json.optInt("x", 0)
                val y = json.optInt("y", -1)
                val z = json.optInt("z", 0)
                if (y !in 0 until Chunk.SIZE_Y) return
                onRemoteBlockEdit?.invoke(x, y, z, BlockType.fromId(json.optInt("b", 0).toByte()))
            }
            "LEAVE" -> {
                remotePlayers.remove(json.optString("id"))
                notifyState()
            }
        }
    }

    fun sendPlayerMove(x: Float, y: Float, z: Float, yaw: Float) {
        if (!isConnected) return
        val now = System.currentTimeMillis()
        if (now - lastMoveSendMs < 75L) return // ~13Hz throttle minimizes hotspot bandwidth
        lastMoveSendMs = now

        val msg = JSONObject()
            .put("proto", PROTOCOL_VERSION)
            .put("type", "MOVE")
            .put("token", activeSessionToken)
            .put("id", localPlayerId)
            .put("name", localPlayerName)
            .put("host", isHosting)
            .put("x", x.toDouble())
            .put("y", y.toDouble())
            .put("z", z.toDouble())
            .put("yaw", yaw.toDouble())

        scope.launch {
            if (isHosting) broadcastJson(msg)
            else clientWriter?.let { sendRaw(it, msg.toString()) }
        }
    }

    fun sendBlockEdit(x: Int, y: Int, z: Int, block: BlockType) {
        if (!isConnected) return
        val msg = JSONObject()
            .put("proto", PROTOCOL_VERSION)
            .put("type", "BLOCK")
            .put("token", activeSessionToken)
            .put("x", x).put("y", y).put("z", z).put("b", block.id.toInt())

        scope.launch {
            if (isHosting) broadcastJson(msg)
            else clientWriter?.let { sendRaw(it, msg.toString()) }
        }
    }

    private fun allowBlockEditRate(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastBlockRateWindowMs > 1000L) {
            lastBlockRateWindowMs = now
            blockEditsInWindow = 0
        }
        blockEditsInWindow++
        return blockEditsInWindow <= 45
    }

    private fun broadcastJson(json: JSONObject, excludeId: String? = null) {
        val line = json.toString()
        clientSessions.forEach { (id, conn) ->
            if (id != excludeId) {
                sendRaw(conn.writer, line)
            }
        }
    }

    private fun sendRaw(writer: BufferedWriter, line: String) {
        runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.newLine()
                writer.flush()
                bytesSent.addAndGet(line.length.toLong() + 1L)
            }
        }
    }

    fun disconnect() {
        isHosting = false
        isConnected = false
        isConnecting = false
        beaconJob?.cancel(); beaconJob = null
        acceptJob?.cancel(); acceptJob = null
        runCatching { serverSocket?.close() }; serverSocket = null
        runCatching { clientSocket?.close() }; clientSocket = null
        clientWriter = null
        clientSessions.values.forEach { runCatching { it.socket.close() } }
        clientSessions.clear()
        remotePlayers.clear()
        statusMessage = ""
        notifyState()
    }

    fun currentUiState(): MultiplayerUiState = MultiplayerUiState(
        isHosting = isHosting,
        isConnected = isConnected,
        isConnecting = isConnecting,
        hostAddress = activeHostAddress,
        localIp = cachedLocalIp,
        port = serverSocket?.localPort ?: DEFAULT_PORT,
        sessionToken = if (isHosting) activeSessionToken else "",
        discoveredHosts = discoveredMap.values.toList(),
        connectedPlayers = remotePlayers.values.toList(),
        statusMessage = statusMessage,
        lastError = lastError,
        bytesSent = bytesSent.get(),
        bytesReceived = bytesReceived.get(),
    )

    private fun notifyState() {
        onStateChanged?.invoke(currentUiState())
    }

    fun release() {
        stopDiscovery()
        disconnect()
        scope.cancel()
    }

    companion object {
        const val PROTOCOL_VERSION = 1
        const val DEFAULT_PORT = 27845
        const val DISCOVERY_PORT = 27846
    }
}
