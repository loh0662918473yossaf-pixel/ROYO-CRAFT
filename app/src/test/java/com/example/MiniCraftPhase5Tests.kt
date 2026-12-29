package com.example

import com.example.minicraft.graphics.ShaderProgram
import com.example.minicraft.graphics.ShaderProgramEs30
import com.example.minicraft.graphics.ShadowMapPass
import com.example.minicraft.graphics.SmartGraphicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftPhase5Tests {

    @Test
    fun es30Shaders_strictlyUseGlslEs300Syntax_andContainPbrShadowsAndPostFx() {
        val allEs30 = listOf(
            "SHADOW_VERT" to ShaderProgramEs30.SHADOW_VERT,
            "SHADOW_FRAG" to ShaderProgramEs30.SHADOW_FRAG,
            "TERRAIN_VERT" to ShaderProgramEs30.TERRAIN_VERT,
            "TERRAIN_FRAG" to ShaderProgramEs30.TERRAIN_FRAG,
            "SKY_VERT" to ShaderProgramEs30.SKY_VERT,
            "SKY_FRAG" to ShaderProgramEs30.SKY_FRAG,
            "SOLID_VERT" to ShaderProgramEs30.SOLID_VERT,
            "SOLID_FRAG" to ShaderProgramEs30.SOLID_FRAG,
            "POST_VERT" to ShaderProgramEs30.POST_VERT,
            "POST_FRAG" to ShaderProgramEs30.POST_FRAG,
        )

        for ((name, src) in allEs30) {
            assertTrue("$name must start with #version 300 es", src.startsWith("#version 300 es"))
            assertFalse("$name must not contain ES 1.00 attribute keyword", src.contains("attribute "))
            assertFalse("$name must not contain ES 1.00 varying keyword", src.contains("varying "))
            assertFalse("$name must not contain ES 1.00 texture2D(", src.contains("texture2D("))
            assertFalse("$name must not contain ES 1.00 gl_FragColor", src.contains("gl_FragColor"))
        }

        // PBR BRDF + dFdx/dFdy relief + 3x3 PCF dynamic shadow map
        val tf = ShaderProgramEs30.TERRAIN_FRAG
        assertTrue(tf.contains("distributionGGX"))
        assertTrue(tf.contains("geometrySmith"))
        assertTrue(tf.contains("fresnelSchlick"))
        assertTrue(tf.contains("sampleShadowPCF"))
        assertTrue(tf.contains("uShadowMap"))
        assertTrue(tf.contains("dFdx(vWorldPos)"))
        assertTrue(tf.contains("uWorldLightPos[4]"))

        // Post-processing: Bloom + radial God Rays + FXAA + ACES tone map
        val pf = ShaderProgramEs30.POST_FRAG
        assertTrue(pf.contains("uSceneTex"))
        assertTrue(pf.contains("uBloomStrength"))
        assertTrue(pf.contains("uSunScreenPos"))
        assertTrue(pf.contains("uEnableFxaa"))
        assertTrue(pf.contains("acesToneMap"))
    }

    @Test
    fun legacyEs20FallbackShaders_remainPreservedAndValid() {
        assertFalse(ShaderProgram.TERRAIN_FRAG.contains("#version 300 es"))
        assertTrue(ShaderProgram.TERRAIN_FRAG.contains("texture2D("))
        assertTrue(ShaderProgram.TERRAIN_FRAG.contains("gl_FragColor"))
        assertTrue(ShaderProgram.SOLID_FRAG.contains("uLightTint"))
    }

    @Test
    fun shadowMapPass_computesFiniteTexelSnappedLightMatrix() {
        val pass = ShadowMapPass()
        pass.updateLightMatrix(playerX = 12.01f, playerY = 30.0f, playerZ = -8.02f, sunDirX = 0.45f, sunDirY = 0.82f, sunDirZ = -0.35f, halfExtent = 32f)
        for (v in pass.lightViewProjMatrix) {
            assertTrue("Matrix value must be finite", v.isFinite())
        }
        val firstCopy = pass.lightViewProjMatrix.copyOf()
        // Same position should be deterministic
        pass.updateLightMatrix(playerX = 12.01f, playerY = 30.0f, playerZ = -8.02f, sunDirX = 0.45f, sunDirY = 0.82f, sunDirZ = -0.35f, halfExtent = 32f)
        for (i in 0 until 16) {
            assertEquals(firstCopy[i], pass.lightViewProjMatrix[i], 0.0001f)
        }
    }

    @Test
    fun smartGraphicsTelemetry_tracksV5BackendShadowAndVboStats() {
        val sge = SmartGraphicsEngine(context = null)
        sge.updateRenderStats(
            drawCalls = 42,
            visibleChunks = 16,
            totalTriangles = 18500,
            worldLightsCount = 3,
            graphicsBackend = "GLES 3.0 PBR+Shadows+PostFX",
            shadowMapSize = 1024,
            vboChunks = 25,
        )
        val p = sge.profile
        assertEquals("GLES 3.0 PBR+Shadows+PostFX", p.graphicsBackend)
        assertEquals(1024, p.shadowMapSize)
        assertEquals(25, p.vboChunks)
        assertEquals(3, p.worldLightsCount)
        assertEquals(42, p.drawCalls)
    }

    @Test
    fun engineEvaluationReport_documentsAllCandidateEnginesHonestly() {
        val reportFile = File("ENGINE_EVALUATION_V5.md").let {
            if (it.exists()) it else File("../ENGINE_EVALUATION_V5.md")
        }
        assertTrue("ENGINE_EVALUATION_V5.md must exist", reportFile.exists())
        val content = reportFile.readText()
        for (name in listOf("Three.js", "Babylon.js", "PlayCanvas", "Godot", "Unity", "Unreal", "WebGL 2.0", "WebGPU", "OpenGL ES 3.0")) {
            assertTrue("Evaluation must cover $name", content.contains(name))
        }
    }
}
