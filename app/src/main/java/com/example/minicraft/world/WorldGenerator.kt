package com.example.minicraft.world

import com.example.minicraft.core.BlockType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

enum class StructureType(val arName: String, val enName: String, val blipColor: Long) {
    VILLAGE("قرية", "Village", 0xFF4CAF50),
    TEMPLE("معبد قديم", "Temple", 0xFFFFD54F),
    RUIN("أطلال مهجورة", "Ruin", 0xFF90A4AE),
    MINESHAFT("منجم قديم", "Mineshaft", 0xFF8D6E63),
    BOSS_ARENA("حلبة الزعيم", "Boss Arena", 0xFFFF2E63),
}

data class StructureMarker(
    val type: StructureType,
    val wx: Int,
    val wy: Int,
    val wz: Int,
)

class WorldGenerator(seed: Long) {
    private val noise = SeededNoise(seed)

    fun sampleBiome(wx: Int, wz: Int): Biome {
        val cont = noise.fbm2(wx * 0.0085, wz * 0.0085, 3, SALT_CONT)
        val temp = noise.fbm2(wx * 0.011, wz * 0.011, 2, SALT_TEMP)
        val moist = noise.fbm2(wx * 0.011, wz * 0.011, 2, SALT_MOIST)
        val river = abs(noise.fbm2(wx * 0.016, wz * 0.016, 2, SALT_RIVER))
        val ridge = abs(noise.fbm2(wx * 0.018, wz * 0.018, 3, SALT_MOUNTAIN))

        // Spawn area stays friendly plains with nearby exploration
        val distSpawn = hypot(wx.toDouble(), wz.toDouble())
        if (distSpawn < 22.0) return Biome.PLAINS

        if (cont < -0.34) {
            return if (noise.noise2(wx * 0.04, wz * 0.04, SALT_ISLAND) > 0.36) {
                Biome.ISLAND
            } else {
                Biome.OCEAN
            }
        }
        if (river < 0.042 && cont > -0.25 && cont < 0.35) {
            return Biome.RIVER
        }
        if (cont < -0.24) return Biome.BEACH
        if (ridge > 0.34 && cont > 0.08) {
            return if (temp < -0.18) Biome.SNOWY else Biome.MOUNTAINS
        }
        return when {
            temp < -0.24 -> Biome.SNOWY
            temp > 0.24 && moist < 0.02 -> Biome.DESERT
            temp > 0.14 && moist in 0.02..0.16 -> Biome.SAVANNA
            temp in -0.08..0.18 && moist > 0.28 -> Biome.SWAMP
            moist > 0.14 -> Biome.FOREST
            else -> Biome.PLAINS
        }
    }

    fun sampleHeight(wx: Int, wz: Int, biome: Biome): Int {
        val base = noise.fbm2(wx * 0.018, wz * 0.018, 4, SALT_HEIGHT)
        val detail = noise.fbm2(wx * 0.06, wz * 0.06, 2, SALT_DETAIL) * 2.5
        val ridge = abs(noise.fbm2(wx * 0.022, wz * 0.022, 3, SALT_MOUNTAIN))

        val h = when (biome) {
            Biome.OCEAN -> 13.0 + base * 5.0
            Biome.ISLAND -> 24.5 + base * 4.0 + detail * 0.6
            Biome.RIVER -> 18.0 + detail * 0.4
            Biome.BEACH -> 22.2 + base * 2.0
            Biome.SWAMP -> 21.8 + base * 2.2 + detail * 0.3
            Biome.SAVANNA -> 26.2 + base * 3.8 + detail * 0.4
            Biome.PLAINS -> 25.5 + base * 4.5 + detail * 0.7
            Biome.FOREST -> 26.5 + base * 5.5 + detail * 0.8
            Biome.DESERT -> 25.0 + base * 4.2 + detail * 0.5
            Biome.SNOWY -> 30.0 + base * 8.0 + ridge * 10.0 + detail
            Biome.MOUNTAINS -> 33.0 + base * 9.0 + ridge * 18.0 + detail * 1.4
        }

        val distSpawn = hypot(wx.toDouble(), wz.toDouble())
        val blended = if (distSpawn < 20.0) {
            val t = (distSpawn / 20.0).coerceIn(0.0, 1.0)
            26.0 * (1.0 - t) + h * t
        } else {
            h
        }
        return blended.roundToInt().coerceIn(8, Chunk.SIZE_Y - 12)
    }

    /**
     * Deterministic structure lookup for chunk (cx, cz).
     * Guarantees a friendly Village near spawn (chunk 1, 0) and a Boss Arena (chunk 2, 2)
     * plus procedural Villages, Temples, Ruins, and Mineshafts across the infinite world.
     */
    fun structureInChunk(cx: Int, cz: Int): StructureType? {
        if (cx == 0 && cz == 0) return null
        if (cx == 1 && cz == 0) return StructureType.VILLAGE
        if (cx == -1 && cz == 1) return StructureType.RUIN
        if (cx == 2 && cz == 2) return StructureType.BOSS_ARENA
        if (cx == 0 && cz == -2) return StructureType.TEMPLE

        val wx = cx * Chunk.SIZE_X + 8
        val wz = cz * Chunk.SIZE_Z + 8
        val biome = sampleBiome(wx, wz)
        if (biome == Biome.OCEAN || biome == Biome.RIVER) return null

        val r = noise.random01(cx, 17, cz, SALT_STRUCT)
        return when {
            r > 0.968 -> StructureType.BOSS_ARENA
            r > 0.925 && (biome == Biome.PLAINS || biome == Biome.SAVANNA) -> StructureType.VILLAGE
            r > 0.895 && (biome == Biome.DESERT || biome == Biome.FOREST || biome == Biome.SWAMP) -> StructureType.TEMPLE
            r > 0.865 -> StructureType.RUIN
            r > 0.835 -> StructureType.MINESHAFT
            else -> null
        }
    }

    fun getStructureMarker(cx: Int, cz: Int): StructureMarker? {
        val type = structureInChunk(cx, cz) ?: return null
        val wx = cx * Chunk.SIZE_X + 8
        val wz = cz * Chunk.SIZE_Z + 8
        val wy = if (type == StructureType.MINESHAFT) 15 else sampleHeight(wx, wz, sampleBiome(wx, wz)) + 1
        return StructureMarker(type, wx, wy, wz)
    }

    fun generateChunk(cx: Int, cz: Int): Chunk {
        val chunk = Chunk(cx, cz)
        val baseX = cx * Chunk.SIZE_X
        val baseZ = cz * Chunk.SIZE_Z
        val heights = IntArray(Chunk.SIZE_X * Chunk.SIZE_Z)
        val biomes = Array(Chunk.SIZE_X * Chunk.SIZE_Z) { Biome.PLAINS }

        for (lz in 0 until Chunk.SIZE_Z) {
            for (lx in 0 until Chunk.SIZE_X) {
                val wx = baseX + lx
                val wz = baseZ + lz
                val idx = lz * Chunk.SIZE_X + lx
                val biome = sampleBiome(wx, wz)
                val height = sampleHeight(wx, wz, biome)
                biomes[idx] = biome
                heights[idx] = height

                for (y in 0 until Chunk.SIZE_Y) {
                    val block = when {
                        y == 0 -> BlockType.BEDROCK
                        y == 1 && noise.random01(wx, y, wz, 55L) > 0.35 -> BlockType.BEDROCK
                        y > height -> {
                            when {
                                y <= Chunk.SEA_LEVEL -> {
                                    if (biome == Biome.SNOWY && y == Chunk.SEA_LEVEL) BlockType.ICE
                                    else BlockType.WATER
                                }
                                else -> BlockType.AIR
                            }
                        }
                        y == height -> surfaceBlock(biome, height)
                        y >= height - 3 -> subsurfaceBlock(biome, height)
                        else -> generateUnderground(wx, y, wz)
                    }
                    chunk.setBlock(lx, y, lz, block)
                }

                // Branching 3D Caves, Underground Lakes & Lava Pools
                for (y in 3 until max(4, height - 3)) {
                    val caveA = noise.noise3(wx * 0.085, y * 0.11, wz * 0.085, SALT_CAVE)
                    val caveB = noise.noise3(wx * 0.055, y * 0.075, wz * 0.055, SALT_CAVE + 77L)
                    val branch = abs(noise.noise3(wx * 0.048, y * 0.09, wz * 0.048, SALT_CAVE + 193L))
                    if (caveA > 0.43 || (caveA > 0.22 && abs(caveB) < 0.09) || (y in 8..20 && branch < 0.045)) {
                        val fill = when {
                            y <= 5 -> BlockType.LAVA
                            y in 10..12 && caveB > 0.18 -> BlockType.WATER // underground lake pocket
                            else -> BlockType.AIR
                        }
                        chunk.setBlock(lx, y, lz, fill)
                    }
                }
            }
        }

        // Structures pass (kept cleanly inside chunk bounds so no chunk-seam tears)
        val structType = structureInChunk(cx, cz)
        val centerIdx = 8 * Chunk.SIZE_X + 8
        val groundY = heights[centerIdx]
        if (structType != null) {
            when (structType) {
                StructureType.VILLAGE -> buildVillageHouseAndFarm(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 12))
                StructureType.TEMPLE -> buildTemple(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 13))
                StructureType.RUIN -> buildAbandonedRuin(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 10))
                StructureType.MINESHAFT -> buildMineshaft(chunk, 14)
                StructureType.BOSS_ARENA -> buildBossArena(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 2, Chunk.SIZE_Y - 12))
            }
        }

        // Living World Flora & Terrain Detail pass (skipped where structures sit)
        if (structType == null || structType == StructureType.MINESHAFT) {
            var placedWaterfall = false
            for (lz in 1 until Chunk.SIZE_Z - 1) {
                for (lx in 1 until Chunk.SIZE_X - 1) {
                    val wx = baseX + lx
                    val wz = baseZ + lz
                    val idx = lz * Chunk.SIZE_X + lx
                    val biome = biomes[idx]
                    val h = heights[idx]
                    val r = noise.random01(wx, h, wz, SALT_FLORA)

                    // Underwater aquatic kelp in ocean/river/lake beds
                    if (h in 10..(Chunk.SEA_LEVEL - 2) && (biome == Biome.OCEAN || biome == Biome.RIVER)) {
                        if (chunk.getBlock(lx, h + 1, lz) == BlockType.WATER && r > 0.87) {
                            val kelpH = 1 + (noise.random01(wx, 3, wz, SALT_FLORA) * 3).toInt()
                            for (dy in 1..kelpH) {
                                if (h + dy < Chunk.SEA_LEVEL - 1 && chunk.getBlock(lx, h + dy, lz) == BlockType.WATER) {
                                    chunk.setBlock(lx, h + dy, lz, BlockType.KELP)
                                }
                            }
                        }
                        continue
                    }

                    // Cave bioluminescent mushrooms inside deep dark air pockets
                    if (r > 0.94) {
                        for (cy in 6 until minOf(18, h - 4)) {
                            if (chunk.getBlock(lx, cy, lz) == BlockType.AIR &&
                                chunk.getBlock(lx, cy - 1, lz).let { it == BlockType.STONE || it == BlockType.COBBLESTONE || it == BlockType.GRAVEL }
                            ) {
                                chunk.setBlock(lx, cy, lz, BlockType.MUSHROOM)
                                break
                            }
                        }
                    }

                    if (h <= Chunk.SEA_LEVEL + 1 || h >= Chunk.SIZE_Y - 10) continue
                    val ground = chunk.getBlock(lx, h, lz)
                    val above = chunk.getBlock(lx, h + 1, lz)
                    if (above != BlockType.AIR) continue

                    // Mountain cliffside waterfall detail
                    if (!placedWaterfall && biome == Biome.MOUNTAINS && h >= 33 && lx in 2..13 && lz in 2..13 && r > 0.975) {
                        val dropCheck = heights[idx + 1]
                        if (h - dropCheck >= 4) {
                            placedWaterfall = true
                            chunk.setBlock(lx, h, lz, BlockType.WATER)
                            for (wy in dropCheck + 1..h) {
                                if (chunk.getBlock(lx + 1, wy, lz) == BlockType.AIR) {
                                    chunk.setBlock(lx + 1, wy, lz, BlockType.WATER)
                                }
                            }
                        }
                    }

                    when (biome) {
                        Biome.FOREST -> if (ground == BlockType.GRASS) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.935 -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                r in 0.80..0.90 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.76..0.785 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_YELLOW)
                                r in 0.735..0.76 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_RED)
                                r in 0.72..0.734 -> chunk.setBlock(lx, h + 1, lz, BlockType.MUSHROOM)
                            }
                        }
                        Biome.SWAMP -> if (ground == BlockType.GRASS || ground == BlockType.MOSSY_STONE) {
                            when {
                                lx in 2..13 && lz in 2..13 && ground == BlockType.GRASS && r > 0.955 -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                r in 0.82..0.91 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.77..0.81 -> chunk.setBlock(lx, h + 1, lz, BlockType.MUSHROOM)
                            }
                        }
                        Biome.PLAINS, Biome.ISLAND, Biome.SAVANNA -> if (ground == BlockType.GRASS) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.985 && (abs(wx) > 4 || abs(wz) > 4) -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                r in 0.74..0.88 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.70..0.725 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_YELLOW)
                                r in 0.675..0.70 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_RED)
                                biome == Biome.SAVANNA && r in 0.64..0.67 -> chunk.setBlock(lx, h + 1, lz, BlockType.SHRUB)
                            }
                        }
                        Biome.SNOWY -> if (ground == BlockType.SNOW || ground == BlockType.GRASS) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.975 -> placeSpruceTree(chunk, lx, h + 1, lz)
                                r in 0.94..0.96 -> chunk.setBlock(lx, h + 1, lz, BlockType.COBBLESTONE)
                            }
                        }
                        Biome.DESERT -> if (ground == BlockType.SAND) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.982 -> {
                                    val tall = 2 + (noise.random01(wx, 1, wz, 999L) * 2).toInt()
                                    for (dy in 1..tall) chunk.setBlock(lx, h + dy, lz, BlockType.CACTUS)
                                }
                                r in 0.92..0.965 -> chunk.setBlock(lx, h + 1, lz, BlockType.SHRUB)
                            }
                        }
                        Biome.MOUNTAINS -> if (ground == BlockType.STONE && r > 0.965) {
                            chunk.setBlock(lx, h + 1, lz, BlockType.COBBLESTONE)
                        } else if (ground == BlockType.GRASS && r in 0.80..0.88) {
                            chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                        }
                        else -> Unit
                    }
                }
            }
        }

        chunk.isDirty = true
        return chunk
    }

    private fun flattenPad(chunk: Chunk, minX: Int, maxX: Int, minZ: Int, maxZ: Int, y: Int, floorBlock: BlockType) {
        for (z in minZ..maxZ) {
            for (x in minX..maxX) {
                for (fy in y - 3 until y) {
                    if (fy > 1) chunk.setBlock(x, fy, z, BlockType.COBBLESTONE)
                }
                chunk.setBlock(x, y, z, floorBlock)
                for (cy in y + 1..minOf(Chunk.SIZE_Y - 1, y + 8)) {
                    chunk.setBlock(x, cy, z, BlockType.AIR)
                }
            }
        }
    }

    private fun buildVillageHouseAndFarm(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.GRASS)
        // House walls (5x5 inside)
        for (z in 3..9) {
            for (x in 3..9) {
                val isBorder = x == 3 || x == 9 || z == 3 || z == 9
                val isCorner = (x == 3 || x == 9) && (z == 3 || z == 9)
                chunk.setBlock(x, y, z, BlockType.PLANKS)
                if (isBorder) {
                    for (dy in 1..3) {
                        val b = when {
                            isCorner -> BlockType.OAK_WOOD
                            dy == 2 && (x == 6 || z == 6) && !(x == 6 && z == 9) -> BlockType.GLASS
                            else -> BlockType.PLANKS
                        }
                        chunk.setBlock(x, y + dy, z, b)
                    }
                }
                // Roof
                chunk.setBlock(x, y + 4, z, BlockType.OAK_WOOD)
            }
        }
        // Doorway
        chunk.setBlock(6, y + 1, 9, BlockType.AIR)
        chunk.setBlock(6, y + 2, 9, BlockType.AIR)
        // Interior Torch, Enchanting Table & Treasure Chest
        chunk.setBlock(4, y + 1, 4, BlockType.CHEST)
        chunk.setBlock(8, y + 1, 4, BlockType.ENCHANT_TABLE)
        chunk.setBlock(6, y + 3, 6, BlockType.TORCH)

        // Small Village Farm Plot beside the house
        for (x in 11..13) {
            for (z in 4..9) {
                if (x == 12 && z == 6) {
                    chunk.setBlock(x, y, z, BlockType.WATER)
                } else {
                    chunk.setBlock(x, y, z, BlockType.FARMLAND)
                    chunk.setBlock(x, y + 1, z, BlockType.WHEAT)
                }
            }
        }
        // Path torch post
        chunk.setBlock(6, y + 1, 11, BlockType.OAK_WOOD)
        chunk.setBlock(6, y + 2, 11, BlockType.TORCH)
    }

    private fun buildTemple(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.MOSSY_STONE)
        // Stepped ancient pyramid temple
        for (step in 0..3) {
            val min = 3 + step
            val max = 12 - step
            val ly = y + step + 1
            for (z in min..max) {
                for (x in min..max) {
                    val isEdge = x == min || x == max || z == min || z == max
                    if (isEdge || step == 3) {
                        chunk.setBlock(x, ly, z, if (step == 3) BlockType.GOLD_BLOCK else BlockType.MOSSY_STONE)
                    }
                }
            }
        }
        // Entrance & inner chamber with treasure
        chunk.setBlock(7, y + 1, 12, BlockType.AIR)
        chunk.setBlock(7, y + 2, 12, BlockType.AIR)
        chunk.setBlock(8, y + 1, 12, BlockType.AIR)
        chunk.setBlock(8, y + 2, 12, BlockType.AIR)
        chunk.setBlock(7, y + 1, 7, BlockType.CHEST)
        chunk.setBlock(8, y + 1, 7, BlockType.GOLD_BLOCK)
        chunk.setBlock(5, y + 1, 5, BlockType.TORCH)
        chunk.setBlock(10, y + 1, 5, BlockType.TORCH)
    }

    private fun buildAbandonedRuin(chunk: Chunk, y: Int) {
        flattenPad(chunk, 4, 11, 4, 11, y, BlockType.COBBLESTONE)
        for (x in 5..10) {
            chunk.setBlock(x, y + 1, 5, BlockType.MOSSY_STONE)
            if (x % 2 == 0) chunk.setBlock(x, y + 2, 5, BlockType.COBBLESTONE)
            chunk.setBlock(x, y + 1, 10, BlockType.BRICKS)
        }
        for (z in 5..10) {
            chunk.setBlock(5, y + 1, z, BlockType.MOSSY_STONE)
            if (z % 2 == 1) chunk.setBlock(5, y + 2, z, BlockType.MOSSY_STONE)
        }
        chunk.setBlock(7, y + 1, 7, BlockType.CHEST)
        chunk.setBlock(9, y + 1, 6, BlockType.TORCH)
    }

    private fun buildMineshaft(chunk: Chunk, y: Int) {
        // Horizontal tunnel across chunk with timber supports and ore veins
        for (x in 2..13) {
            for (z in 6..9) {
                chunk.setBlock(x, y, z, BlockType.PLANKS)
                chunk.setBlock(x, y + 1, z, BlockType.AIR)
                chunk.setBlock(x, y + 2, z, BlockType.AIR)
                chunk.setBlock(x, y + 3, z, BlockType.AIR)
            }
            if (x % 4 == 2) {
                chunk.setBlock(x, y + 1, 6, BlockType.OAK_WOOD)
                chunk.setBlock(x, y + 2, 6, BlockType.OAK_WOOD)
                chunk.setBlock(x, y + 1, 9, BlockType.OAK_WOOD)
                chunk.setBlock(x, y + 2, 9, BlockType.OAK_WOOD)
                for (z in 6..9) chunk.setBlock(x, y + 3, z, BlockType.OAK_WOOD)
                chunk.setBlock(x, y + 2, 7, BlockType.TORCH)
            }
        }
        chunk.setBlock(12, y + 1, 7, BlockType.CHEST)
        chunk.setBlock(13, y + 1, 8, BlockType.GOLD_ORE)
        chunk.setBlock(13, y + 2, 8, BlockType.DIAMOND_ORE)
    }

    private fun buildBossArena(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.OBSIDIAN)
        // Four obsidian pillars with burning torches
        val corners = listOf(3 to 3, 12 to 3, 3 to 12, 12 to 12)
        for ((px, pz) in corners) {
            for (dy in 1..4) chunk.setBlock(px, y + dy, pz, BlockType.OBSIDIAN)
            chunk.setBlock(px, y + 5, pz, BlockType.GOLD_BLOCK)
            chunk.setBlock(px, y + 6, pz, BlockType.TORCH)
        }
        // Central Boss Summoning Altar & Reward Chest
        chunk.setBlock(7, y + 1, 7, BlockType.BOSS_ALTAR)
        chunk.setBlock(8, y + 1, 7, BlockType.ENCHANT_TABLE)
        chunk.setBlock(7, y + 1, 4, BlockType.CHEST)
    }

    private fun surfaceBlock(biome: Biome, height: Int): BlockType = when {
        height <= Chunk.SEA_LEVEL - 1 -> BlockType.SAND
        biome == Biome.DESERT || biome == Biome.BEACH -> BlockType.SAND
        biome == Biome.SNOWY -> BlockType.SNOW
        biome == Biome.MOUNTAINS -> when {
            height >= 44 -> BlockType.SNOW
            height >= 36 -> BlockType.STONE
            else -> BlockType.GRASS
        }
        biome == Biome.SWAMP -> BlockType.MOSSY_STONE
        else -> BlockType.GRASS
    }

    private fun subsurfaceBlock(biome: Biome, height: Int): BlockType = when {
        biome == Biome.DESERT || biome == Biome.BEACH || height <= Chunk.SEA_LEVEL -> BlockType.SAND
        biome == Biome.MOUNTAINS && height >= 36 -> BlockType.STONE
        else -> BlockType.DIRT
    }

    private fun generateUnderground(wx: Int, y: Int, wz: Int): BlockType {
        val r = noise.random01(wx, y, wz, SALT_ORE)
        return when {
            y in 3..14 && r > 0.991 -> BlockType.DIAMOND_ORE
            y in 3..16 && r in 0.987..0.991 && abs(wx) > 16 -> BlockType.EMERALD_ORE
            y in 4..10 && r in 0.981..0.986 -> BlockType.OBSIDIAN
            y in 5..20 && r in 0.973..0.981 -> BlockType.GOLD_ORE
            y in 4..34 && r in 0.950..0.968 -> BlockType.IRON_ORE
            y in 6..42 && r in 0.918..0.943 -> BlockType.COAL_ORE
            r < 0.045 -> BlockType.GRAVEL
            else -> BlockType.STONE
        }
    }

    private fun placeOakTree(chunk: Chunk, lx: Int, baseY: Int, lz: Int, wx: Int, wz: Int) {
        val trunkH = 4 + (noise.random01(wx, baseY, wz, 222L) * 2).toInt()
        for (dy in 0 until trunkH) {
            chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val top = baseY + trunkH
        for (dy in -2..1) {
            val radius = if (dy >= 0) 1 else 2
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    if (dx == 0 && dz == 0 && dy < 0) continue
                    if (radius == 2 && abs(dx) == 2 && abs(dz) == 2 && dy == -1) continue
                    val nx = lx + dx
                    val ny = top + dy
                    val nz = lz + dz
                    if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z && ny in 0 until Chunk.SIZE_Y) {
                        if (chunk.getBlock(nx, ny, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, ny, nz, BlockType.LEAVES)
                        }
                    }
                }
            }
        }
    }

    private fun placeSpruceTree(chunk: Chunk, lx: Int, baseY: Int, lz: Int) {
        val trunkH = 5
        for (dy in 0 until trunkH) {
            chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val layers = listOf(2, 1, 1, 0)
        for ((i, rad) in layers.withIndex()) {
            val y = baseY + 2 + i
            for (dx in -rad..rad) {
                for (dz in -rad..rad) {
                    if (dx == 0 && dz == 0 && i < 3) continue
                    val nx = lx + dx
                    val nz = lz + dz
                    if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z && y in 0 until Chunk.SIZE_Y) {
                        if (chunk.getBlock(nx, y, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, y, nz, BlockType.LEAVES)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val SALT_CONT = 101L
        private const val SALT_TEMP = 202L
        private const val SALT_MOIST = 303L
        private const val SALT_RIVER = 404L
        private const val SALT_MOUNTAIN = 505L
        private const val SALT_ISLAND = 606L
        private const val SALT_HEIGHT = 707L
        private const val SALT_DETAIL = 808L
        private const val SALT_CAVE = 909L
        private const val SALT_FLORA = 1010L
        private const val SALT_ORE = 1111L
        private const val SALT_STRUCT = 2222L
    }
}
