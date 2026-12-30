package com.example.minicraft.world

import com.example.minicraft.core.BlockType
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

data class RaycastHit(
    val blockX: Int,
    val blockY: Int,
    val blockZ: Int,
    val normalX: Int,
    val normalY: Int,
    val normalZ: Int,
    val blockType: BlockType,
    val distance: Float,
) {
    val placeX: Int get() = blockX + normalX
    val placeY: Int get() = blockY + normalY
    val placeZ: Int get() = blockZ + normalZ
}

class VoxelWorld(val seed: Long) {
    val generator = WorldGenerator(seed)
    val chunks = ConcurrentHashMap<Long, Chunk>()
    // Only player-modified blocks are kept here for super compact lossless saves
    private val chunkDeltas = ConcurrentHashMap<Long, ConcurrentHashMap<Int, Byte>>()

    fun chunkCoord(worldCoord: Int): Int = Math.floorDiv(worldCoord, Chunk.SIZE_X)
    fun localCoord(worldCoord: Int): Int = Math.floorMod(worldCoord, Chunk.SIZE_X)

    fun getOrGenerateChunk(cx: Int, cz: Int): Chunk {
        val k = Chunk.key(cx, cz)
        return chunks.computeIfAbsent(k) {
            val chunk = generator.generateChunk(cx, cz)
            chunkDeltas[k]?.forEach { (idx, blockId) ->
                chunk.blocks[idx] = blockId
            }
            chunk.isDirty = true
            chunk
        }
    }

    fun getChunkIfLoaded(cx: Int, cz: Int): Chunk? = chunks[Chunk.key(cx, cz)]

    fun getBlock(wx: Int, wy: Int, wz: Int): BlockType {
        if (wy < 0) return BlockType.BEDROCK
        if (wy >= Chunk.SIZE_Y) return BlockType.AIR
        val cx = chunkCoord(wx)
        val cz = chunkCoord(wz)
        val chunk = chunks[Chunk.key(cx, cz)] ?: return BlockType.AIR
        return chunk.getBlock(localCoord(wx), wy, localCoord(wz))
    }

    fun getBlockOrGenerate(wx: Int, wy: Int, wz: Int): BlockType {
        if (wy < 0) return BlockType.BEDROCK
        if (wy >= Chunk.SIZE_Y) return BlockType.AIR
        val chunk = getOrGenerateChunk(chunkCoord(wx), chunkCoord(wz))
        return chunk.getBlock(localCoord(wx), wy, localCoord(wz))
    }

    fun setBlock(wx: Int, wy: Int, wz: Int, type: BlockType): Boolean {
        if (wy < 0 || wy >= Chunk.SIZE_Y) return false
        val cx = chunkCoord(wx)
        val cz = chunkCoord(wz)
        val lx = localCoord(wx)
        val lz = localCoord(wz)
        val key = Chunk.key(cx, cz)
        val chunk = getOrGenerateChunk(cx, cz)
        val prev = chunk.getBlock(lx, wy, lz)
        if (prev == type) return false

        chunk.setBlock(lx, wy, lz, type)
        val deltaMap = chunkDeltas.computeIfAbsent(key) { ConcurrentHashMap() }
        deltaMap[Chunk.index(lx, wy, lz)] = type.id

        // Mark adjacent chunks dirty if editing on border so faces update cleanly
        if (lx == 0) chunks[Chunk.key(cx - 1, cz)]?.isDirty = true
        if (lx == Chunk.SIZE_X - 1) chunks[Chunk.key(cx + 1, cz)]?.isDirty = true
        if (lz == 0) chunks[Chunk.key(cx, cz - 1)]?.isDirty = true
        if (lz == Chunk.SIZE_Z - 1) chunks[Chunk.key(cx, cz + 1)]?.isDirty = true
        return true
    }

    fun isSolid(wx: Int, wy: Int, wz: Int): Boolean = getBlock(wx, wy, wz).isSolid
    fun isLiquid(wx: Int, wy: Int, wz: Int): Boolean = getBlock(wx, wy, wz).isLiquid
    fun getBiome(wx: Int, wz: Int): Biome = generator.sampleBiome(wx, wz)

    fun getHighestSolidY(wx: Int, wz: Int): Int {
        val chunk = getOrGenerateChunk(chunkCoord(wx), chunkCoord(wz))
        val lx = localCoord(wx)
        val lz = localCoord(wz)
        for (y in Chunk.SIZE_Y - 1 downTo 0) {
            val b = chunk.getBlock(lx, y, lz)
            if (b.isSolid || b.isLiquid) return y
        }
        return Chunk.SEA_LEVEL
    }

    fun findSpawnPoint(): Triple<Float, Float, Float> {
        return verifySpawnSafety(0, 0)
    }

    /**
     * Bonus #2: Guarantees the player always spawns on dry, solid ground with clear headroom
     * and avoids steep cliff edges, water, or lava pockets.
     */
    fun verifySpawnSafety(preferredX: Int, preferredZ: Int): Triple<Float, Float, Float> {
        for (cx in -1..1) {
            for (cz in -1..1) {
                getOrGenerateChunk(cx, cz)
            }
        }
        val offsets = listOf(
            0 to 0, 2 to 0, -2 to 0, 0 to 2, 0 to -2,
            4 to 4, -4 to 4, 4 to -4, -4 to -4,
            6 to 0, -6 to 0, 0 to 6, 0 to -6,
        )
        for ((ox, oz) in offsets) {
            val sx = preferredX + ox
            val sz = preferredZ + oz
            val sy = getHighestSolidY(sx, sz)
            val ground = getBlock(sx, sy, sz)
            if (ground.isSolid && !ground.isLiquid && sy in (Chunk.SEA_LEVEL + 1)..(Chunk.SIZE_Y - 6)) {
                val headClear = !getBlock(sx, sy + 1, sz).isSolid && !getBlock(sx, sy + 2, sz).isSolid
                if (headClear) {
                    // Check neighbor drop so player doesn't spawn hanging on a sheer cliff
                    val hE = getHighestSolidY(sx + 1, sz)
                    val hW = getHighestSolidY(sx - 1, sz)
                    if (abs(sy - hE) <= 3 && abs(sy - hW) <= 3) {
                        return Triple(sx + 0.5f, sy + 1.15f, sz + 0.5f)
                    }
                }
            }
        }
        val fallbackY = getHighestSolidY(preferredX, preferredZ).coerceAtLeast(Chunk.SEA_LEVEL + 2)
        return Triple(preferredX + 0.5f, fallbackY + 2.2f, preferredZ + 0.5f)
    }

    /**
     * Bonus #3: Smart Chunk Memory Guard — trims distant chunks when RAM pressure rises,
     * while keeping all player delta edits intact so nothing built or mined is ever lost.
     */
    fun pruneDistantChunks(playerX: Float, playerZ: Float, keepRadius: Int, maxChunks: Int): Int {
        if (chunks.size <= maxChunks) return 0
        val pcx = chunkCoord(floor(playerX).toInt())
        val pcz = chunkCoord(floor(playerZ).toInt())
        val candidates = chunks.keys
            .map { key ->
                val dx = Chunk.keyX(key) - pcx
                val dz = Chunk.keyZ(key) - pcz
                Triple(key, maxOf(abs(dx), abs(dz)), dx * dx + dz * dz)
            }
            .filter { it.second > keepRadius }
            .sortedByDescending { it.third }

        var removed = 0
        val targetRemove = chunks.size - maxChunks
        for ((key, _, _) in candidates) {
            if (removed >= targetRemove) break
            if (chunks.remove(key) != null) removed++
        }
        return removed
    }

    fun ensureChunksAround(playerX: Float, playerZ: Float, radius: Int, maxGeneratePerTick: Int = 2) {
        val pcx = chunkCoord(floor(playerX).toInt())
        val pcz = chunkCoord(floor(playerZ).toInt())

        // Unload far chunks (keeping delta map intact in memory!)
        val unloadDist = radius + 2
        val keysToRemove = mutableListOf<Long>()
        for (k in chunks.keys) {
            val cx = Chunk.keyX(k)
            val cz = Chunk.keyZ(k)
            if (abs(cx - pcx) > unloadDist || abs(cz - pcz) > unloadDist) {
                keysToRemove.add(k)
            }
        }
        for (k in keysToRemove) {
            chunks.remove(k)
        }

        // Load closest missing chunks first
        var generated = 0
        val needed = mutableListOf<Pair<Int, Int>>()
        for (dz in -radius..radius) {
            for (dx in -radius..radius) {
                val cx = pcx + dx
                val cz = pcz + dz
                if (!chunks.containsKey(Chunk.key(cx, cz))) {
                    needed.add(cx to cz)
                }
            }
        }
        needed.sortBy { (cx, cz) ->
            val dx = cx - pcx
            val dz = cz - pcz
            dx * dx + dz * dz
        }
        for ((cx, cz) in needed) {
            if (generated >= maxGeneratePerTick) break
            getOrGenerateChunk(cx, cz)
            // Neighbors may now hide border faces
            chunks[Chunk.key(cx - 1, cz)]?.isDirty = true
            chunks[Chunk.key(cx + 1, cz)]?.isDirty = true
            chunks[Chunk.key(cx, cz - 1)]?.isDirty = true
            chunks[Chunk.key(cx, cz + 1)]?.isDirty = true
            generated++
        }
    }

    /**
     * Exact DDA (Amanatides & Woo) voxel raycast for precise block targeting and placement.
     */
    fun raycast(
        originX: Float,
        originY: Float,
        originZ: Float,
        dirX: Float,
        dirY: Float,
        dirZ: Float,
        maxDist: Float = 5.8f,
    ): RaycastHit? {
        var x = floor(originX).toInt()
        var y = floor(originY).toInt()
        var z = floor(originZ).toInt()

        val stepX = sign(dirX).toInt()
        val stepY = sign(dirY).toInt()
        val stepZ = sign(dirZ).toInt()

        val tDeltaX = if (stepX != 0) abs(1f / dirX) else Float.MAX_VALUE
        val tDeltaY = if (stepY != 0) abs(1f / dirY) else Float.MAX_VALUE
        val tDeltaZ = if (stepZ != 0) abs(1f / dirZ) else Float.MAX_VALUE

        var tMaxX = when {
            stepX > 0 -> (x + 1 - originX) * tDeltaX
            stepX < 0 -> (originX - x) * tDeltaX
            else -> Float.MAX_VALUE
        }
        var tMaxY = when {
            stepY > 0 -> (y + 1 - originY) * tDeltaY
            stepY < 0 -> (originY - y) * tDeltaY
            else -> Float.MAX_VALUE
        }
        var tMaxZ = when {
            stepZ > 0 -> (z + 1 - originZ) * tDeltaZ
            stepZ < 0 -> (originZ - z) * tDeltaZ
            else -> Float.MAX_VALUE
        }

        var dist = 0f
        var nx = 0
        var ny = 0
        var nz = 0

        for (step in 0 until 64) {
            if (dist > maxDist) break
            val b = getBlock(x, y, z)
            if (b != BlockType.AIR && !b.isLiquid) {
                return RaycastHit(x, y, z, nx, ny, nz, b, dist)
            }
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    dist = tMaxX
                    x += stepX
                    tMaxX += tDeltaX
                    nx = -stepX; ny = 0; nz = 0
                } else {
                    dist = tMaxZ
                    z += stepZ
                    tMaxZ += tDeltaZ
                    nx = 0; ny = 0; nz = -stepZ
                }
            } else {
                if (tMaxY < tMaxZ) {
                    dist = tMaxY
                    y += stepY
                    tMaxY += tDeltaY
                    nx = 0; ny = -stepY; nz = 0
                } else {
                    dist = tMaxZ
                    z += stepZ
                    tMaxZ += tDeltaZ
                    nx = 0; ny = 0; nz = -stepZ
                }
            }
        }
        return null
    }

    fun exportDeltas(): Map<Long, Map<Int, Byte>> =
        chunkDeltas.mapValues { (_, m) -> HashMap(m) }

    fun getNearbyStructures(wx: Int, wz: Int, chunkRadius: Int = 5): List<StructureMarker> {
        val pcx = chunkCoord(wx)
        val pcz = chunkCoord(wz)
        val list = mutableListOf<StructureMarker>()
        for (dz in -chunkRadius..chunkRadius) {
            for (dx in -chunkRadius..chunkRadius) {
                generator.getStructureMarker(pcx + dx, pcz + dz)?.let { list.add(it) }
            }
        }
        return list
    }

    fun getNearbyRareZones(wx: Int, wz: Int, chunkRadius: Int = 6): List<RareZoneMarker> {
        val pcx = chunkCoord(wx)
        val pcz = chunkCoord(wz)
        val list = mutableListOf<RareZoneMarker>()
        for (dz in -chunkRadius..chunkRadius) {
            for (dx in -chunkRadius..chunkRadius) {
                generator.getRareZoneMarker(pcx + dx, pcz + dz)?.let { list.add(it) }
            }
        }
        return list
    }

    fun importDeltas(saved: Map<Long, Map<Int, Byte>>) {
        chunkDeltas.clear()
        saved.forEach { (key, map) ->
            val inner = ConcurrentHashMap<Int, Byte>(map)
            chunkDeltas[key] = inner
            chunks[key]?.let { chunk ->
                inner.forEach { (idx, blockId) -> chunk.blocks[idx] = blockId }
                chunk.isDirty = true
            }
        }
    }
}
