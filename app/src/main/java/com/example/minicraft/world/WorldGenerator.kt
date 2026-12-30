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
    CASTLE("قلعة حجرية", "Medieval Castle", 0xFFB0BEC5),
    PORTAL_SHRINE("بوابة متوهجة", "Glowing Portal", 0xFFC04DFF),
}

data class StructureMarker(
    val type: StructureType,
    val wx: Int,
    val wy: Int,
    val wz: Int,
)

enum class RareZoneType(
    val arName: String,
    val enName: String,
    val arDesc: String,
    val enDesc: String,
    val colorHex: Long,
) {
    CRYSTAL_GROVE(
        "غابة الكريستال النادرة",
        "Crystal Grove",
        "تجمّع نادر لبلورات متوهجة وخامات ثمينة بين الأحجار المطحلبة.",
        "A rare sanctuary of glowing crystal spires and precious veins.",
        0xFF2FE4FF,
    ),
    ANCIENT_OASIS(
        "الواحة القديمة",
        "Ancient Oasis",
        "بحيرة صافية وسط الصحراء تحيط بها النخيل والكنوز المدفونة.",
        "A serene desert lagoon ringed by oasis palms and hidden relics.",
        0xFF39D353,
    ),
    EMERALD_SANCTUARY(
        "ملاذ الزمرد",
        "Emerald Sanctuary",
        "معلم حجري مطحلب يحرس عروق الزمرد النادرة والزهور البرية.",
        "A mossy elevated shrine guarding rare emerald veins and blooms.",
        0xFF00E676,
    ),
    OBSIDIAN_CRATER(
        "فوهة الأوبسيديان",
        "Obsidian Crater",
        "فوهة بركانية قديمة مليئة بالأوبسيديان والحمم والخامات العميقة.",
        "An ancient volcanic ring rich in obsidian, lava, and deep ores.",
        0xFFAB47BC,
    ),
}

data class RareZoneMarker(
    val type: RareZoneType,
    val wx: Int,
    val wy: Int,
    val wz: Int,
)

data class MacroBiomeCell(
    val biome: Biome,
    val height: Int,
    val structure: StructureType?,
    val rareZone: RareZoneType?,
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
        if (distSpawn < 18.0) return Biome.PLAINS
        // Guarantee a vibrant Cherry Blossom Grove close to spawn (northwest)
        if (wx in -44..-12 && wz in -36..-6) return Biome.CHERRY_GROVE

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
            temp in -0.06..0.22 && moist > 0.20 -> Biome.CHERRY_GROVE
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
            Biome.CHERRY_GROVE -> 27.5 + base * 4.2 + detail * 0.6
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
        if (cx == 2 && cz == -1) return StructureType.CASTLE
        if (cx == 0 && cz == 2) return StructureType.PORTAL_SHRINE
        if (cx == -1 && cz == 1) return StructureType.RUIN
        if (cx == 2 && cz == 2) return StructureType.BOSS_ARENA
        if (cx == 0 && cz == -2) return StructureType.TEMPLE

        val wx = cx * Chunk.SIZE_X + 8
        val wz = cz * Chunk.SIZE_Z + 8
        val biome = sampleBiome(wx, wz)
        if (biome == Biome.OCEAN || biome == Biome.RIVER) return null

        val r = noise.random01(cx, 17, cz, SALT_STRUCT)
        return when {
            r > 0.976 -> StructureType.CASTLE
            r > 0.960 -> StructureType.BOSS_ARENA
            r > 0.946 && biome != Biome.DESERT -> StructureType.PORTAL_SHRINE
            r > 0.920 && (biome == Biome.PLAINS || biome == Biome.SAVANNA) -> StructureType.VILLAGE
            r > 0.892 && (biome == Biome.DESERT || biome == Biome.FOREST || biome == Biome.SWAMP) -> StructureType.TEMPLE
            r > 0.864 -> StructureType.RUIN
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

    /**
     * Deterministic rare special zone lookup tied to biome and chunk distance from spawn.
     * Avoids colliding with major structures and keeps spawn zone welcoming.
     */
    fun rareZoneInChunk(cx: Int, cz: Int): RareZoneType? {
        if (abs(cx) <= 1 && abs(cz) <= 1) return null
        if (structureInChunk(cx, cz) != null) return null
        val wx = cx * Chunk.SIZE_X + 8
        val wz = cz * Chunk.SIZE_Z + 8
        val biome = sampleBiome(wx, wz)
        if (biome == Biome.OCEAN || biome == Biome.RIVER || biome == Biome.BEACH) return null

        val r = noise.random01(cx, 31, cz, SALT_RARE_ZONE)
        return when {
            biome == Biome.DESERT && r > 0.90 -> RareZoneType.ANCIENT_OASIS
            (biome == Biome.FOREST || biome == Biome.SWAMP) && r > 0.91 -> RareZoneType.EMERALD_SANCTUARY
            (biome == Biome.MOUNTAINS || biome == Biome.SNOWY) && r > 0.915 -> RareZoneType.CRYSTAL_GROVE
            (biome == Biome.MOUNTAINS || biome == Biome.DESERT) && r in 0.87..0.895 -> RareZoneType.OBSIDIAN_CRATER
            r > 0.965 -> RareZoneType.CRYSTAL_GROVE
            else -> null
        }
    }

    fun getRareZoneMarker(cx: Int, cz: Int): RareZoneMarker? {
        val type = rareZoneInChunk(cx, cz) ?: return null
        val wx = cx * Chunk.SIZE_X + 8
        val wz = cz * Chunk.SIZE_Z + 8
        val wy = sampleHeight(wx, wz, sampleBiome(wx, wz)) + 1
        return RareZoneMarker(type, wx, wy, wz)
    }

    /**
     * Fast macro world sampler for the Exploration Map & seed-driven loading preview landscapes
     * without allocating full 16x64x16 chunk voxel arrays.
     */
    fun sampleMacroCell(wx: Int, wz: Int): MacroBiomeCell {
        val biome = sampleBiome(wx, wz)
        val height = sampleHeight(wx, wz, biome)
        val cx = Math.floorDiv(wx, Chunk.SIZE_X)
        val cz = Math.floorDiv(wz, Chunk.SIZE_Z)
        return MacroBiomeCell(
            biome = biome,
            height = height,
            structure = structureInChunk(cx, cz),
            rareZone = rareZoneInChunk(cx, cz),
        )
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

        // Structures & Rare Zones pass (kept cleanly inside chunk bounds so no chunk-seam tears)
        val structType = structureInChunk(cx, cz)
        val rareZone = rareZoneInChunk(cx, cz)
        val centerIdx = 8 * Chunk.SIZE_X + 8
        val groundY = heights[centerIdx]
        if (structType != null) {
            when (structType) {
                StructureType.VILLAGE -> buildVillageHouseAndFarm(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 12))
                StructureType.TEMPLE -> buildTemple(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 13))
                StructureType.RUIN -> buildAbandonedRuin(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 10))
                StructureType.MINESHAFT -> buildMineshaft(chunk, 14)
                StructureType.BOSS_ARENA -> buildBossArena(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 2, Chunk.SIZE_Y - 12))
                StructureType.CASTLE -> buildCastle(chunk, groundY.coerceIn(27, Chunk.SIZE_Y - 19))
                StructureType.PORTAL_SHRINE -> buildPortalShrine(chunk, groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 11))
            }
        } else if (rareZone != null) {
            val ry = groundY.coerceIn(Chunk.SEA_LEVEL + 1, Chunk.SIZE_Y - 13)
            when (rareZone) {
                RareZoneType.CRYSTAL_GROVE -> buildCrystalGrove(chunk, ry)
                RareZoneType.ANCIENT_OASIS -> buildAncientOasis(chunk, ry)
                RareZoneType.EMERALD_SANCTUARY -> buildEmeraldSanctuary(chunk, ry)
                RareZoneType.OBSIDIAN_CRATER -> buildObsidianCrater(chunk, ry)
            }
        }

        // Living World Flora & Terrain Detail pass (skipped where structures/rare zones sit)
        if ((structType == null || structType == StructureType.MINESHAFT) && rareZone == null) {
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
                        Biome.CHERRY_GROVE -> if (ground == BlockType.GRASS) {
                            when {
                                lx in 3..12 && lz in 3..12 && r > 0.935 -> placeCherryTree(chunk, lx, h + 1, lz, wx, wz)
                                r in 0.72..0.88 -> chunk.setBlock(lx, h + 1, lz, BlockType.PINK_PETALS)
                                r in 0.62..0.71 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.59..0.61 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_YELLOW)
                            }
                        }
                        Biome.FOREST -> if (ground == BlockType.GRASS) {
                            when {
                                lx in 3..12 && lz in 3..12 && r > 0.968 -> placeCanopyOakTree(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r in 0.935..0.968 -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r in 0.916..0.925 -> placeBoulder(chunk, lx, h + 1, lz, mossy = true)
                                r in 0.80..0.90 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.76..0.785 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_YELLOW)
                                r in 0.735..0.76 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_RED)
                                r in 0.72..0.734 -> chunk.setBlock(lx, h + 1, lz, BlockType.MUSHROOM)
                            }
                        }
                        Biome.SWAMP -> if (ground == BlockType.GRASS || ground == BlockType.MOSSY_STONE) {
                            when {
                                lx in 2..13 && lz in 2..13 && ground == BlockType.GRASS && r > 0.955 -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r in 0.935..0.945 -> placeBoulder(chunk, lx, h + 1, lz, mossy = true)
                                r in 0.82..0.91 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.77..0.81 -> chunk.setBlock(lx, h + 1, lz, BlockType.MUSHROOM)
                            }
                        }
                        Biome.PLAINS, Biome.ISLAND, Biome.SAVANNA -> if (ground == BlockType.GRASS) {
                            when {
                                biome == Biome.SAVANNA && lx in 3..12 && lz in 3..12 && r > 0.976 -> placeAcaciaTree(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r > 0.985 && (abs(wx) > 4 || abs(wz) > 4) -> placeOakTree(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r in 0.962..0.968 && (abs(wx) > 8 || abs(wz) > 8) -> placeBoulder(chunk, lx, h + 1, lz, mossy = biome == Biome.ISLAND)
                                r in 0.74..0.88 -> chunk.setBlock(lx, h + 1, lz, BlockType.TALL_GRASS)
                                r in 0.70..0.725 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_YELLOW)
                                r in 0.675..0.70 -> chunk.setBlock(lx, h + 1, lz, BlockType.FLOWER_RED)
                                biome == Biome.SAVANNA && r in 0.64..0.67 -> chunk.setBlock(lx, h + 1, lz, BlockType.SHRUB)
                            }
                        }
                        Biome.SNOWY -> if (ground == BlockType.SNOW || ground == BlockType.GRASS) {
                            when {
                                lx in 3..12 && lz in 3..12 && r > 0.98 -> placeAlpinePine(chunk, lx, h + 1, lz, wx, wz)
                                lx in 2..13 && lz in 2..13 && r in 0.965..0.98 -> placeSpruceTree(chunk, lx, h + 1, lz)
                                lx in 2..13 && lz in 2..13 && r in 0.935..0.95 -> placeBoulder(chunk, lx, h + 1, lz, mossy = false, snowCap = true)
                            }
                        }
                        Biome.DESERT -> if (ground == BlockType.SAND) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.982 -> {
                                    val tall = 2 + (noise.random01(wx, 1, wz, 999L) * 2).toInt()
                                    for (dy in 1..tall) chunk.setBlock(lx, h + dy, lz, BlockType.CACTUS)
                                }
                                lx in 2..13 && lz in 2..13 && r in 0.967..0.973 -> placeBoulder(chunk, lx, h + 1, lz, mossy = false)
                                r in 0.92..0.965 -> chunk.setBlock(lx, h + 1, lz, BlockType.SHRUB)
                            }
                        }
                        Biome.MOUNTAINS -> if (ground == BlockType.STONE) {
                            when {
                                lx in 2..13 && lz in 2..13 && r > 0.962 -> placeBoulder(chunk, lx, h + 1, lz, mossy = false, snowCap = h >= 39)
                                r in 0.94..0.962 -> chunk.setBlock(lx, h + 1, lz, BlockType.GRAVEL)
                            }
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

    /**
     * Multi-tower medieval stone & slate-roof citadel inspired by iconic hilltop castles.
     * Kept strictly inside lx, lz in 1..14 and below Chunk.SIZE_Y - 1.
     */
    private fun buildCastle(chunk: Chunk, y: Int) {
        flattenPad(chunk, 1, 14, 1, 14, y, BlockType.CASTLE_STONE)
        // Outer curtain walls & battlements
        for (z in 2..13) {
            for (x in 2..13) {
                val edge = x == 2 || x == 13 || z == 2 || z == 13
                if (edge) {
                    for (dy in 1..4) chunk.setBlock(x, y + dy, z, BlockType.CASTLE_STONE)
                    if ((x + z) % 2 == 0) chunk.setBlock(x, y + 5, z, BlockType.CASTLE_STONE)
                }
            }
        }
        // Grand arched entrance gate facing south (+Z)
        for (gx in 7..8) {
            for (gy in 1..3) chunk.setBlock(gx, y + gy, 13, BlockType.AIR)
        }
        chunk.setBlock(6, y + 2, 14, BlockType.TORCH)
        chunk.setBlock(9, y + 2, 14, BlockType.TORCH)

        // Four corner watchtowers with pointed dark-slate roofs
        val corners = listOf(2 to 2, 12 to 2, 2 to 12, 12 to 12)
        for ((tx, tz) in corners) {
            for (dx in 0..1) {
                for (dz in 0..1) {
                    for (dy in 1..8) {
                        val blk = if (dy == 5 && (dx + dz == 1)) BlockType.GLASS else BlockType.CASTLE_STONE
                        chunk.setBlock(tx + dx, y + dy, tz + dz, blk)
                    }
                    chunk.setBlock(tx + dx, y + 9, tz + dz, BlockType.CASTLE_ROOF)
                    chunk.setBlock(tx + dx, y + 10, tz + dz, BlockType.CASTLE_ROOF)
                }
            }
            chunk.setBlock(tx, y + 11, tz, BlockType.TORCH)
        }

        // Tall central royal keep with pitched slate spire & glowing windows
        for (z in 5..10) {
            for (x in 5..10) {
                val wall = x == 5 || x == 10 || z == 5 || z == 10
                if (wall) {
                    for (dy in 1..10) {
                        val isWin = (dy == 4 || dy == 8) && (x == 7 || x == 8 || z == 7 || z == 8)
                        chunk.setBlock(x, y + dy, z, if (isWin) BlockType.GLASS else BlockType.CASTLE_STONE)
                    }
                } else {
                    chunk.setBlock(x, y, z, BlockType.PLANKS)
                    chunk.setBlock(x, y + 6, z, BlockType.PLANKS)
                }
            }
        }
        // Keep entrance
        chunk.setBlock(7, y + 1, 10, BlockType.AIR)
        chunk.setBlock(8, y + 1, 10, BlockType.AIR)
        chunk.setBlock(7, y + 2, 10, BlockType.AIR)
        chunk.setBlock(8, y + 2, 10, BlockType.AIR)
        // Stepped medieval slate spire
        for (step in 0..3) {
            val min = 5 + step
            val max = 10 - step
            val ry = y + 11 + step
            if (ry >= Chunk.SIZE_Y - 2) break
            for (z in min..max) {
                for (x in min..max) {
                    chunk.setBlock(x, ry, z, BlockType.CASTLE_ROOF)
                }
            }
        }
        chunk.setBlock(7, (y + 15).coerceAtMost(Chunk.SIZE_Y - 2), 7, BlockType.GOLD_BLOCK)
        chunk.setBlock(8, (y + 15).coerceAtMost(Chunk.SIZE_Y - 2), 8, BlockType.GOLD_BLOCK)
        // Royal treasure & enchanting room
        chunk.setBlock(7, y + 1, 7, BlockType.CHEST)
        chunk.setBlock(8, y + 1, 7, BlockType.ENCHANT_TABLE)
        chunk.setBlock(6, y + 2, 6, BlockType.TORCH)
        chunk.setBlock(9, y + 2, 6, BlockType.TORCH)
    }

    /**
     * Scenic Obsidian Portal Shrine beside a reflective shallow pool with golden wildflowers & torches.
     */
    private fun buildPortalShrine(chunk: Chunk, y: Int) {
        flattenPad(chunk, 1, 14, 1, 14, y, BlockType.GRASS)
        // Reflective shallow lake basin in front of the portal (+Z side)
        for (z in 8..13) {
            for (x in 2..13) {
                val edge = x == 2 || x == 13 || z == 13
                if (edge) {
                    chunk.setBlock(x, y, z, BlockType.SAND)
                } else {
                    chunk.setBlock(x, y - 1, z, BlockType.SAND)
                    chunk.setBlock(x, y, z, BlockType.WATER)
                }
            }
        }
        // Obsidian portal frame (4 wide x 5 tall) filled with glowing magenta PORTAL_BLOCK core
        for (px in 6..9) {
            chunk.setBlock(px, y, 5, BlockType.OBSIDIAN)
            chunk.setBlock(px, y + 5, 5, BlockType.OBSIDIAN)
        }
        for (py in 1..4) {
            chunk.setBlock(6, y + py, 5, BlockType.OBSIDIAN)
            chunk.setBlock(9, y + py, 5, BlockType.OBSIDIAN)
            chunk.setBlock(7, y + py, 5, BlockType.PORTAL_BLOCK)
            chunk.setBlock(8, y + py, 5, BlockType.PORTAL_BLOCK)
        }
        // Shoreline torches & golden wildflowers echoing sunset portal ambiance
        chunk.setBlock(5, y + 1, 6, BlockType.TORCH)
        chunk.setBlock(10, y + 1, 6, BlockType.TORCH)
        for (fx in listOf(3, 4, 11, 12)) {
            chunk.setBlock(fx, y + 1, 6, BlockType.FLOWER_YELLOW)
            chunk.setBlock(fx, y + 1, 4, BlockType.FLOWER_YELLOW)
        }
        chunk.setBlock(4, y + 1, 5, BlockType.PINK_PETALS)
        chunk.setBlock(11, y + 1, 5, BlockType.PINK_PETALS)
        chunk.setBlock(7, y + 1, 3, BlockType.CHEST)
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

    private fun buildCrystalGrove(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.MOSSY_STONE)
        // Central crystalline spire cluster
        val spires = listOf(Triple(7, 7, 5), Triple(9, 6, 4), Triple(5, 8, 3), Triple(8, 10, 3))
        for ((sx, sz, h) in spires) {
            for (dy in 1..h) {
                val blk = if (dy == h) BlockType.DIAMOND_ORE else if (dy % 2 == 0) BlockType.EMERALD_ORE else BlockType.ICE
                chunk.setBlock(sx, y + dy, sz, blk)
            }
        }
        // Soft bioluminescent mushrooms & flowers around crystal ring
        val glowSpots = listOf(4 to 5, 11 to 5, 4 to 11, 11 to 11, 6 to 4, 10 to 10)
        for ((gx, gz) in glowSpots) {
            chunk.setBlock(gx, y + 1, gz, BlockType.MUSHROOM)
        }
        chunk.setBlock(7, y + 1, 5, BlockType.TORCH)
        chunk.setBlock(8, y + 1, 8, BlockType.ENCHANT_TABLE)
    }

    private fun buildAncientOasis(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.SAND)
        for (z in 3..12) {
            for (x in 3..12) {
                val dist = hypot((x - 7.5), (z - 7.5))
                when {
                    dist < 2.6 -> {
                        chunk.setBlock(x, y, z, BlockType.WATER)
                        chunk.setBlock(x, y - 1, z, BlockType.SAND)
                    }
                    dist < 4.2 -> {
                        chunk.setBlock(x, y, z, BlockType.GRASS)
                        if ((x + z) % 3 == 0) chunk.setBlock(x, y + 1, z, BlockType.TALL_GRASS)
                    }
                }
            }
        }
        // Oasis palm trees framing the spring
        placeOasisPalm(chunk, 4, y + 1, 4)
        placeOasisPalm(chunk, 11, y + 1, 10)
        // Small relic stash & wheat plot
        chunk.setBlock(10, y, 5, BlockType.FARMLAND)
        chunk.setBlock(10, y + 1, 5, BlockType.WHEAT)
        chunk.setBlock(5, y + 1, 11, BlockType.CHEST)
        chunk.setBlock(6, y + 1, 11, BlockType.TORCH)
    }

    private fun buildEmeraldSanctuary(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.GRASS)
        for (z in 4..11) {
            for (x in 4..11) {
                val isEdge = x == 4 || x == 11 || z == 4 || z == 11
                chunk.setBlock(x, y, z, if (isEdge) BlockType.MOSSY_STONE else BlockType.GRASS)
                if (isEdge && ((x == 4 || x == 11) && (z == 4 || z == 11))) {
                    chunk.setBlock(x, y + 1, z, BlockType.MOSSY_STONE)
                    chunk.setBlock(x, y + 2, z, BlockType.EMERALD_ORE)
                    chunk.setBlock(x, y + 3, z, BlockType.TORCH)
                } else if (!isEdge && (x + z) % 4 == 0) {
                    chunk.setBlock(x, y + 1, z, if (x % 2 == 0) BlockType.FLOWER_YELLOW else BlockType.FLOWER_RED)
                }
            }
        }
        chunk.setBlock(7, y + 1, 7, BlockType.GOLD_BLOCK)
        chunk.setBlock(8, y + 1, 7, BlockType.EMERALD_ORE)
        chunk.setBlock(7, y + 1, 8, BlockType.CHEST)
    }

    private fun buildObsidianCrater(chunk: Chunk, y: Int) {
        flattenPad(chunk, 2, 13, 2, 13, y, BlockType.OBSIDIAN)
        for (z in 3..12) {
            for (x in 3..12) {
                val dist = hypot((x - 7.5), (z - 7.5))
                when {
                    dist < 1.9 -> {
                        chunk.setBlock(x, y, z, BlockType.LAVA)
                        chunk.setBlock(x, y - 1, z, BlockType.OBSIDIAN)
                    }
                    dist in 3.6..4.8 -> {
                        val rimH = 1 + ((x * 7 + z * 13) % 2)
                        for (dy in 1..rimH) chunk.setBlock(x, y + dy, z, BlockType.OBSIDIAN)
                    }
                }
            }
        }
        chunk.setBlock(5, y + 1, 7, BlockType.GOLD_ORE)
        chunk.setBlock(10, y + 1, 7, BlockType.DIAMOND_ORE)
        chunk.setBlock(7, y + 2, 3, BlockType.TORCH)
        chunk.setBlock(8, y + 2, 12, BlockType.TORCH)
    }

    private fun placeBoulder(chunk: Chunk, lx: Int, baseY: Int, lz: Int, mossy: Boolean, snowCap: Boolean = false) {
        val core = if (mossy) BlockType.MOSSY_STONE else BlockType.COBBLESTONE
        val trim = if (mossy) BlockType.COBBLESTONE else BlockType.STONE
        for (dx in -1..1) {
            for (dz in -1..1) {
                if (abs(dx) == 1 && abs(dz) == 1) continue
                val nx = lx + dx
                val nz = lz + dz
                if (nx in 1..14 && nz in 1..14) {
                    chunk.setBlock(nx, baseY, nz, if (dx == 0 && dz == 0) core else trim)
                    if (dx == 0 && dz == 0) {
                        chunk.setBlock(nx, baseY + 1, nz, trim)
                        if (snowCap) chunk.setBlock(nx, baseY + 2, nz, BlockType.SNOW)
                    }
                }
            }
        }
    }

    private fun placeCanopyOakTree(chunk: Chunk, lx: Int, baseY: Int, lz: Int, wx: Int, wz: Int) {
        val trunkH = 6 + (noise.random01(wx, baseY, wz, 333L) * 2).toInt()
        for (dy in 0 until trunkH) {
            if (baseY + dy < Chunk.SIZE_Y - 3) chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val top = (baseY + trunkH).coerceAtMost(Chunk.SIZE_Y - 3)
        for (dy in -2..1) {
            val rad = if (dy >= 1) 1 else if (dy == 0) 2 else 3
            for (dx in -rad..rad) {
                for (dz in -rad..rad) {
                    if (rad >= 2 && abs(dx) == rad && abs(dz) == rad) continue
                    val nx = lx + dx; val ny = top + dy; val nz = lz + dz
                    if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z && ny in 0 until Chunk.SIZE_Y) {
                        if (chunk.getBlock(nx, ny, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, ny, nz, BlockType.LEAVES)
                        }
                    }
                }
            }
        }
    }

    private fun placeAlpinePine(chunk: Chunk, lx: Int, baseY: Int, lz: Int, wx: Int, wz: Int) {
        val trunkH = 7 + (noise.random01(wx, baseY, wz, 444L) * 2).toInt()
        for (dy in 0 until trunkH) {
            if (baseY + dy < Chunk.SIZE_Y - 2) chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val layers = listOf(2, 2, 1, 1, 0)
        for ((i, rad) in layers.withIndex()) {
            val y = baseY + 2 + i
            if (y >= Chunk.SIZE_Y - 1) break
            for (dx in -rad..rad) {
                for (dz in -rad..rad) {
                    if (rad == 2 && abs(dx) == 2 && abs(dz) == 2) continue
                    val nx = lx + dx; val nz = lz + dz
                    if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z) {
                        if (chunk.getBlock(nx, y, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, y, nz, BlockType.LEAVES)
                        }
                    }
                }
            }
        }
    }

    private fun placeAcaciaTree(chunk: Chunk, lx: Int, baseY: Int, lz: Int, wx: Int, wz: Int) {
        val trunkH = 5 + (noise.random01(wx, baseY, wz, 555L) * 2).toInt()
        for (dy in 0 until trunkH) {
            if (baseY + dy < Chunk.SIZE_Y - 2) chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val top = (baseY + trunkH).coerceAtMost(Chunk.SIZE_Y - 2)
        // Flat wide savanna umbrella canopy
        for (dx in -3..3) {
            for (dz in -3..3) {
                if (abs(dx) + abs(dz) > 4) continue
                val nx = lx + dx; val nz = lz + dz
                if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z) {
                    if (chunk.getBlock(nx, top, nz) == BlockType.AIR) {
                        chunk.setBlock(nx, top, nz, BlockType.LEAVES)
                    }
                }
            }
        }
    }

    private fun placeOasisPalm(chunk: Chunk, lx: Int, baseY: Int, lz: Int) {
        for (dy in 0..4) {
            if (baseY + dy < Chunk.SIZE_Y - 2) chunk.setBlock(lx, baseY + dy, lz, BlockType.OAK_WOOD)
        }
        val top = (baseY + 5).coerceAtMost(Chunk.SIZE_Y - 2)
        val fronds = listOf(
            0 to 0, 1 to 0, 2 to 0, -1 to 0, -2 to 0,
            0 to 1, 0 to 2, 0 to -1, 0 to -2,
        )
        for ((dx, dz) in fronds) {
            val nx = lx + dx; val nz = lz + dz
            val ny = if (abs(dx) == 2 || abs(dz) == 2) top - 1 else top
            if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z && ny in 0 until Chunk.SIZE_Y) {
                if (chunk.getBlock(nx, ny, nz) == BlockType.AIR) chunk.setBlock(nx, ny, nz, BlockType.LEAVES)
            }
        }
    }

    /**
     * Expressive curved cherry blossom tree with deep plum bark and lush layered pink canopy.
     */
    private fun placeCherryTree(chunk: Chunk, lx: Int, baseY: Int, lz: Int, wx: Int, wz: Int) {
        val trunkH = 5 + (noise.random01(wx, baseY, wz, 777L) * 2).toInt()
        val leanDir = if ((wx + wz) % 2 == 0) 1 else -1
        for (dy in 0 until trunkH) {
            val ox = if (dy >= trunkH - 2 && lx + leanDir in 2..13) lx + leanDir else lx
            if (baseY + dy < Chunk.SIZE_Y - 3) {
                chunk.setBlock(ox, baseY + dy, lz, BlockType.CHERRY_WOOD)
            }
        }
        val topX = (lx + leanDir).coerceIn(2, 13)
        val topY = (baseY + trunkH).coerceAtMost(Chunk.SIZE_Y - 3)
        // Lush overhanging blossom canopy
        for (dy in -1..2) {
            val rad = when (dy) {
                -1 -> 2
                0 -> 3
                1 -> 2
                else -> 1
            }
            for (dx in -rad..rad) {
                for (dz in -rad..rad) {
                    if (rad >= 2 && abs(dx) == rad && abs(dz) == rad) continue
                    val nx = topX + dx; val ny = topY + dy; val nz = lz + dz
                    if (nx in 0 until Chunk.SIZE_X && nz in 0 until Chunk.SIZE_Z && ny in 0 until Chunk.SIZE_Y) {
                        if (chunk.getBlock(nx, ny, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, ny, nz, BlockType.CHERRY_LEAVES)
                        }
                    }
                }
            }
        }
        // Scatter a few fallen pink petals beneath the canopy
        for (dx in -2..2) {
            for (dz in -2..2) {
                val nx = lx + dx; val nz = lz + dz
                if (nx in 1..14 && nz in 1..14 && (abs(dx) + abs(dz)) in 1..3 &&
                    chunk.getBlock(nx, baseY, nz) == BlockType.AIR &&
                    chunk.getBlock(nx, baseY - 1, nz) == BlockType.GRASS
                ) {
                    if (noise.random01(wx + dx, baseY, wz + dz, 888L) > 0.55) {
                        chunk.setBlock(nx, baseY, nz, BlockType.PINK_PETALS)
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
        private const val SALT_RARE_ZONE = 3333L
    }
}
