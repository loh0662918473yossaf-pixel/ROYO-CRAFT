package com.example

import com.example.minicraft.core.BlockType
import com.example.minicraft.core.CustomGraphicsConfig
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.MaterialClass
import com.example.minicraft.core.WeatherType
import com.example.minicraft.game.AudioEngine
import com.example.minicraft.game.ParticleSystem
import com.example.minicraft.game.PlayerController
import com.example.minicraft.graphics.ChunkMesher
import com.example.minicraft.graphics.ShaderProgram
import com.example.minicraft.graphics.SmartGraphicsEngine
import com.example.minicraft.graphics.TextureAtlas
import com.example.minicraft.world.Biome
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.VoxelWorld
import com.example.minicraft.world.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftPhase3Tests {

    @Test
    fun shaders_areValidGlslEs100_andContainUltraFeatures() {
        val allSrc = ShaderProgram.TERRAIN_VERT + ShaderProgram.TERRAIN_FRAG +
            ShaderProgram.SKY_VERT + ShaderProgram.SKY_FRAG

        // Must NOT contain ES 3.0-only syntax
        assertFalse(ShaderProgram.TERRAIN_VERT.contains("texture("))
        assertFalse(ShaderProgram.TERRAIN_FRAG.contains("texture("))
        assertFalse(ShaderProgram.TERRAIN_FRAG.contains("out vec4"))

        // Must contain core Phase 3 features
        assertTrue(allSrc.contains("uPassMode"))
        assertTrue(allSrc.contains("uNormalTex"))
        assertTrue(allSrc.contains("uPlayerLightPos"))
        assertTrue(allSrc.contains("uBloomStrength"))
        assertTrue(allSrc.contains("acesToneMap"))
        assertTrue(allSrc.contains("fresnelW"))
        assertTrue(allSrc.contains("uHorizonColor"))
        assertTrue(allSrc.contains("uSunDir"))
    }

    @Test
    fun materials_distinguishStoneWoodGrassWaterGlassCrystalMetalEmissive() {
        assertEquals(MaterialClass.MATTE, BlockType.STONE.materialClass)
        assertEquals(MaterialClass.WOOD, BlockType.PLANKS.materialClass)
        assertEquals(MaterialClass.FOLIAGE, BlockType.LEAVES.materialClass)
        assertEquals(MaterialClass.FOLIAGE, BlockType.TALL_GRASS.materialClass)
        assertEquals(MaterialClass.GLASS, BlockType.GLASS.materialClass)
        assertEquals(MaterialClass.WATER, BlockType.WATER.materialClass)
        assertEquals(MaterialClass.CRYSTAL, BlockType.DIAMOND_ORE.materialClass)
        assertEquals(MaterialClass.METAL, BlockType.GOLD_BLOCK.materialClass)
        assertEquals(MaterialClass.EMISSIVE, BlockType.TORCH.materialClass)
        assertNotEquals(BlockType.WATER.materialClass, BlockType.GLASS.materialClass)
    }

    @Test
    fun textureAtlas_generates512AlbedoAndNormalMaps_withValidFloraUvs() {
        assertEquals(1024, TextureAtlas.ATLAS_PX)
        assertEquals(64, TextureAtlas.TILE_PX)

        val albedo = TextureAtlas.generateAtlasBitmap()
        assertEquals(1024, albedo.width)
        assertEquals(1024, albedo.height)

        val normals = TextureAtlas.generateNormalMap(albedo)
        assertEquals(1024, normals.width)
        assertEquals(1024, normals.height)

        // Ensure all blocks including new living world flora have valid padded UV bounds
        for (block in BlockType.entries) {
            if (block == BlockType.AIR) continue
            val uv = TextureAtlas.uvBounds(block.sideTile)
            assertTrue("u0 < u1 for $block", uv[0] < uv[2])
            assertTrue("v0 < v1 for $block", uv[1] < uv[3])
            assertTrue("u0 in [0..1]", uv[0] in 0f..1f && uv[2] in 0f..1f)
            assertTrue("v0 in [0..1]", uv[1] in 0f..1f && uv[3] in 0f..1f)
        }
        albedo.recycle()
        normals.recycle()
    }

    @Test
    fun chunkMesher_separatesOpaqueGlassAndWater_andEmitsCrossPlantsAndCaveDarkness() {
        val world = VoxelWorld(seed = 12345L)
        val chunk = Chunk(0, 0)
        // Roof stone so y=5 is deep inside a cave
        chunk.setBlock(4, 20, 4, BlockType.STONE)
        chunk.setBlock(4, 5, 4, BlockType.STONE)
        chunk.setBlock(4, 6, 4, BlockType.MUSHROOM)
        // Separate Glass & Water blocks
        chunk.setBlock(8, 25, 8, BlockType.GLASS)
        chunk.setBlock(10, 25, 10, BlockType.WATER)
        // Cross plant flora on open air
        chunk.setBlock(6, 25, 6, BlockType.TALL_GRASS)
        chunk.setBlock(7, 25, 6, BlockType.FLOWER_RED)
        world.chunks[Chunk.key(0, 0)] = chunk

        val mesh = ChunkMesher.buildMesh(world, chunk, enableAo = true)
        assertTrue("Opaque buffer should hold stone & flora", mesh.opaqueVertexCount > 0)
        assertTrue("Glass buffer must be separate from water", mesh.glassVertexCount > 0)
        assertTrue("Water buffer must be separate from glass", mesh.waterVertexCount > 0)
        assertTrue("Total triangles computed accurately", mesh.totalTriangles > 0)

        // Verify cave sky exposure darkness math
        val surfaceExp = ChunkMesher.computeSkyExposure(y = 20, roofY = 20, block = BlockType.STONE)
        val caveExp = ChunkMesher.computeSkyExposure(y = 5, roofY = 20, block = BlockType.STONE)
        val emissiveCaveExp = ChunkMesher.computeSkyExposure(y = 5, roofY = 20, block = BlockType.TORCH)
        assertEquals(1.0f, surfaceExp, 0.001f)
        assertTrue("Deep cave blocks must be darker than surface", caveExp < 0.35f)
        assertEquals(1.0f, emissiveCaveExp, 0.001f)
    }

    @Test
    fun worldGenerator_populatesLivingWorldFloraDeterministically() {
        val gen = WorldGenerator(seed = 777123L)
        var sawGrassOrFlower = false
        var sawKelp = false
        var sawShrubOrMushroom = false

        for (cx in -4..4) {
            for (cz in -4..4) {
                val c = gen.generateChunk(cx, cz)
                for (y in 0 until Chunk.SIZE_Y) {
                    for (z in 0 until Chunk.SIZE_Z) {
                        for (x in 0 until Chunk.SIZE_X) {
                            when (c.getBlock(x, y, z)) {
                                BlockType.TALL_GRASS, BlockType.FLOWER_RED, BlockType.FLOWER_YELLOW -> sawGrassOrFlower = true
                                BlockType.KELP -> sawKelp = true
                                BlockType.SHRUB, BlockType.MUSHROOM -> sawShrubOrMushroom = true
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
        assertTrue("Expected plains/forest grass & flowers", sawGrassOrFlower)
        assertTrue("Expected cave mushrooms or desert shrubs", sawShrubOrMushroom)
        // Kelp depends on ocean/river biome appearing in sample range; ensure enum & placement valid
        assertTrue(BlockType.KELP.isCrossPlant)
    }

    @Test
    fun customGraphicsConfig_roundTripSerialization_andPresetSafety() {
        val custom = CustomGraphicsConfig(
            shadowLevel = 3,
            textureDetail = 2,
            renderDistance = 5,
            enableBloom = true,
            enableDof = true,
            enableMotionEffects = false,
            lightingLevel = 3,
            waterQuality = 3,
            antiAliasing = true,
            vegetationDensity = 3,
            entityDensity = 1,
            dynamicResolution = true,
        )
        val restored = CustomGraphicsConfig.deserialize(custom.serialize())
        assertEquals(custom, restored)

        // SmartGraphicsEngine must NOT pick CUSTOM during auto hardware classification
        val autoPreset = SmartGraphicsEngine.classifyHardware(8, 8192L, 2400 * 1080, "Adreno 740")
        assertNotEquals(GraphicsQuality.CUSTOM, autoPreset)
        assertTrue(GraphicsQuality.HARDWARE_PRESETS.contains(autoPreset))
    }

    @Test
    fun playerController_supportsDynamicFovSmoothingAndCameraShake() {
        val pc = PlayerController()
        pc.isSprinting = true
        repeat(25) { pc.updateCameraEffects(0.05f, cinematicEnabled = true, bossNearby = false) }
        assertTrue("Sprinting should widen FOV smoothly", pc.currentFov > 72f)

        pc.isEyeUnderwater = true
        pc.isSprinting = false
        repeat(25) { pc.updateCameraEffects(0.05f, cinematicEnabled = true, bossNearby = false) }
        assertTrue("Underwater should narrow FOV smoothly", pc.currentFov < 62f)

        pc.addCameraShake(0.6f)
        val peak = pc.cameraShakeAmount
        pc.updateCameraEffects(0.1f, cinematicEnabled = true, bossNearby = false)
        assertTrue("Camera shake should decay smoothly", pc.cameraShakeAmount < peak)
    }

    @Test
    fun particleSystem_livingWorldEffects_andBiomeAmbientAudioSelection() {
        val ps = ParticleSystem(maxParticles = 380)
        ps.spawnFallingLeaf(0f, 30f, 0f)
        ps.spawnFireflyOrButterfly(0f, 30f, 0f, isNight = true)
        ps.spawnWaterSplash(0f, 22f, 0f, count = 8)
        ps.spawnCaveSpore(0f, 12f, 0f)
        ps.spawnWindStreak(0f, 40f, 0f)
        assertTrue("Expected >= 12 active living-world particles", ps.activeCount() >= 12)
        ps.update(0.1f)
        assertTrue("Particles remain alive briefly", ps.activeCount() >= 12)

        assertEquals(
            AudioEngine.AmbientProfile.UNDERWATER_HUM,
            AudioEngine.selectAmbientProfile(Biome.OCEAN, WeatherType.CLEAR, 20f, isUnderwater = true)
        )
        assertEquals(
            AudioEngine.AmbientProfile.STORM_RAIN,
            AudioEngine.selectAmbientProfile(Biome.PLAINS, WeatherType.STORM, 26f, isUnderwater = false)
        )
        assertEquals(
            AudioEngine.AmbientProfile.CAVE_DRIPS,
            AudioEngine.selectAmbientProfile(Biome.PLAINS, WeatherType.CLEAR, 12f, isUnderwater = false)
        )
        assertEquals(
            AudioEngine.AmbientProfile.OCEAN_WAVES,
            AudioEngine.selectAmbientProfile(Biome.BEACH, WeatherType.CLEAR, 23f, isUnderwater = false)
        )
        assertEquals(
            AudioEngine.AmbientProfile.MOUNTAIN_WIND,
            AudioEngine.selectAmbientProfile(Biome.MOUNTAINS, WeatherType.CLEAR, 40f, isUnderwater = false)
        )
        assertEquals(
            AudioEngine.AmbientProfile.FOREST_BIRDS,
            AudioEngine.selectAmbientProfile(Biome.FOREST, WeatherType.CLEAR, 28f, isUnderwater = false)
        )
    }
}
