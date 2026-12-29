package com.example

import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.GameDatabase
import com.example.minicraft.data.SettingsEntity
import com.example.minicraft.game.GameEngine
import com.example.minicraft.graphics.ShaderProgram
import com.example.minicraft.graphics.VoxelModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftPhase4Tests {

    @Test
    fun shaders_v4_remainValidGlslEs100_andContainMultiLightGodRaysAndTint() {
        val terrainFrag = ShaderProgram.TERRAIN_FRAG
        val skyFrag = ShaderProgram.SKY_FRAG
        val solidFrag = ShaderProgram.SOLID_FRAG

        // Strictly GLSL ES 1.00
        assertFalse(terrainFrag.contains("texture("))
        assertFalse(terrainFrag.contains("out vec4"))
        assertFalse(skyFrag.contains("out vec4"))
        assertFalse(solidFrag.contains("out vec4"))

        // Multi-source lights + GI wrap + exposure + rim scatter
        assertTrue(terrainFrag.contains("uWorldLightPos[4]"))
        assertTrue(terrainFrag.contains("uWorldLightColor[4]"))
        assertTrue(terrainFrag.contains("uWorldLightRadius[4]"))
        assertTrue(terrainFrag.contains("uExposure"))
        assertTrue(terrainFrag.contains("wrapDiff"))
        assertTrue(terrainFrag.contains("rimScatter"))

        // Volumetric sky dome God Rays + Moon halo
        assertTrue(skyFrag.contains("uTime"))
        assertTrue(skyFrag.contains("godRays"))
        assertTrue(skyFrag.contains("moonDisc"))

        // Lighting-reactive solid shader for entities, characters & shadows
        assertTrue(solidFrag.contains("uLightTint"))
    }

    @Test
    fun worldLightScanner_findsUpToFourNearestGlowingBlocks() {
        val engine = GameEngine(context = null)
        val px = kotlin.math.floor(engine.player.x).toInt()
        val py = kotlin.math.floor(engine.player.y).toInt()
        val pz = kotlin.math.floor(engine.player.z).toInt()

        engine.world.setBlock(px + 2, py, pz, BlockType.TORCH)
        engine.world.setBlock(px - 2, py, pz, BlockType.LAVA)
        engine.world.setBlock(px, py, pz + 3, BlockType.ENCHANT_TABLE)
        engine.world.setBlock(px, py, pz - 3, BlockType.BOSS_ALTAR)
        engine.world.setBlock(px + 4, py, pz + 4, BlockType.MUSHROOM)

        engine.scanNearbyWorldLights()

        assertEquals(4, engine.worldLightCount)
        for (i in 0 until 4) {
            assertTrue("Light radius $i must be positive", engine.worldLightRad[i] > 5f)
        }
    }

    @Test
    fun voxelModels_traitsAndBlinking_areDeterministicAndBounded() {
        val a1 = VoxelModels.variantFactor(101, 3)
        val a2 = VoxelModels.variantFactor(101, 3)
        val b = VoxelModels.variantFactor(202, 3)

        assertEquals(a1, a2, 0.0001f)
        assertTrue(a1 in 0f..1f)
        assertTrue(b in 0f..1f)
        assertTrue("Different entity IDs should vary", a1 != b)

        var sawBlink = false
        var sawOpen = false
        var t = 0f
        while (t < 8f) {
            if (VoxelModels.isBlinking(t, 42)) sawBlink = true else sawOpen = true
            t += 0.08f
        }
        assertTrue("Entity should blink periodically", sawBlink && sawOpen)
    }

    @Test
    fun gameEngine_worldIntroCinematic_startsTicksAndSkipsCleanly() {
        val engine = GameEngine(context = null)
        val meta = WorldSummary(
            id = "v4_test",
            name = "V4 Test",
            seed = 77777L,
            mode = GameMode.SURVIVAL,
            timeOfDay = 0.4f,
            weather = WeatherType.CLEAR,
            playerX = 0.5f,
            playerY = 30f,
            playerZ = 0.5f,
            yaw = 0f,
            pitch = -6f,
            health = 20f,
            hunger = 20f,
            armor = 0f,
            xp = 0,
            level = 1,
            lastPlayed = System.currentTimeMillis(),
            selectedHotbar = 0,
        )

        engine.updateSettings(GameSettings(worldIntroCinematic = true))
        engine.startNewWorld(meta)
        assertTrue(engine.worldIntroActive)
        assertTrue(engine.worldIntroProgress < 0.05f)

        engine.tick(dt = 0.5f, fps = 60, frameTimeMs = 16.6f)
        assertTrue(engine.worldIntroActive)
        assertTrue(engine.worldIntroProgress > 0.08f)

        engine.skipWorldIntro()
        assertFalse(engine.worldIntroActive)
        assertEquals(1f, engine.worldIntroProgress, 0.001f)

        // When disabled, intro does not activate
        engine.updateSettings(GameSettings(worldIntroCinematic = false))
        engine.startNewWorld(meta)
        assertFalse(engine.worldIntroActive)
    }

    @Test
    fun databaseMigration3To4_andDefaults_includeWorldIntroCinematic() {
        assertEquals(3, GameDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, GameDatabase.MIGRATION_3_4.endVersion)
        val entity = SettingsEntity(
            language = "AR",
            graphicsQuality = "MEDIUM",
            renderDistance = 3,
            sensitivity = 0.22f,
            soundEnabled = true,
            musicEnabled = true,
            soundVolume = 0.8f,
            musicVolume = 0.5f,
            showFps = true,
            invertY = false,
            hudScale = 1.0f,
            cameraMode = "FIRST_PERSON",
        )
        assertTrue(entity.worldIntroCinematic)
        assertTrue(GameSettings().worldIntroCinematic)
    }

    @Test
    fun localization_v4AboutBody_isHonestAboutOpenGlEs2() {
        val ar = Strings.aboutBody(AppLanguage.AR)
        val en = Strings.aboutBody(AppLanguage.EN)
        assertTrue(ar.contains("OpenGL ES 2.0"))
        assertTrue(en.contains("OpenGL ES 2.0"))
        assertTrue(en.contains("GLSL ES 1.00"))
        assertTrue(ar.contains("ROYO CRAFT"))
        assertTrue(en.contains("ROYO CRAFT"))
        assertFalse(en.contains("WebGPU"))
        assertFalse(en.contains("Ray Tracing"))
        assertTrue(Strings.skipIntro(AppLanguage.AR).isNotBlank())
        assertTrue(Strings.skipIntro(AppLanguage.EN).isNotBlank())
    }
}
