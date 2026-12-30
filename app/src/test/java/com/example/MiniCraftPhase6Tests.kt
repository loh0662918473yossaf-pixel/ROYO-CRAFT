package com.example

import com.example.minicraft.core.BlockType
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldLoadProgress
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.game.WorldPreloader
import com.example.minicraft.graphics.TextureAtlas
import com.example.minicraft.world.Biome
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.DepthStrata
import com.example.minicraft.world.ExplorationTracker
import com.example.minicraft.world.RareZoneType
import com.example.minicraft.world.ResourceCatalog
import com.example.minicraft.world.ResourceRarity
import com.example.minicraft.world.VoxelWorld
import com.example.minicraft.world.WorldGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftPhase6Tests {

    @Test
    fun worldGenerator_producesDeterministicRareZones_andSeamFreeHeights() {
        val seed = 918273L
        val genA = WorldGenerator(seed)
        val genB = WorldGenerator(seed)

        // Scan chunks for rare zones — deterministic across generator instances
        val foundTypes = mutableSetOf<RareZoneType>()
        for (cz in -12..12) {
            for (cx in -12..12) {
                val ra = genA.rareZoneInChunk(cx, cz)
                val rb = genB.rareZoneInChunk(cx, cz)
                assertEquals("Rare zone must be deterministic at ($cx,$cz)", ra, rb)
                if (ra != null) {
                    // Never collide with major structures
                    assertNull("Rare zone must not overlap structure at ($cx,$cz)", genA.structureInChunk(cx, cz))
                    foundTypes.add(ra)
                }
            }
        }
        assertTrue("Expected at least one rare zone type in scan window", foundTypes.isNotEmpty())

        // Verify adjacent chunk edge heights stay continuous (no cliff seam tears from generator)
        for (cz in -2..2) {
            for (cx in -2..2) {
                val wxEdge = (cx + 1) * Chunk.SIZE_X - 1
                val wz = cz * Chunk.SIZE_Z + 8
                val hLeft = genA.sampleHeight(wxEdge, wz, genA.sampleBiome(wxEdge, wz))
                val hRight = genA.sampleHeight(wxEdge + 1, wz, genA.sampleBiome(wxEdge + 1, wz))
                assertTrue(
                    "Height jump across chunk edge at wx=$wxEdge wz=$wz should be smooth (got $hLeft vs $hRight)",
                    abs(hLeft - hRight) <= 10,
                )
            }
        }
    }

    @Test
    fun worldGenerator_macroCellMatchesDirectSampling() {
        val gen = WorldGenerator(202607L)
        for (wx in listOf(-64, -17, 0, 19, 80, 145)) {
            for (wz in listOf(-80, -5, 0, 32, 99)) {
                val cell = gen.sampleMacroCell(wx, wz)
                val b = gen.sampleBiome(wx, wz)
                val h = gen.sampleHeight(wx, wz, b)
                assertEquals(b, cell.biome)
                assertEquals(h, cell.height)
            }
        }
    }

    @Test
    fun worldPreloader_reportsMonotonicStages_andSafeDrySpawn() = runBlocking {
        val meta = WorldSummary(
            id = "test_preload_1",
            name = "ROYO Preload Test",
            seed = 777123L,
            mode = GameMode.SURVIVAL,
            timeOfDay = 0.36f,
            weather = WeatherType.CLEAR,
            playerX = 0.5f,
            playerY = 30f,
            playerZ = 0.5f,
            yaw = 0f,
            pitch = -8f,
            health = 20f,
            hunger = 20f,
            armor = 0f,
            xp = 0,
            level = 1,
            lastPlayed = System.currentTimeMillis(),
            selectedHotbar = 0,
        )
        val updates = mutableListOf<WorldLoadProgress>()
        val bundle = WorldPreloader.preload(
            meta = meta,
            savedData = null,
            renderRadius = 2,
            maxMemoryChunks = 32,
            onProgress = { updates.add(it) },
        )

        assertTrue("Must emit multiple real progress updates", updates.size >= 6)
        assertEquals(1.0f, updates.last().progress, 0.001f)
        assertEquals(6, updates.last().stageIndex)
        assertEquals(25, bundle.preloadedChunks) // (2*2+1)^2 = 25 chunks warmed

        var prev = -1f
        for (u in updates) {
            assertTrue("Progress must be monotonic: $prev -> ${u.progress}", u.progress >= prev)
            assertTrue("ETA must be non-negative", u.etaSeconds >= 0)
            prev = u.progress
        }

        // Verify spawn ground safety (solid dry block below feet, clear headroom)
        val sx = kotlin.math.floor(bundle.spawnX).toInt()
        val sy = kotlin.math.floor(bundle.spawnY).toInt()
        val sz = kotlin.math.floor(bundle.spawnZ).toInt()
        val ground = bundle.world.getBlock(sx, sy - 1, sz)
        val head = bundle.world.getBlock(sx, sy + 1, sz)
        assertTrue("Spawn ground must be solid and dry, got $ground", ground.isSolid && !ground.isLiquid)
        assertFalse("Spawn headroom must be unobstructed, got $head", head.isSolid)
    }

    @Test
    fun explorationTracker_tracksFogOfWar_dedupesDiscoveries_andHidesExactCoords() {
        val tracker = ExplorationTracker()
        val ev1 = tracker.updatePlayerPosition(0, 0, Biome.PLAINS, null, emitBiomeChange = true)
        assertNotNull(ev1)
        assertTrue(tracker.isChunkExplored(0, 0))
        assertTrue(tracker.isChunkExplored(1, -1))
        assertFalse(tracker.isChunkExplored(5, 5))
        assertEquals(9, tracker.exploredChunkCount())

        // Discovering resource emits once then deduplicates
        val firstDiamond = tracker.recordBlockMined(BlockType.DIAMOND_ORE)
        val secondDiamond = tracker.recordBlockMined(BlockType.DIAMOND_ORE)
        assertNotNull(firstDiamond)
        assertNull(secondDiamond)
        assertTrue(tracker.discoveredResources.contains(ItemType.DIAMOND))

        // Rare zone discovery triggers special event
        val rareEv = tracker.updatePlayerPosition(4, 4, Biome.MOUNTAINS, RareZoneType.CRYSTAL_GROVE)
        assertNotNull(rareEv)
        assertTrue(tracker.discoveredRareZones.contains(RareZoneType.CRYSTAL_GROVE))

        // ResourceCatalog rare entries MUST NOT leak exact world coordinates
        val rareEntries = ResourceCatalog.entries.filter { it.rarity == ResourceRarity.RARE || it.rarity == ResourceRarity.EPIC }
        assertTrue(rareEntries.isNotEmpty())
        val coordRegex = Regex("""\bX\s*[:=]\s*-?\d+|\bZ\s*[:=]\s*-?\d+""", RegexOption.IGNORE_CASE)
        for (entry in rareEntries) {
            assertFalse("Entry ${entry.id} arDesc must not leak coordinates", coordRegex.containsMatchIn(entry.arDesc))
            assertFalse("Entry ${entry.id} enDesc must not leak coordinates", coordRegex.containsMatchIn(entry.enDesc))
        }

        // Depth strata classification
        assertEquals(DepthStrata.BEDROCK_CORE, ExplorationTracker.strataForY(4))
        assertEquals(DepthStrata.DEEP_CAVERNS, ExplorationTracker.strataForY(12))
        assertEquals(DepthStrata.UPPER_CAVES, ExplorationTracker.strataForY(28))
        assertEquals(DepthStrata.SURFACE, ExplorationTracker.strataForY(44))
    }

    @Test
    fun chunkMemoryGuard_prunesDistantChunksWhilePreservingDeltas() {
        val world = VoxelWorld(seed = 5555L)
        // Generate a 5x5 grid around origin
        for (cz in -2..2) {
            for (cx in -2..2) {
                world.getOrGenerateChunk(cx, cz)
            }
        }
        assertEquals(25, world.chunks.size)
        // Place a player block in a far chunk (2, 2) -> wx=34, wz=34
        world.setBlock(34, 40, 34, BlockType.GOLD_BLOCK)

        val pruned = world.pruneDistantChunks(playerX = 0f, playerZ = 0f, keepRadius = 1, maxChunks = 12)
        assertTrue("Should have pruned distant chunks", pruned > 0)
        assertTrue("Chunk count must respect cap", world.chunks.size <= 12)

        // Reload far chunk and verify delta edit is completely intact!
        assertEquals(BlockType.GOLD_BLOCK, world.getBlockOrGenerate(34, 40, 34))
    }

    @Test
    fun textureAtlasV6_preservesDimensionsAndValidTileUvs() {
        val bmp = TextureAtlas.generateAtlasBitmap()
        assertEquals(1024, bmp.width)
        assertEquals(1024, bmp.height)
        for (block in BlockType.entries) {
            if (block == BlockType.AIR) continue
            for (tile in listOf(block.topTile, block.sideTile, block.bottomTile)) {
                val uv = TextureAtlas.uvBounds(tile)
                assertTrue("UV u0 valid for $block", uv[0] in 0f..1f)
                assertTrue("UV v0 valid for $block", uv[1] in 0f..1f)
                assertTrue("UV u1 valid for $block", uv[2] in 0f..1f && uv[2] > uv[0])
                assertTrue("UV v1 valid for $block", uv[3] in 0f..1f && uv[3] > uv[1])
            }
        }
        bmp.recycle()
    }
}
