package com.example

import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.Strings
import com.example.minicraft.game.ParticleSystem
import com.example.minicraft.graphics.ShaderProgramEs30
import com.example.minicraft.graphics.TextureAtlas
import com.example.minicraft.world.Biome
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.StructureType
import com.example.minicraft.world.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MiniCraftPhase7Tests {

    @Test
    fun v7BlocksAndItems_haveUniqueIdsAndValidAtlasUvs() {
        val v7Blocks = listOf(
            BlockType.CHERRY_WOOD,
            BlockType.CHERRY_LEAVES,
            BlockType.PINK_PETALS,
            BlockType.PORTAL_BLOCK,
            BlockType.CASTLE_STONE,
            BlockType.CASTLE_ROOF,
        )
        assertEquals(6, v7Blocks.map { it.id }.toSet().size)
        assertTrue(BlockType.PORTAL_BLOCK.emitsLight)
        assertTrue(BlockType.PORTAL_BLOCK.isTransparent)
        assertTrue(BlockType.PINK_PETALS.isCrossPlant)
        for (b in v7Blocks) {
            assertEquals(b, BlockType.fromId(b.id))
            val uv = TextureAtlas.uvBounds(b.sideTile)
            assertTrue(uv[0] in 0f..1f && uv[2] in 0f..1f && uv[2] > uv[0])
            assertTrue(uv[1] in 0f..1f && uv[3] in 0f..1f && uv[3] > uv[1])
        }
        assertNotNull(ItemType.CHERRY_WOOD)
        assertNotNull(ItemType.CASTLE_STONE)
        assertNotNull(ItemType.PORTAL_BLOCK)
    }

    @Test
    fun worldGenerator_producesCherryGroveCastleAndPortalNearSpawn() {
        val gen = WorldGenerator(seed = 2026L)
        assertEquals(Biome.PLAINS, gen.sampleBiome(0, 0))
        assertEquals(Biome.CHERRY_GROVE, gen.sampleBiome(-24, -20))
        assertEquals(StructureType.CASTLE, gen.structureInChunk(2, -1))
        assertEquals(StructureType.PORTAL_SHRINE, gen.structureInChunk(0, 2))

        val castleChunk = gen.generateChunk(2, -1)
        var hasCastleStone = false
        var hasCastleRoof = false
        for (y in 0 until Chunk.SIZE_Y) {
            for (z in 0 until Chunk.SIZE_Z) {
                for (x in 0 until Chunk.SIZE_X) {
                    val blk = castleChunk.getBlock(x, y, z)
                    if (blk == BlockType.CASTLE_STONE) hasCastleStone = true
                    if (blk == BlockType.CASTLE_ROOF) hasCastleRoof = true
                }
            }
        }
        assertTrue("Castle chunk must contain CASTLE_STONE", hasCastleStone)
        assertTrue("Castle chunk must contain CASTLE_ROOF", hasCastleRoof)

        val portalChunk = gen.generateChunk(0, 2)
        var hasPortal = false
        var hasObsidian = false
        var hasWater = false
        for (y in 0 until Chunk.SIZE_Y) {
            for (z in 0 until Chunk.SIZE_Z) {
                for (x in 0 until Chunk.SIZE_X) {
                    val blk = portalChunk.getBlock(x, y, z)
                    if (blk == BlockType.PORTAL_BLOCK) hasPortal = true
                    if (blk == BlockType.OBSIDIAN) hasObsidian = true
                    if (blk == BlockType.WATER) hasWater = true
                }
            }
        }
        assertTrue("Portal shrine must contain glowing PORTAL_BLOCK", hasPortal)
        assertTrue("Portal shrine must contain OBSIDIAN frame", hasObsidian)
        assertTrue("Portal shrine must sit beside reflective WATER basin", hasWater)
    }

    @Test
    fun cherryGroveChunk_generatesCherryTreesOrPinkPetals() {
        val gen = WorldGenerator(seed = 2026L)
        val grove = gen.generateChunk(-2, -1)
        var hasCherryWood = false
        var hasCherryLeaves = false
        var hasPetals = false
        for (y in 0 until Chunk.SIZE_Y) {
            for (z in 0 until Chunk.SIZE_Z) {
                for (x in 0 until Chunk.SIZE_X) {
                    when (grove.getBlock(x, y, z)) {
                        BlockType.CHERRY_WOOD -> hasCherryWood = true
                        BlockType.CHERRY_LEAVES -> hasCherryLeaves = true
                        BlockType.PINK_PETALS -> hasPetals = true
                        else -> Unit
                    }
                }
            }
        }
        assertTrue("Cherry Grove should generate cherry trunks or petals", hasCherryWood || hasCherryLeaves || hasPetals)
    }

    @Test
    fun particleSystem_spawnCherryPetal_activatesPinkDriftingParticle() {
        val ps = ParticleSystem(maxParticles = 32)
        ps.spawnCherryPetal(10f, 30f, 10f)
        assertEquals(1, ps.activeCount())
        assertEquals(5.toByte(), ps.kind[0])
        assertTrue(ps.r[0] > 0.9f && ps.b[0] > 0.7f)
        val startY = ps.y[0]
        ps.update(0.5f)
        assertTrue("Petal should drift downward smoothly", ps.y[0] < startY)
    }

    @Test
    fun es30Shaders_includeWaterReflectionsPortalSwirlAndBloom() {
        assertTrue(ShaderProgramEs30.TERRAIN_FRAG.contains("reflect(-V, N)"))
        assertTrue(ShaderProgramEs30.TERRAIN_FRAG.contains("sunGlint"))
        assertTrue(ShaderProgramEs30.TERRAIN_FRAG.contains("vEmissive > 0.96"))
        assertTrue(ShaderProgramEs30.TERRAIN_FRAG.contains("uWorldLightColor[ri]"))
        assertTrue(ShaderProgramEs30.POST_FRAG.contains("acesToneMap"))
        assertTrue(Strings.aboutBody(AppLanguage.AR).contains("7.0.0"))
        assertTrue(Strings.aboutBody(AppLanguage.EN).contains("OpenGL ES 3.0"))
    }
}
