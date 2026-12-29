package com.example.minicraft.data

import android.content.Context
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.CameraMode
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.CustomGraphicsConfig
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.PlayerStatsUi
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldBackupInfo
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.game.WorldEntity as LiveEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class LoadedWorldData(
    val summary: WorldSummary,
    val slots: List<InventorySlot?>,
    val savedEntities: List<LiveEntity>,
    val chunkDeltas: Map<Long, Map<Int, Byte>>,
)

data class StoredProgressData(
    val stats: PlayerStatsUi = PlayerStatsUi(),
    val claimedQuests: Set<String> = emptySet(),
    val unlockedAchievements: Set<String> = emptySet(),
)

class WorldRepository(
    private val context: Context,
    private val dao: GameDao,
) {
    private val worldsDir: File
        get() = File(context.filesDir, "worlds").apply { if (!exists()) mkdirs() }

    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    val worldsFlow: Flow<List<WorldSummary>> = dao.observeWorlds().map { list ->
        list.map { it.toSummary() }
    }

    val backupsFlow: Flow<List<WorldBackupInfo>> = dao.observeBackups().map { list ->
        list.map {
            WorldBackupInfo(
                id = it.id,
                worldId = it.worldId,
                worldName = it.worldName,
                timestamp = it.timestamp,
                checksum = it.checksum,
                sizeBytes = it.sizeBytes,
                label = it.label,
            )
        }
    }

    suspend fun loadSettings(): GameSettings = withContext(Dispatchers.IO) {
        val e = dao.getSettings() ?: return@withContext GameSettings()
        GameSettings(
            language = runCatching { AppLanguage.valueOf(e.language) }.getOrDefault(AppLanguage.AR),
            graphicsQuality = runCatching { GraphicsQuality.valueOf(e.graphicsQuality) }.getOrDefault(GraphicsQuality.MEDIUM),
            autoGraphics = e.autoGraphics,
            renderDistance = e.renderDistance.coerceIn(2, 5),
            sensitivity = e.sensitivity.coerceIn(0.08f, 0.55f),
            soundEnabled = e.soundEnabled,
            musicEnabled = e.musicEnabled,
            soundVolume = e.soundVolume.coerceIn(0f, 1f),
            musicVolume = e.musicVolume.coerceIn(0f, 1f),
            vibrationEnabled = e.vibrationEnabled,
            showFps = e.showFps,
            showMinimap = e.showMinimap,
            invertY = e.invertY,
            hudScale = e.hudScale.coerceIn(0.8f, 1.3f),
            cameraMode = runCatching { CameraMode.valueOf(e.cameraMode) }.getOrDefault(CameraMode.FIRST_PERSON),
            buttonScale = e.buttonScale.coerceIn(0.75f, 1.35f),
            joystickOffsetX = e.joystickOffsetX.coerceIn(-120f, 120f),
            joystickOffsetY = e.joystickOffsetY.coerceIn(-120f, 120f),
            actionOffsetX = e.actionOffsetX.coerceIn(-120f, 120f),
            actionOffsetY = e.actionOffsetY.coerceIn(-120f, 120f),
            playerName = e.playerName.ifBlank { "Player" }.take(18),
            cinematicCamera = e.cinematicCamera,
            worldIntroCinematic = e.worldIntroCinematic,
            customGraphics = CustomGraphicsConfig.deserialize(e.customGraphicsSerialized),
        )
    }

    suspend fun saveSettings(s: GameSettings) = withContext(Dispatchers.IO) {
        dao.upsertSettings(
            SettingsEntity(
                id = 1,
                language = s.language.name,
                graphicsQuality = s.graphicsQuality.name,
                renderDistance = s.renderDistance,
                sensitivity = s.sensitivity,
                soundEnabled = s.soundEnabled,
                musicEnabled = s.musicEnabled,
                soundVolume = s.soundVolume,
                musicVolume = s.musicVolume,
                showFps = s.showFps,
                invertY = s.invertY,
                hudScale = s.hudScale,
                cameraMode = s.cameraMode.name,
                autoGraphics = s.autoGraphics,
                vibrationEnabled = s.vibrationEnabled,
                showMinimap = s.showMinimap,
                buttonScale = s.buttonScale,
                joystickOffsetX = s.joystickOffsetX,
                joystickOffsetY = s.joystickOffsetY,
                actionOffsetX = s.actionOffsetX,
                actionOffsetY = s.actionOffsetY,
                playerName = s.playerName.ifBlank { "Player" }.take(18),
                cinematicCamera = s.cinematicCamera,
                worldIntroCinematic = s.worldIntroCinematic,
                customGraphicsSerialized = s.customGraphics.serialize(),
            )
        )
    }

    suspend fun loadProgress(): StoredProgressData = withContext(Dispatchers.IO) {
        val e = dao.getProgress() ?: return@withContext StoredProgressData()
        StoredProgressData(
            stats = PlayerStatsUi(
                blocksMined = e.blocksMined,
                blocksPlaced = e.blocksPlaced,
                creaturesDefeated = e.creaturesDefeated,
                bossesDefeated = e.bossesDefeated,
                itemsCrafted = e.itemsCrafted,
                fishCaught = e.fishCaught,
                cropsHarvested = e.cropsHarvested,
                treasuresFound = e.treasuresFound,
                tradesCompleted = e.tradesCompleted,
                enchantmentsApplied = e.enchantmentsApplied,
                playTimeSeconds = e.playTimeSeconds,
            ),
            claimedQuests = e.claimedQuestsCsv.split(",").filter { it.isNotBlank() }.toSet(),
            unlockedAchievements = e.unlockedAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet(),
        )
    }

    suspend fun saveProgress(data: StoredProgressData) = withContext(Dispatchers.IO) {
        val s = data.stats
        dao.upsertProgress(
            ProgressEntity(
                id = 1,
                blocksMined = s.blocksMined,
                blocksPlaced = s.blocksPlaced,
                creaturesDefeated = s.creaturesDefeated,
                bossesDefeated = s.bossesDefeated,
                itemsCrafted = s.itemsCrafted,
                fishCaught = s.fishCaught,
                cropsHarvested = s.cropsHarvested,
                treasuresFound = s.treasuresFound,
                tradesCompleted = s.tradesCompleted,
                enchantmentsApplied = s.enchantmentsApplied,
                playTimeSeconds = s.playTimeSeconds,
                claimedQuestsCsv = data.claimedQuests.joinToString(","),
                unlockedAchievementsCsv = data.unlockedAchievements.joinToString(","),
            )
        )
    }

    suspend fun saveWorld(
        summary: WorldSummary,
        slots: List<InventorySlot?>,
        entities: List<LiveEntity>,
        chunkDeltas: Map<Long, Map<Int, Byte>>,
    ) = withContext(Dispatchers.IO) {
        val invStr = serializeSlots(slots)
        val entStr = serializeEntities(entities)
        dao.upsertWorld(
            WorldEntity(
                id = summary.id,
                name = summary.name,
                seed = summary.seed,
                mode = summary.mode.name,
                timeOfDay = summary.timeOfDay,
                weather = summary.weather.name,
                playerX = summary.playerX,
                playerY = summary.playerY,
                playerZ = summary.playerZ,
                yaw = summary.yaw,
                pitch = summary.pitch,
                health = summary.health,
                hunger = summary.hunger,
                armor = summary.armor,
                xp = summary.xp,
                level = summary.level,
                lastPlayed = System.currentTimeMillis(),
                selectedHotbar = summary.selectedHotbar,
                isFlying = summary.isFlying,
                armorItemName = summary.armorItemName,
                inventorySerialized = invStr,
                entitiesSerialized = entStr,
            )
        )
        writeDeltasFileAtomic(chunkFile(summary.id), chunkDeltas)
    }

    suspend fun loadWorld(worldId: String): LoadedWorldData? = withContext(Dispatchers.IO) {
        val entity = dao.getWorldById(worldId) ?: return@withContext null
        LoadedWorldData(
            summary = entity.toSummary(),
            slots = deserializeSlots(entity.inventorySerialized),
            savedEntities = deserializeEntities(entity.entitiesSerialized),
            chunkDeltas = readDeltasFileSafe(chunkFile(worldId)),
        )
    }

    suspend fun deleteWorld(worldId: String) = withContext(Dispatchers.IO) {
        dao.deleteWorld(worldId)
        chunkFile(worldId).delete()
        File(worldsDir, "${safeName(worldId)}.chunks.tmp").delete()
        val oldBackups = dao.getBackupsForWorld(worldId)
        for (b in oldBackups) {
            File(b.filePath).delete()
            dao.deleteBackup(b.id)
        }
    }

    suspend fun createBackup(worldId: String, label: String = "Manual"): Result<WorldBackupInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val world = dao.getWorldById(worldId)
                    ?: throw IllegalStateException("World not found")
                val deltas = readDeltasFileSafe(chunkFile(worldId))
                val backupId = "bk_${UUID.randomUUID().toString().take(8)}"
                val file = File(backupsDir, "$backupId.mcbk")
                val payload = encodeBackupBundle(world, deltas)
                val checksum = sha256Hex(payload)
                writeBytesAtomic(file, payload)

                val entity = WorldBackupEntity(
                    id = backupId,
                    worldId = world.id,
                    worldName = world.name,
                    timestamp = System.currentTimeMillis(),
                    checksum = checksum,
                    sizeBytes = file.length(),
                    label = label.take(24),
                    filePath = file.absolutePath,
                )
                dao.upsertBackup(entity)

                // Rotate: keep latest MAX_BACKUPS_PER_WORLD backups per world
                val allForWorld = dao.getBackupsForWorld(worldId)
                if (allForWorld.size > MAX_BACKUPS_PER_WORLD) {
                    for (expired in allForWorld.drop(MAX_BACKUPS_PER_WORLD)) {
                        File(expired.filePath).delete()
                        dao.deleteBackup(expired.id)
                    }
                }

                WorldBackupInfo(
                    id = entity.id,
                    worldId = entity.worldId,
                    worldName = entity.worldName,
                    timestamp = entity.timestamp,
                    checksum = entity.checksum,
                    sizeBytes = entity.sizeBytes,
                    label = entity.label,
                )
            }
        }

    suspend fun restoreBackup(backupId: String): Result<WorldSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val meta = dao.getBackupById(backupId)
                    ?: throw IllegalStateException("Backup metadata not found")
                val file = File(meta.filePath)
                if (!file.exists()) throw IllegalStateException("Backup file missing")
                val bytes = file.readBytes()
                val actualHash = sha256Hex(bytes)
                if (!actualHash.equals(meta.checksum, ignoreCase = true)) {
                    throw SecurityException("Checksum mismatch — backup corrupted")
                }
                val (world, deltas) = decodeBackupBundle(bytes)
                dao.upsertWorld(world.copy(lastPlayed = System.currentTimeMillis()))
                writeDeltasFileAtomic(chunkFile(world.id), deltas)
                world.toSummary()
            }
        }

    suspend fun deleteBackup(backupId: String) = withContext(Dispatchers.IO) {
        val meta = dao.getBackupById(backupId) ?: return@withContext
        File(meta.filePath).delete()
        dao.deleteBackup(backupId)
    }

    private fun safeName(id: String): String = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun chunkFile(worldId: String): File = File(worldsDir, "${safeName(worldId)}.chunks")

    private fun encodeBackupBundle(world: WorldEntity, deltas: Map<Long, Map<Int, Byte>>): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(BufferedOutputStream(baos)).use { out ->
            out.writeInt(BACKUP_MAGIC)
            out.writeInt(FORMAT_VERSION)
            out.writeUTF(world.id)
            out.writeUTF(world.name)
            out.writeLong(world.seed)
            out.writeUTF(world.mode)
            out.writeFloat(world.timeOfDay)
            out.writeUTF(world.weather)
            out.writeFloat(world.playerX)
            out.writeFloat(world.playerY)
            out.writeFloat(world.playerZ)
            out.writeFloat(world.yaw)
            out.writeFloat(world.pitch)
            out.writeFloat(world.health)
            out.writeFloat(world.hunger)
            out.writeFloat(world.armor)
            out.writeInt(world.xp)
            out.writeInt(world.level)
            out.writeInt(world.selectedHotbar)
            out.writeBoolean(world.isFlying)
            out.writeUTF(world.armorItemName)
            out.writeUTF(world.inventorySerialized)
            out.writeUTF(world.entitiesSerialized)
            val chunkBytes = encodeDeltasPayload(deltas)
            out.writeInt(chunkBytes.size)
            out.write(chunkBytes)
            out.flush()
        }
        return baos.toByteArray()
    }

    private fun decodeBackupBundle(bytes: ByteArray): Pair<WorldEntity, Map<Long, Map<Int, Byte>>> {
        DataInputStream(BufferedInputStream(bytes.inputStream())).use { input ->
            val magic = input.readInt()
            if (magic != BACKUP_MAGIC) throw IllegalArgumentException("Invalid backup header")
            val version = input.readInt()
            if (version != FORMAT_VERSION) throw IllegalArgumentException("Unsupported backup version $version")
            val world = WorldEntity(
                id = input.readUTF(),
                name = input.readUTF(),
                seed = input.readLong(),
                mode = input.readUTF(),
                timeOfDay = input.readFloat(),
                weather = input.readUTF(),
                playerX = input.readFloat(),
                playerY = input.readFloat(),
                playerZ = input.readFloat(),
                yaw = input.readFloat(),
                pitch = input.readFloat(),
                health = input.readFloat(),
                hunger = input.readFloat(),
                armor = input.readFloat(),
                xp = input.readInt(),
                level = input.readInt(),
                lastPlayed = System.currentTimeMillis(),
                selectedHotbar = input.readInt(),
                isFlying = input.readBoolean(),
                armorItemName = input.readUTF(),
                inventorySerialized = input.readUTF(),
                entitiesSerialized = input.readUTF(),
            )
            val len = input.readInt()
            if (len < 0 || len > bytes.size) throw IllegalArgumentException("Corrupted chunk bundle length")
            val chunkBytes = ByteArray(len)
            input.readFully(chunkBytes)
            val deltas = decodeDeltasPayload(chunkBytes)
            return world to deltas
        }
    }

    private fun writeDeltasFileAtomic(target: File, deltas: Map<Long, Map<Int, Byte>>) {
        val payload = encodeDeltasPayload(deltas)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload)
        val full = ByteArrayOutputStream()
        DataOutputStream(full).use { out ->
            out.writeInt(CHUNK_MAGIC)
            out.writeInt(FORMAT_VERSION)
            out.writeInt(digest.size)
            out.write(digest)
            out.writeInt(payload.size)
            out.write(payload)
        }
        writeBytesAtomic(target, full.toByteArray())
    }

    private fun readDeltasFileSafe(target: File): Map<Long, Map<Int, Byte>> {
        if (!target.exists()) return emptyMap()
        return runCatching {
            val all = target.readBytes()
            if (all.size < 16) return@runCatching emptyMap()
            val dis = DataInputStream(BufferedInputStream(all.inputStream()))
            val firstInt = dis.readInt()
            if (firstInt == CHUNK_MAGIC) {
                val version = dis.readInt()
                if (version != FORMAT_VERSION) return@runCatching emptyMap()
                val hashLen = dis.readInt()
                if (hashLen != 32) return@runCatching emptyMap()
                val storedHash = ByteArray(hashLen)
                dis.readFully(storedHash)
                val payloadLen = dis.readInt()
                if (payloadLen < 0 || payloadLen > all.size) return@runCatching emptyMap()
                val payload = ByteArray(payloadLen)
                dis.readFully(payload)
                val actualHash = MessageDigest.getInstance("SHA-256").digest(payload)
                if (!storedHash.contentEquals(actualHash)) return@runCatching emptyMap()
                decodeDeltasPayload(payload)
            } else {
                // Legacy Phase 1 format fallback (read-only backwards compatibility)
                decodeLegacyDeltas(firstInt, dis)
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeDeltasPayload(deltas: Map<Long, Map<Int, Byte>>): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(deltas.size)
            for ((chunkKey, edits) in deltas) {
                out.writeLong(chunkKey)
                out.writeInt(edits.size)
                for ((idx, blockId) in edits) {
                    out.writeInt(idx)
                    out.writeByte(blockId.toInt())
                }
            }
        }
        return baos.toByteArray()
    }

    private fun decodeDeltasPayload(bytes: ByteArray): Map<Long, Map<Int, Byte>> {
        val dis = DataInputStream(bytes.inputStream())
        val count = dis.readInt()
        return decodeLegacyDeltas(count, dis)
    }

    private fun decodeLegacyDeltas(chunkCount: Int, input: DataInputStream): Map<Long, Map<Int, Byte>> {
        if (chunkCount < 0 || chunkCount > 50_000) return emptyMap()
        val result = HashMap<Long, Map<Int, Byte>>()
        repeat(chunkCount) {
            val chunkKey = input.readLong()
            val editCount = input.readInt()
            if (editCount < 0 || editCount > 65_536) return result
            val edits = HashMap<Int, Byte>(editCount)
            repeat(editCount) {
                val idx = input.readInt()
                val blockId = input.readByte()
                edits[idx] = blockId
            }
            result[chunkKey] = edits
        }
        return result
    }

    private fun writeBytesAtomic(target: File, data: ByteArray) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            fos.write(data)
            fos.flush()
            runCatching { fos.fd.sync() }
        }
        if (target.exists() && !tmp.renameTo(target)) {
            target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } else if (!target.exists()) {
            tmp.renameTo(target)
        }
    }

    private fun WorldEntity.toSummary(): WorldSummary = WorldSummary(
        id = id,
        name = name,
        seed = seed,
        mode = runCatching { GameMode.valueOf(mode) }.getOrDefault(GameMode.SURVIVAL),
        timeOfDay = timeOfDay,
        weather = runCatching { WeatherType.valueOf(weather) }.getOrDefault(WeatherType.CLEAR),
        playerX = playerX,
        playerY = playerY,
        playerZ = playerZ,
        yaw = yaw,
        pitch = pitch,
        health = health,
        hunger = hunger,
        armor = armor,
        xp = xp,
        level = level,
        lastPlayed = lastPlayed,
        selectedHotbar = selectedHotbar,
        isFlying = isFlying,
        armorItemName = armorItemName,
    )

    companion object {
        private const val CHUNK_MAGIC = 0x4D434B46 // "MCKF"
        private const val BACKUP_MAGIC = 0x4D43424B // "MCBK"
        private const val FORMAT_VERSION = 2
        const val MAX_BACKUPS_PER_WORLD = 5

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) sb.append(String.format("%02x", b))
            return sb.toString()
        }

        fun serializeSlots(slots: List<InventorySlot?>): String =
            slots.joinToString(";") { s ->
                if (s == null) "" else "${s.item.name},${s.count},${s.durability},${s.enchantLevel}"
            }

        fun deserializeSlots(raw: String): List<InventorySlot?> {
            if (raw.isBlank()) return List(36) { null }
            val parts = raw.split(";")
            return List(36) { i ->
                val p = parts.getOrNull(i).orEmpty()
                if (p.isBlank()) null
                else {
                    val tok = p.split(",")
                    val item = runCatching { ItemType.valueOf(tok[0]) }.getOrNull() ?: return@List null
                    val count = tok.getOrNull(1)?.toIntOrNull() ?: 1
                    val dur = tok.getOrNull(2)?.toIntOrNull() ?: item.maxDurability
                    val ench = tok.getOrNull(3)?.toIntOrNull()?.coerceIn(0, 3) ?: 0
                    InventorySlot(item, count, dur, ench)
                }
            }
        }

        fun serializeEntities(entities: List<LiveEntity>): String =
            entities.take(36).joinToString(";") { e ->
                "${e.kind.name},${e.x},${e.y},${e.z},${e.yaw},${e.health}"
            }

        fun deserializeEntities(raw: String): List<LiveEntity> {
            if (raw.isBlank()) return emptyList()
            var id = 100
            return raw.split(";").mapNotNull { entry ->
                val tok = entry.split(",")
                if (tok.size < 6) return@mapNotNull null
                val kind = runCatching { EntityKind.valueOf(tok[0]) }.getOrNull() ?: return@mapNotNull null
                val x = tok[1].toFloatOrNull() ?: return@mapNotNull null
                val y = tok[2].toFloatOrNull() ?: return@mapNotNull null
                val z = tok[3].toFloatOrNull() ?: return@mapNotNull null
                val yaw = tok[4].toFloatOrNull() ?: 0f
                val hp = tok[5].toFloatOrNull() ?: kind.maxHealth
                LiveEntity(id++, kind, x, y, z, yaw, hp)
            }
        }
    }
}
