package com.example.minicraft.graphics

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import com.example.minicraft.core.CameraMode
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ScreenRoute
import com.example.minicraft.core.WeatherType
import com.example.minicraft.game.GameEngine
import com.example.minicraft.world.Chunk
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * ROYO CRAFT ™ V5 — Dual-Backend Native Graphics Renderer.
 *
 * Primary Backend: OpenGL ES 3.0 / GLSL ES 3.00
 *   - Persistent GPU VRAM VBOs (ChunkGpuBuffers)
 *   - Offscreen Sun-Frustum Depth Shadow Map (1024² / 2048²) with 3x3 PCF soft shadows
 *   - Cook-Torrance GGX PBR BRDF + dFdx/dFdy screen-space normal relief
 *   - Multi-source dynamic lights (4 world lights + held torch) + hemisphere GI bounce
 *   - Offscreen Fullscreen Post-Processing FBO (Bloom, radial God Rays, FXAA, ACES, Vignette)
 *
 * Preserved Legacy Fallback: OpenGL ES 2.0 / GLSL ES 1.00 (ShaderProgram)
 *   - Activates automatically if ES 3.0 context/shaders are unavailable on older GPUs.
 */
class MiniCraftRenderer(
    private val engine: GameEngine,
    private val preferEs30: Boolean = true,
) : GLSurfaceView.Renderer {

    // Active shaders (either ES 3.0 primary or ES 2.0 fallback)
    private lateinit var terrainShader: ShaderProgram
    private lateinit var solidShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private var shadowShader: ShaderProgram? = null
    private var postShader: ShaderProgram? = null

    private var isEs30Active: Boolean = false
    private val shadowMap = ShadowMapPass()
    private val postProcess = PostProcessPipeline()

    private var atlasTexId = 0
    private var normalTexId = 0
    private var surfaceWidth = 1280
    private var surfaceHeight = 720

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val skyVpMatrix = FloatArray(16)
    private val skyViewNoTrans = FloatArray(16)
    private val frustumPlanes = Array(6) { FloatArray(4) }
    private val sunClipPos = FloatArray(4)
    private val sunWorldVec = FloatArray(4)
    private var surfaceAspect = 16f / 9f
    private var lastAppliedFov = 68f

    // Persistent GPU VRAM VBO cache (shared by both ES 3.0 and ES 2.0 paths!)
    private val chunkVbos = ConcurrentHashMap<Long, ChunkGpuBuffers>()

    private var lastFrameNs = System.nanoTime()
    private var animTime = 0f
    private var fpsTimer = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var lastFrameMs = 16.6f
    private var glRendererName = "OpenGL ES 2.0"

    private val skyDomeBuf: FloatBuffer
    private val skyDomeVertexCount: Int

    private val maxBatchedParticles = 380
    private val particleFloatsPerVert = 7
    private val particleArr = FloatArray(maxBatchedParticles * 6 * particleFloatsPerVert)
    private val particleBuf: FloatBuffer = ByteBuffer
        .allocateDirect(particleArr.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private val crackPosBuf: FloatBuffer = buildUnitCubeTexturedBuffer()
    private val crackUvArr = FloatArray(36 * 2)
    private val crackUvBuf: FloatBuffer = ByteBuffer.allocateDirect(36 * 2 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val crackMat = FloatArray(16)
    private val crackMvp = FloatArray(16)
    private val remoteTunicColor = floatArrayOf(0.95f, 0.56f, 0.16f)

    private val stars: FloatArray = FloatArray(140 * 3).also { arr ->
        val r = java.util.Random(404)
        for (i in 0 until 140) {
            val theta = r.nextFloat() * 2f * PI.toFloat()
            val phi = r.nextFloat() * (PI.toFloat() * 0.45f) + 0.08f
            val rad = 110f
            arr[i * 3] = rad * cos(phi) * cos(theta)
            arr[i * 3 + 1] = rad * sin(phi)
            arr[i * 3 + 2] = rad * cos(phi) * sin(theta)
        }
    }

    init {
        val dome = buildSkyDomeMesh(rings = 10, sectors = 20)
        skyDomeBuf = dome.first
        skyDomeVertexCount = dome.second
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val glVersion = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
        glRendererName = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty().ifBlank { "OpenGL ES" }

        // Attempt V5 OpenGL ES 3.0 PBR + Shadows + Post-Processing backend first
        val runtimeHasEs30 = preferEs30 && glVersion.contains("OpenGL ES 3", ignoreCase = true)
        isEs30Active = false
        if (runtimeHasEs30) {
            val sh = ShaderProgram(ShaderProgramEs30.SHADOW_VERT, ShaderProgramEs30.SHADOW_FRAG, "ShadowES30")
            val ter = ShaderProgram(ShaderProgramEs30.TERRAIN_VERT, ShaderProgramEs30.TERRAIN_FRAG, "TerrainES30")
            val sky = ShaderProgram(ShaderProgramEs30.SKY_VERT, ShaderProgramEs30.SKY_FRAG, "SkyES30")
            val sol = ShaderProgram(ShaderProgramEs30.SOLID_VERT, ShaderProgramEs30.SOLID_FRAG, "SolidES30")
            val post = ShaderProgram(ShaderProgramEs30.POST_VERT, ShaderProgramEs30.POST_FRAG, "PostES30")
            if (sh.compileError == null && ter.compileError == null && sky.compileError == null &&
                sol.compileError == null && post.compileError == null
            ) {
                shadowShader = sh
                terrainShader = ter
                skyShader = sky
                solidShader = sol
                postShader = post
                isEs30Active = true
                Log.i("RoyoGL", "V5 OpenGL ES 3.0 PBR+Shadows+PostFX active on $glRendererName")
            } else {
                sh.release(); ter.release(); sky.release(); sol.release(); post.release()
                Log.w("RoyoGL", "ES 3.0 shader link failed; falling back to ES 2.0 backend.")
            }
        }

        // Preserved Legacy ES 2.0 Fallback Backend
        if (!isEs30Active) {
            shadowShader = null
            postShader = null
            terrainShader = ShaderProgram(ShaderProgram.TERRAIN_VERT, ShaderProgram.TERRAIN_FRAG, "TerrainES20")
            solidShader = ShaderProgram(ShaderProgram.SOLID_VERT, ShaderProgram.SOLID_FRAG, "SolidES20")
            skyShader = ShaderProgram(ShaderProgram.SKY_VERT, ShaderProgram.SKY_FRAG, "SkyES20")
        }

        val albedoBmp = TextureAtlas.generateAtlasBitmap()
        val smoothTex = engine.effectiveCustomGraphics().antiAliasing
        atlasTexId = TextureAtlas.uploadAtlasTexture(useSmoothing = smoothTex, albedoSource = albedoBmp)
        normalTexId = TextureAtlas.uploadNormalAtlasTexture(albedoSource = albedoBmp)
        albedoBmp.recycle()

        // Mark all chunks dirty so VBOs rebuild cleanly for the new GL context
        chunkVbos.clear()
        engine.world.chunks.values.forEach { it.isDirty = true }
        shadowMap.release()
        postProcess.release()

        engine.onGlRendererDetected(glRendererName)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        surfaceAspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        lastAppliedFov = engine.player.currentFov.coerceIn(52f, 88f)
        Matrix.perspectiveM(projMatrix, 0, lastAppliedFov, surfaceAspect, 0.12f, 180f)
        if (isEs30Active) {
            postProcess.ensureSize(surfaceWidth, surfaceHeight)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = (now - lastFrameNs) / 1_000_000_000f
        lastFrameNs = now
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        lastFrameMs = (rawDt * 1000f).coerceIn(1f, 200f)
        animTime += dt

        fpsFrames++
        fpsTimer += rawDt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsFrames / fpsTimer).toInt().coerceIn(1, 144)
            fpsFrames = 0
            fpsTimer = 0f
        }

        engine.tick(dt, currentFps, lastFrameMs)

        val world = engine.world
        val settings = engine.settings
        val screen = engine.screenRoute
        val effQuality = engine.effectiveQuality
        val cfg = engine.effectiveCustomGraphics()

        val desiredFov = engine.player.currentFov.coerceIn(54f, 84f)
        if (abs(desiredFov - lastAppliedFov) > 0.15f) {
            lastAppliedFov = desiredFov
            Matrix.perspectiveM(projMatrix, 0, lastAppliedFov, surfaceAspect, 0.12f, 180f)
        }

        // Upload dirty chunks into persistent GPU VRAM VBOs; throttle frame 1 so SurfaceView syncs immediately
        val maxChunksThisFrame = when {
            chunkVbos.isEmpty() -> 1
            chunkVbos.size < 9 -> 3
            else -> 2
        }
        rebuildDirtyChunks(world, effQuality.enableAo, maxPerFrame = maxChunksThisFrame)

        // Evict deleted chunks and free GPU VBO memory
        val activeKeys = world.chunks.keys
        val vboIter = chunkVbos.entries.iterator()
        while (vboIter.hasNext()) {
            val (k, gpu) = vboIter.next()
            if (!activeKeys.contains(k)) {
                gpu.release()
                vboIter.remove()
            }
        }

        // Sun direction, atmospheric colors & exposure
        val tod = engine.timeOfDay
        val sunAngle = (tod - 0.25f) * 2f * PI.toFloat()
        val sunHeight = sin(sunAngle).coerceIn(-1f, 1f)
        val sunDirX = cos(sunAngle)
        val sunDirY = sunHeight.coerceAtLeast(0.14f)
        val sunDirZ = -0.32f
        val sunLen = sqrt((sunDirX * sunDirX + sunDirY * sunDirY + sunDirZ * sunDirZ).toDouble()).toFloat()
        val sdx = sunDirX / sunLen; val sdy = sunDirY / sunLen; val sdz = sunDirZ / sunLen

        val dayFactor = ((sunHeight + 0.18f) / 0.65f).coerceIn(0f, 1f)
        val sunsetFactor = (1f - abs(sunHeight - 0.08f) * 3.8f).coerceIn(0f, 1f)
        val rainDim = when (engine.weather) {
            WeatherType.CLEAR -> 1f
            WeatherType.STORM -> 0.56f
            else -> 0.76f
        }
        val lightning = engine.lightningFlash

        val zenithR = (lerp(0.02f, 0.14f, dayFactor) + sunsetFactor * 0.28f) * rainDim + lightning * 0.55f
        val zenithG = (lerp(0.04f, 0.48f, dayFactor) + sunsetFactor * 0.06f) * rainDim + lightning * 0.55f
        val zenithB = (lerp(0.14f, 0.94f, dayFactor) - sunsetFactor * 0.16f) * rainDim + lightning * 0.65f

        val horizonR = (lerp(0.08f, 0.58f, dayFactor) + sunsetFactor * 0.48f) * rainDim + lightning * 0.55f
        val horizonG = (lerp(0.10f, 0.82f, dayFactor) + sunsetFactor * 0.18f) * rainDim + lightning * 0.55f
        val horizonB = (lerp(0.22f, 1.0f, dayFactor) - sunsetFactor * 0.34f) * rainDim + lightning * 0.65f

        val isUnderwater = engine.player.isEyeUnderwater && screen == ScreenRoute.PLAYING
        val bgR = if (isUnderwater) 0.04f else horizonR.coerceIn(0f, 1f)
        val bgG = if (isUnderwater) 0.24f else horizonG.coerceIn(0f, 1f)
        val bgB = if (isUnderwater) 0.42f else horizonB.coerceIn(0f, 1f)

        val sunR = (lerp(0.32f, 1.0f, dayFactor) + sunsetFactor * 0.26f) * rainDim + lightning * 0.5f
        val sunG = (lerp(0.38f, 0.96f, dayFactor) - sunsetFactor * 0.04f) * rainDim + lightning * 0.5f
        val sunB = (lerp(0.68f, 0.86f, dayFactor) - sunsetFactor * 0.32f) * rainDim + lightning * 0.6f
        val ambient = lerp(0.42f, 0.94f, dayFactor)

        // Setup camera (including V4 optional cinematic world-entry flyover)
        val camX: Float; val camY: Float; val camZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float
        val isTitleShowcase = screen != ScreenRoute.PLAYING && screen != ScreenRoute.PAUSED && screen != ScreenRoute.DEAD

        if (isTitleShowcase) {
            val orbit = animTime * 0.12f
            val heroX = engine.player.x; val heroY = engine.player.y; val heroZ = engine.player.z
            camX = heroX + cos(orbit) * 15.5f
            camY = heroY + 7.2f + sin(animTime * 0.30f) * 1.4f
            camZ = heroZ + sin(orbit) * 15.5f
            lookX = heroX; lookY = heroY + 1.4f; lookZ = heroZ
        } else {
            val camPos = engine.player.computeCameraPosition(world, settings.cameraMode)
            val baseLookX = engine.player.eyeX() + engine.player.lookDirX() * 10f
            val baseLookY = engine.player.eyeY() + engine.player.lookDirY() * 10f
            val baseLookZ = engine.player.eyeZ() + engine.player.lookDirZ() * 10f
            if (engine.worldIntroActive && screen == ScreenRoute.PLAYING) {
                val t = engine.worldIntroProgress
                val inv = 1f - t
                val ease = 1f - inv * inv * inv
                val startAng = (engine.player.yaw * PI.toFloat() / 180f) + (1f - ease) * 1.85f
                val radius = lerp(16.5f, 0f, ease)
                val heightBoost = lerp(9.0f, 0f, ease)
                camX = lerp(engine.player.x + sin(startAng) * radius, camPos.first, ease)
                camY = lerp(engine.player.y + 1.8f + heightBoost, camPos.second, ease)
                camZ = lerp(engine.player.z + cos(startAng) * radius, camPos.third, ease)
                lookX = lerp(engine.player.x, baseLookX, ease)
                lookY = lerp(engine.player.y + 1.2f, baseLookY, ease)
                lookZ = lerp(engine.player.z, baseLookZ, ease)
            } else {
                camX = camPos.first; camY = camPos.second; camZ = camPos.third
                lookX = baseLookX; lookY = baseLookY; lookZ = baseLookZ
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        extractFrustumPlanes(vpMatrix)

        val renderRadiusChunks = engine.effectiveRenderDistance.coerceIn(2, 5)
        val fogDensity = when {
            isUnderwater -> 0.062f
            engine.weather == WeatherType.STORM -> 0.026f
            engine.weather == WeatherType.RAIN -> 0.020f
            else -> (0.78f / (renderRadiusChunks * Chunk.SIZE_X)).coerceIn(0.010f, 0.028f)
        }

        val visibleVbos = ArrayList<ChunkGpuBuffers>(chunkVbos.size)
        for (gpu in chunkVbos.values) {
            if (isBoxInFrustum(gpu.minX, gpu.minY, gpu.minZ, gpu.maxX, gpu.maxY, gpu.maxZ)) {
                visibleVbos.add(gpu)
            }
        }

        var drawCalls = 0
        var totalTriangles = 0

        // ── PASS 0: Real Offscreen Dynamic Sun-Frustum Shadow Map (ES 3.0) ──────
        val targetShadowRes = when {
            !isEs30Active || cfg.shadowLevel <= 0 -> 0
            effQuality == GraphicsQuality.ULTRA -> 2048
            else -> 1024
        }
        val shadowsReady = targetShadowRes > 0 && shadowMap.ensureSize(targetShadowRes) && shadowShader != null
        if (shadowsReady) {
            drawCalls += renderShadowMapPass(sdx, sdy, sdz, cfg.shadowLevel)
        }

        // ── PASS 1: Main Scene Pass (into offscreen PostProcess FBO on ES 3.0) ──
        val usePostFx = isEs30Active && postShader != null && postProcess.ensureSize(surfaceWidth, surfaceHeight)
        if (usePostFx) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, postProcess.fboId)
            GLES20.glViewport(0, 0, postProcess.width, postProcess.height)
        } else {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        }

        GLES20.glClearColor(bgR, bgG, bgB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (!isUnderwater) {
            drawCalls += drawSkyDome(
                zenithR, zenithG, zenithB,
                horizonR, horizonG, horizonB,
                sdx, sdy, sdz, sunR, sunG, sunB, dayFactor,
            )
            drawCalls += drawSkyDetails(camX, camY, camZ, dayFactor, effQuality.enableClouds, sunR, sunG, sunB)
        }

        val heldItem = engine.getSelectedSlot()?.item
        val torchStrength = when (heldItem) {
            ItemType.TORCH -> 1.0f
            ItemType.LAVA -> 1.2f
            ItemType.BOSS_ALTAR -> 0.9f
            ItemType.ENCHANT_TABLE, ItemType.DIAMOND_ORE -> 0.55f
            else -> 0.0f
        }

        // Terrain Opaque Pass (VBOs!)
        terrainShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
        GLES20.glUniform1i(terrainShader.unif("uTex"), 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, normalTexId)
        GLES20.glUniform1i(terrainShader.unif("uNormalTex"), 1)

        if (isEs30Active) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (shadowsReady) shadowMap.depthTexId else 0)
            GLES20.glUniform1i(terrainShader.unif("uShadowMap"), 2)
            GLES20.glUniformMatrix4fv(terrainShader.unif("uLightMvp"), 1, false, shadowMap.lightViewProjMatrix, 0)
            GLES20.glUniform1f(terrainShader.unif("uUseShadows"), if (shadowsReady) 1f else 0f)
            GLES20.glUniform1f(terrainShader.unif("uShadowTexelSize"), if (shadowsReady) 1f / shadowMap.size else 1f / 1024f)
        } else {
            GLES20.glUniform1f(terrainShader.unif("uExposure"), engine.currentExposure.coerceIn(0.8f, 1.4f))
        }

        GLES20.glUniformMatrix4fv(terrainShader.unif("uMvp"), 1, false, vpMatrix, 0)
        GLES20.glUniform3f(terrainShader.unif("uCamPos"), camX, camY, camZ)
        GLES20.glUniform1f(terrainShader.unif("uTime"), animTime)
        GLES20.glUniform3f(terrainShader.unif("uSunDir"), sdx, sdy, sdz)
        GLES20.glUniform3f(terrainShader.unif("uSunColor"), sunR.coerceIn(0.25f, 1.3f), sunG.coerceIn(0.28f, 1.3f), sunB.coerceIn(0.32f, 1.3f))
        GLES20.glUniform3f(terrainShader.unif("uFogColor"), bgR, bgG, bgB)
        GLES20.glUniform3f(terrainShader.unif("uHorizonColor"), horizonR.coerceIn(0f, 1f), horizonG.coerceIn(0f, 1f), horizonB.coerceIn(0f, 1f))
        GLES20.glUniform1f(terrainShader.unif("uFogDensity"), fogDensity)
        GLES20.glUniform1f(terrainShader.unif("uAmbient"), ambient)
        GLES20.glUniform1f(terrainShader.unif("uPassMode"), 0f)
        GLES20.glUniform1f(terrainShader.unif("uUnderwater"), if (isUnderwater) 1f else 0f)
        GLES20.glUniform1f(terrainShader.unif("uUseNormalMap"), if (cfg.textureDetail >= 2) 1f else 0f)
        GLES20.glUniform1f(terrainShader.unif("uWaterQuality"), cfg.waterQuality.toFloat())
        GLES20.glUniform1f(terrainShader.unif("uLightingLevel"), cfg.lightingLevel.toFloat())
        GLES20.glUniform1f(terrainShader.unif("uShadowLevel"), cfg.shadowLevel.toFloat())
        GLES20.glUniform1f(terrainShader.unif("uBloomStrength"), if (cfg.enableBloom) 0.9f else 0f)
        GLES20.glUniform3f(terrainShader.unif("uPlayerLightPos"), engine.player.eyeX(), engine.player.eyeY(), engine.player.eyeZ())
        GLES20.glUniform1f(terrainShader.unif("uPlayerLightStrength"), torchStrength)

        val wlPosLoc = terrainShader.unif("uWorldLightPos").let { if (it >= 0) it else terrainShader.unif("uWorldLightPos[0]") }
        val wlColLoc = terrainShader.unif("uWorldLightColor").let { if (it >= 0) it else terrainShader.unif("uWorldLightColor[0]") }
        val wlRadLoc = terrainShader.unif("uWorldLightRadius").let { if (it >= 0) it else terrainShader.unif("uWorldLightRadius[0]") }
        if (wlPosLoc >= 0) GLES20.glUniform3fv(wlPosLoc, 4, engine.worldLightPos, 0)
        if (wlColLoc >= 0) GLES20.glUniform3fv(wlColLoc, 4, engine.worldLightCol, 0)
        if (wlRadLoc >= 0) GLES20.glUniform1fv(wlRadLoc, 4, engine.worldLightRad, 0)

        val posLoc = terrainShader.attr("aPos")
        val uvLoc = terrainShader.attr("aUv")
        val normLoc = terrainShader.attr("aNormal")
        val lightLoc = terrainShader.attr("aLight")
        val flagsLoc = terrainShader.attr("aFlags")
        val stride = ChunkMesher.FLOATS_PER_VERTEX * 4

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glEnableVertexAttribArray(lightLoc)
        GLES20.glEnableVertexAttribArray(flagsLoc)

        for (gpu in visibleVbos) {
            if (gpu.opaqueVertexCount == 0 || gpu.opaqueVbo == 0) continue
            bindAndDrawVbo(gpu.opaqueVbo, gpu.opaqueVertexCount, stride, posLoc, uvLoc, normLoc, lightLoc, flagsLoc)
            drawCalls++
            totalTriangles += gpu.opaqueVertexCount / 3
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        // Articulated 3D Characters, Blinking Faces, Remote Players, Drops, Arrows & Target Wireframe
        solidShader.use()
        GLES20.glUniform3f(solidShader.unif("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(solidShader.unif("uFogColor"), bgR, bgG, bgB)
        GLES20.glUniform1f(solidShader.unif("uFogDensity"), fogDensity)
        GLES20.glUniform1f(solidShader.unif("uUseFog"), 1f)
        GLES20.glUniform1f(solidShader.unif("uTintFlash"), 0f)

        val entLight = (0.42f + dayFactor * 0.58f) * rainDim
        val tintR = lerp(0.76f, sunR.coerceIn(0.62f, 1.05f), 0.55f)
        val tintG = lerp(0.80f, sunG.coerceIn(0.65f, 1.02f), 0.55f)
        val tintB = lerp(0.92f, sunB.coerceIn(0.72f, 1.06f), 0.55f)
        val solidTintLoc = solidShader.unif("uLightTint")
        GLES20.glUniform3f(solidTintLoc, tintR, tintG, tintB)

        if (isTitleShowcase || engine.worldIntroActive || settings.cameraMode == CameraMode.THIRD_PERSON) {
            VoxelModels.drawPlayer(
                solidShader, vpMatrix,
                engine.player.x, engine.player.y, engine.player.z,
                if (isTitleShowcase) 25f + sin(animTime * 0.6f) * 18f else engine.player.yaw,
                engine.player.walkAnimPhase,
                engine.player.swingProgress,
                engine.player.isCrouching,
                entLight,
                heldItem,
                timeSec = animTime,
            )
            drawCalls += 14
        }

        val entitySnapshot = synchronized(engine.entityLock) { engine.entityManager.entities.toList() }
        val maxEntRender = when (cfg.entityDensity) { 0 -> 10; 1 -> 22; else -> entitySnapshot.size }
        for (i in 0 until minOf(entitySnapshot.size, maxEntRender)) {
            val e = entitySnapshot[i]
            GLES20.glUniform1f(solidShader.unif("uTintFlash"), if (e.hurtTimer > 0f) 0.78f else 0f)
            VoxelModels.drawEntity(
                solidShader, vpMatrix,
                e.kind, e.x, e.y, e.z, e.yaw, e.animPhase, entLight,
                entityId = e.id, aiState = e.aiState, timeSec = animTime,
            )
            drawCalls += 10
        }
        GLES20.glUniform1f(solidShader.unif("uTintFlash"), 0f)

        val remoteSnapshot = engine.getRemotePlayersForRender()
        for (rp in remoteSnapshot) {
            VoxelModels.drawPlayer(
                solidShader, vpMatrix,
                rp.x, rp.y, rp.z, rp.yaw, animTime * 4f, 0f, false, entLight, null,
                tunicColor = remoteTunicColor,
                timeSec = animTime,
            )
            drawCalls += 14
        }

        val dropsSnapshot = synchronized(engine.entityLock) { engine.entityManager.drops.toList() }
        for (d in dropsSnapshot) {
            val rgb = VoxelModels.colorToFloats(d.item.colorHex)
            val bob = sin(animTime * 3.5f + d.id) * 0.12f
            GLES20.glUniform3f(solidTintLoc, 1f, 1f, 1f)
            VoxelModels.drawContactShadow(solidShader, vpMatrix, d.x, d.y, d.z, radius = 0.22f, alpha = 0.28f)
            GLES20.glUniform3f(solidTintLoc, tintR, tintG, tintB)
            VoxelModels.drawBox(solidShader, vpMatrix, d.x, d.y + 0.2f + bob, d.z, 0.26f, 0.26f, 0.26f, rgb[0], rgb[1], rgb[2], 1f, rotYDeg = animTime * 90f, ambientMul = entLight)
            drawCalls += 2
        }

        GLES20.glUniform3f(solidTintLoc, 1f, 1f, 1f)
        val arrowsSnapshot = synchronized(engine.entityLock) { engine.entityManager.arrows.toList() }
        for (a in arrowsSnapshot) {
            VoxelModels.drawBox(solidShader, vpMatrix, a.x, a.y, a.z, 0.08f, 0.08f, 0.45f, 0.9f, 0.85f, 0.72f, 1f, ambientMul = 1f)
            drawCalls++
        }

        val hit = engine.currentHit
        if (!isTitleShowcase && !engine.worldIntroActive && hit != null && screen == ScreenRoute.PLAYING) {
            VoxelModels.drawWireBox(solidShader, vpMatrix, hit.blockX, hit.blockY, hit.blockZ, 1f, 0.95f, 0.55f)
            drawCalls++
            if (engine.breakProgress > 0.02f) {
                drawCrackOverlay(hit.blockX, hit.blockY, hit.blockZ, engine.breakProgress)
                drawCalls++
            }
        }

        // Translucent Glass/Ice & Multi-Wave Water Passes (VBOs!)
        terrainShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glEnableVertexAttribArray(lightLoc)
        GLES20.glEnableVertexAttribArray(flagsLoc)

        GLES20.glUniform1f(terrainShader.unif("uPassMode"), 1f)
        for (gpu in visibleVbos) {
            if (gpu.glassVertexCount == 0 || gpu.glassVbo == 0) continue
            bindAndDrawVbo(gpu.glassVbo, gpu.glassVertexCount, stride, posLoc, uvLoc, normLoc, lightLoc, flagsLoc)
            drawCalls++
            totalTriangles += gpu.glassVertexCount / 3
        }

        GLES20.glUniform1f(terrainShader.unif("uPassMode"), 2f)
        for (gpu in visibleVbos) {
            if (gpu.waterVertexCount == 0 || gpu.waterVbo == 0) continue
            bindAndDrawVbo(gpu.waterVbo, gpu.waterVertexCount, stride, posLoc, uvLoc, normLoc, lightLoc, flagsLoc)
            drawCalls++
            totalTriangles += gpu.waterVertexCount / 3
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)

        // Single-batch billboard particles
        val pDrawn = drawBatchedParticles(camX, camY, camZ, bgR, bgG, bgB, fogDensity)
        if (pDrawn > 0) {
            drawCalls++
            totalTriangles += pDrawn * 2
        }

        // ── PASS 2: Fullscreen Post-Processing (Bloom + Radial God Rays + FXAA + ACES) ─
        if (usePostFx) {
            drawCalls += renderPostProcessPass(
                camX, camY, camZ, sdx, sdy, sdz, dayFactor, rainDim,
                enableBloom = cfg.enableBloom,
                enableFxaa = cfg.antiAliasing,
                isUnderwater = isUnderwater,
                isSprinting = engine.player.isSprinting && cfg.enableMotionEffects,
            )
        }

        // ── PASS 3: Razor-sharp First-Person Held Tool / Block ──────────────────
        if (!isTitleShowcase && !engine.worldIntroActive && settings.cameraMode == CameraMode.FIRST_PERSON && screen == ScreenRoute.PLAYING) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            solidShader.use()
            GLES20.glUniform1f(solidShader.unif("uUseFog"), 0f)
            GLES20.glUniform3f(solidShader.unif("uLightTint"), 1f, 1f, 1f)
            VoxelModels.drawFirstPersonHeld(
                solidShader, projMatrix,
                heldItem,
                engine.player.swingProgress,
                engine.player.headBobPhase,
                engine.player.headBobAmount,
            )
            drawCalls += 3
        }

        val backendLabel = if (isEs30Active) "GLES 3.0 V8 PBR+Poisson+PostFX" else "GLES 2.0 Fallback"
        engine.smartGraphics.updateRenderStats(
            drawCalls = drawCalls,
            visibleChunks = visibleVbos.size,
            totalTriangles = totalTriangles,
            worldLightsCount = engine.worldLightCount,
            graphicsBackend = backendLabel,
            shadowMapSize = if (shadowsReady) shadowMap.size else 0,
            vboChunks = chunkVbos.size,
        )
    }

    private fun renderShadowMapPass(sdx: Float, sdy: Float, sdz: Float, shadowLevel: Int): Int {
        val sh = shadowShader ?: return 0
        val extent = if (shadowLevel >= 3) 44f else 32f
        shadowMap.updateLightMatrix(engine.player.x, engine.player.y, engine.player.z, sdx, sdy, sdz, halfExtent = extent)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shadowMap.fboId)
        GLES20.glViewport(0, 0, shadowMap.size, shadowMap.size)
        GLES20.glColorMask(false, false, false, false)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glCullFace(GLES20.GL_FRONT) // Reduces shadow acne on thin walls

        sh.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
        GLES20.glUniform1i(sh.unif("uTex"), 0)
        GLES20.glUniformMatrix4fv(sh.unif("uLightMvp"), 1, false, shadowMap.lightViewProjMatrix, 0)
        GLES20.glUniform1f(sh.unif("uTime"), animTime)
        GLES20.glUniform1f(sh.unif("uAlphaCutout"), 1f)

        val posLoc = sh.attr("aPos")
        val uvLoc = sh.attr("aUv")
        val flagsLoc = sh.attr("aFlags")
        val stride = ChunkMesher.FLOATS_PER_VERTEX * 4
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glEnableVertexAttribArray(flagsLoc)

        var draws = 0
        val px = engine.player.x; val pz = engine.player.z
        val maxDistSq = (extent + 18f) * (extent + 18f)
        for (gpu in chunkVbos.values) {
            if (gpu.opaqueVertexCount == 0 || gpu.opaqueVbo == 0) continue
            val cx = (gpu.minX + gpu.maxX) * 0.5f - px
            val cz = (gpu.minZ + gpu.maxZ) * 0.5f - pz
            if (cx * cx + cz * cz > maxDistSq) continue
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gpu.opaqueVbo)
            GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, 3 * 4)
            GLES20.glVertexAttribPointer(flagsLoc, 2, GLES20.GL_FLOAT, false, stride, 9 * 4)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, gpu.opaqueVertexCount)
            draws++
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glColorMask(true, true, true, true)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        return draws
    }

    private fun renderPostProcessPass(
        camX: Float, camY: Float, camZ: Float,
        sdx: Float, sdy: Float, sdz: Float,
        dayFactor: Float, rainDim: Float,
        enableBloom: Boolean, enableFxaa: Boolean,
        isUnderwater: Boolean, isSprinting: Boolean,
    ): Int {
        val ps = postShader ?: return 0
        // Project sun direction far from camera to get real screen-space UV for radial God Rays
        sunWorldVec[0] = camX + sdx * 120f
        sunWorldVec[1] = camY + sdy * 120f
        sunWorldVec[2] = camZ + sdz * 120f
        sunWorldVec[3] = 1f
        Matrix.multiplyMV(sunClipPos, 0, vpMatrix, 0, sunWorldVec, 0)
        val sunInFront = sunClipPos[3] > 0.1f && !isUnderwater
        val sunU = if (sunInFront) (sunClipPos[0] / sunClipPos[3]) * 0.5f + 0.5f else 0.5f
        val sunV = if (sunInFront) (sunClipPos[1] / sunClipPos[3]) * 0.5f + 0.5f else 0.5f
        val sunVis = if (sunInFront && sunU in -0.25f..1.25f && sunV in -0.25f..1.25f) dayFactor * rainDim else 0f

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)

        ps.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, postProcess.colorTexId)
        GLES20.glUniform1i(ps.unif("uSceneTex"), 0)
        GLES20.glUniform2f(ps.unif("uTexelSize"), 1f / postProcess.width, 1f / postProcess.height)
        GLES20.glUniform2f(ps.unif("uSunScreenPos"), sunU, sunV)
        GLES20.glUniform1f(ps.unif("uSunVisible"), sunVis)
        GLES20.glUniform1f(ps.unif("uExposure"), engine.currentExposure.coerceIn(0.82f, 1.38f))
        GLES20.glUniform1f(ps.unif("uBloomStrength"), if (enableBloom) 0.92f else 0f)
        GLES20.glUniform1f(ps.unif("uEnableFxaa"), if (enableFxaa) 1f else 0f)
        GLES20.glUniform1f(ps.unif("uVignetteStrength"), (if (isSprinting) 0.62f else 0.34f) + (if (isUnderwater) 0.25f else 0f))

        val posLoc = ps.attr("aPos")
        val uvLoc = ps.attr("aUv")
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        postProcess.quadBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, postProcess.quadBuffer)
        postProcess.quadBuffer.position(2)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, 16, postProcess.quadBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        return 1
    }

    private fun bindAndDrawVbo(
        vboId: Int, vertexCount: Int, stride: Int,
        posLoc: Int, uvLoc: Int, normLoc: Int, lightLoc: Int, flagsLoc: Int,
    ) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, stride, 5 * 4)
        GLES20.glVertexAttribPointer(lightLoc, 1, GLES20.GL_FLOAT, false, stride, 8 * 4)
        GLES20.glVertexAttribPointer(flagsLoc, 2, GLES20.GL_FLOAT, false, stride, 9 * 4)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun drawSkyDome(
        zr: Float, zg: Float, zb: Float,
        hr: Float, hg: Float, hb: Float,
        sdx: Float, sdy: Float, sdz: Float,
        sr: Float, sg: Float, sb: Float,
        dayFactor: Float,
    ): Int {
        System.arraycopy(viewMatrix, 0, skyViewNoTrans, 0, 16)
        skyViewNoTrans[12] = 0f; skyViewNoTrans[13] = 0f; skyViewNoTrans[14] = 0f
        Matrix.multiplyMM(skyVpMatrix, 0, projMatrix, 0, skyViewNoTrans, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        GLES20.glUniformMatrix4fv(skyShader.unif("uMvp"), 1, false, skyVpMatrix, 0)
        GLES20.glUniform3f(skyShader.unif("uZenithColor"), zr.coerceIn(0f, 1f), zg.coerceIn(0f, 1f), zb.coerceIn(0f, 1f))
        GLES20.glUniform3f(skyShader.unif("uHorizonColor"), hr.coerceIn(0f, 1f), hg.coerceIn(0f, 1f), hb.coerceIn(0f, 1f))
        GLES20.glUniform3f(skyShader.unif("uSunDir"), sdx, sdy, sdz)
        GLES20.glUniform3f(skyShader.unif("uSunColor"), sr.coerceIn(0f, 1f), sg.coerceIn(0f, 1f), sb.coerceIn(0f, 1f))
        GLES20.glUniform1f(skyShader.unif("uDayFactor"), dayFactor)
        GLES20.glUniform1f(skyShader.unif("uTime"), animTime)

        val posLoc = skyShader.attr("aPos")
        GLES20.glEnableVertexAttribArray(posLoc)
        skyDomeBuf.position(0)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, skyDomeBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyDomeVertexCount)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        return 1
    }

    private fun drawSkyDetails(
        camX: Float, camY: Float, camZ: Float,
        dayFactor: Float, enableClouds: Boolean,
        lr: Float, lg: Float, lb: Float,
    ): Int {
        var draws = 0
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDepthMask(false)
        solidShader.use()
        GLES20.glUniform1f(solidShader.unif("uUseFog"), 0f)
        GLES20.glUniform1f(solidShader.unif("uTintFlash"), 0f)
        GLES20.glUniform3f(solidShader.unif("uLightTint"), 1f, 1f, 1f)

        val nightAlpha = (1f - dayFactor * 1.4f).coerceIn(0f, 1f)
        if (nightAlpha > 0.05f) {
            for (i in 0 until 65) {
                val tw = 0.6f + 0.4f * sin(animTime * 2.5f + i)
                VoxelModels.drawBox(
                    solidShader, vpMatrix,
                    camX + stars[i * 3], camY + stars[i * 3 + 1], camZ + stars[i * 3 + 2],
                    0.82f, 0.82f, 0.82f,
                    0.95f, 0.98f, 1f, nightAlpha * tw, ambientMul = 1f,
                )
                draws++
            }
        }

        if (enableClouds) {
            val cloudAlpha = lerp(0.32f, 0.84f, dayFactor)
            val drift = (animTime * 1.2f) % 140f
            for (i in 0 until 18) {
                val cx = camX + (((i * 23 + drift) % 140f) - 70f)
                val cz = camZ + (((i * 41) % 124f) - 62f)
                val cy = 53f + (i % 3) * 2.8f
                val cw = 12f + (i % 4) * 3.8f
                val cd = 7.0f + (i % 3) * 2.8f
                // Warm sunlit top puff + cooler shadowed underside for volumetric look
                VoxelModels.drawBox(
                    solidShader, vpMatrix, cx, cy, cz, cw, 2.2f, cd,
                    lr.coerceIn(0.50f, 1f), lg.coerceIn(0.50f, 1f), lb.coerceIn(0.52f, 1f), cloudAlpha,
                    ambientMul = 1f,
                )
                VoxelModels.drawBox(
                    solidShader, vpMatrix, cx + 0.8f, cy - 1.15f, cz + 0.6f, cw * 0.82f, 0.9f, cd * 0.82f,
                    (lr * 0.72f).coerceIn(0.28f, 0.9f), (lg * 0.70f).coerceIn(0.30f, 0.88f), (lb * 0.78f).coerceIn(0.36f, 0.92f), cloudAlpha * 0.78f,
                    ambientMul = 1f,
                )
                draws += 2
            }
        }

        if (dayFactor > 0.35f && engine.weather != WeatherType.STORM) {
            for (b in 0 until 5) {
                val ang = animTime * (0.28f + b * 0.05f) + b * 1.3f
                val rad = 22f + b * 6f
                val bx = camX + cos(ang) * rad
                val bz = camZ + sin(ang) * rad
                val by = 43f + (b % 3) * 3.5f + sin(animTime * 2f + b) * 0.7f
                val flap = sin(animTime * 7.5f + b * 2f) * 24f
                val rotY = (-ang * 180f / PI.toFloat())
                VoxelModels.drawBox(solidShader, vpMatrix, bx, by, bz, 0.22f, 0.14f, 0.42f, 0.18f, 0.20f, 0.26f, 0.9f, rotYDeg = rotY, ambientMul = 1f)
                VoxelModels.drawBox(solidShader, vpMatrix, bx - 0.35f, by + 0.04f, bz, 0.55f, 0.05f, 0.22f, 0.24f, 0.26f, 0.32f, 0.9f, rotXDeg = flap, rotYDeg = rotY, ambientMul = 1f)
                VoxelModels.drawBox(solidShader, vpMatrix, bx + 0.35f, by + 0.04f, bz, 0.55f, 0.05f, 0.22f, 0.24f, 0.26f, 0.32f, 0.9f, rotXDeg = -flap, rotYDeg = rotY, ambientMul = 1f)
                draws += 3
            }
        }

        GLES20.glDepthMask(true)
        return draws
    }

    private fun drawBatchedParticles(
        camX: Float, camY: Float, camZ: Float,
        bgR: Float, bgG: Float, bgB: Float, fogDensity: Float,
    ): Int {
        val ps = engine.particleSystem
        val rx = viewMatrix[0]; val ry = viewMatrix[4]; val rz = viewMatrix[8]
        val ux = viewMatrix[1]; val uy = viewMatrix[5]; val uz = viewMatrix[9]

        var count = 0
        var off = 0
        val limit = minOf(ps.maxParticles, maxBatchedParticles)
        for (i in 0 until limit) {
            if (!ps.active[i]) continue
            val alpha = (ps.life[i] / ps.maxLife[i]).coerceIn(0f, 1f)
            val s = ps.size[i] * 0.65f
            val isRain = engine.weather != WeatherType.SNOW && !ps.isGravity[i] && ps.vy[i] < -8f && ps.kind[i].toInt() == 0
            val isWind = ps.kind[i].toInt() == 3
            val sx = if (isWind) s * 7.5f else s
            val sy = if (isRain) s * 6.0f else s

            val px = ps.x[i]; val py = ps.y[i]; val pz = ps.z[i]
            val r = ps.r[i]; val g = ps.g[i]; val b = ps.b[i]

            val rvx = rx * sx; val rvy = ry * sx; val rvz = rz * sx
            val uvx = ux * sy; val uvy = uy * sy; val uvz = uz * sy

            val ax = px - rvx - uvx; val ay = py - rvy - uvy; val az = pz - rvz - uvz
            val bx = px + rvx - uvx; val by = py + rvy - uvy; val bz = pz + rvz - uvz
            val cx = px + rvx + uvx; val cy = py + rvy + uvy; val cz = pz + rvz + uvz
            val dx = px - rvx + uvx; val dy = py - rvy + uvy; val dz = pz - rvz + uvz

            particleArr[off++] = ax; particleArr[off++] = ay; particleArr[off++] = az; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            particleArr[off++] = bx; particleArr[off++] = by; particleArr[off++] = bz; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            particleArr[off++] = cx; particleArr[off++] = cy; particleArr[off++] = cz; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            particleArr[off++] = ax; particleArr[off++] = ay; particleArr[off++] = az; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            particleArr[off++] = cx; particleArr[off++] = cy; particleArr[off++] = cz; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            particleArr[off++] = dx; particleArr[off++] = dy; particleArr[off++] = dz; particleArr[off++] = r; particleArr[off++] = g; particleArr[off++] = b; particleArr[off++] = alpha
            count++
        }
        if (count == 0) return 0

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        solidShader.use()
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUniformMatrix4fv(solidShader.unif("uMvp"), 1, false, vpMatrix, 0)
        GLES20.glUniform3f(solidShader.unif("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(solidShader.unif("uFogColor"), bgR, bgG, bgB)
        GLES20.glUniform1f(solidShader.unif("uFogDensity"), fogDensity)
        GLES20.glUniform1f(solidShader.unif("uUseFog"), 1f)
        GLES20.glUniform1f(solidShader.unif("uTintFlash"), 0f)
        GLES20.glUniform3f(solidShader.unif("uLightTint"), 1f, 1f, 1f)

        particleBuf.position(0)
        particleBuf.put(particleArr, 0, off)
        val posLoc = solidShader.attr("aPos")
        val colLoc = solidShader.attr("aColor")
        val stride = particleFloatsPerVert * 4
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(colLoc)
        particleBuf.position(0)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, particleBuf)
        particleBuf.position(3)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, stride, particleBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count * 6)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        return count
    }

    private fun drawCrackOverlay(bx: Int, by: Int, bz: Int, progress: Float) {
        val stage = (progress * 5.99f).toInt().coerceIn(0, 5)
        val uv = TextureAtlas.uvBounds(32 + stage)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        terrainShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
        Matrix.setIdentityM(crackMat, 0)
        Matrix.translateM(crackMat, 0, bx - 0.008f, by - 0.008f, bz - 0.008f)
        Matrix.scaleM(crackMat, 0, 1.016f, 1.016f, 1.016f)
        Matrix.multiplyMM(crackMvp, 0, vpMatrix, 0, crackMat, 0)
        GLES20.glUniformMatrix4fv(terrainShader.unif("uMvp"), 1, false, crackMvp, 0)
        GLES20.glUniform1f(terrainShader.unif("uPassMode"), 0f)
        GLES20.glUniform1f(terrainShader.unif("uUseNormalMap"), 0f)

        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        var idx = 0
        for (f in 0 until 6) {
            crackUvArr[idx++] = u0; crackUvArr[idx++] = v1
            crackUvArr[idx++] = u1; crackUvArr[idx++] = v1
            crackUvArr[idx++] = u1; crackUvArr[idx++] = v0
            crackUvArr[idx++] = u0; crackUvArr[idx++] = v1
            crackUvArr[idx++] = u1; crackUvArr[idx++] = v0
            crackUvArr[idx++] = u0; crackUvArr[idx++] = v0
        }
        crackUvBuf.position(0)
        crackUvBuf.put(crackUvArr, 0, 36 * 2)
        crackUvBuf.position(0)

        val posLoc = terrainShader.attr("aPos")
        val uvLoc = terrainShader.attr("aUv")
        val normLoc = terrainShader.attr("aNormal")
        val lightLoc = terrainShader.attr("aLight")
        val flagsLoc = terrainShader.attr("aFlags")
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
        GLES20.glDisableVertexAttribArray(lightLoc)
        GLES20.glDisableVertexAttribArray(flagsLoc)
        GLES20.glVertexAttrib3f(normLoc, 0f, 1f, 0f)
        GLES20.glVertexAttrib1f(lightLoc, 1f)
        GLES20.glVertexAttrib2f(flagsLoc, 0f, 1f)

        crackPosBuf.position(0)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, crackPosBuf)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, 0, crackUvBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun rebuildDirtyChunks(world: com.example.minicraft.world.VoxelWorld, enableAo: Boolean, maxPerFrame: Int) {
        var built = 0
        for ((key, chunk) in world.chunks) {
            if (!chunk.isDirty) continue
            val meshData = ChunkMesher.buildMesh(world, chunk, enableAo)
            val gpu = chunkVbos.getOrPut(key) { ChunkGpuBuffers() }
            gpu.upload(meshData)
            chunk.isDirty = false
            built++
            if (built >= maxPerFrame) break
        }
    }

    private fun extractFrustumPlanes(m: FloatArray) {
        setPlane(0, m[3] + m[0], m[7] + m[4], m[11] + m[8], m[15] + m[12])
        setPlane(1, m[3] - m[0], m[7] - m[4], m[11] - m[8], m[15] - m[12])
        setPlane(2, m[3] + m[1], m[7] + m[5], m[11] + m[9], m[15] + m[13])
        setPlane(3, m[3] - m[1], m[7] - m[5], m[11] - m[9], m[15] - m[13])
        setPlane(4, m[3] + m[2], m[7] + m[6], m[11] + m[10], m[15] + m[14])
        setPlane(5, m[3] - m[2], m[7] - m[6], m[11] - m[10], m[15] - m[14])
    }

    private fun setPlane(i: Int, a: Float, b: Float, c: Float, d: Float) {
        val len = sqrt((a * a + b * b + c * c).toDouble()).toFloat().coerceAtLeast(1e-5f)
        frustumPlanes[i][0] = a / len
        frustumPlanes[i][1] = b / len
        frustumPlanes[i][2] = c / len
        frustumPlanes[i][3] = d / len
    }

    private fun isBoxInFrustum(minX: Float, minY: Float, minZ: Float, maxX: Float, maxY: Float, maxZ: Float): Boolean {
        for (p in frustumPlanes) {
            val px = if (p[0] >= 0f) maxX else minX
            val py = if (p[1] >= 0f) maxY else minY
            val pz = if (p[2] >= 0f) maxZ else minZ
            if (p[0] * px + p[1] * py + p[2] * pz + p[3] < 0f) return false
        }
        return true
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun buildSkyDomeMesh(rings: Int, sectors: Int): Pair<FloatBuffer, Int> {
        val verts = ArrayList<Float>(rings * sectors * 18)
        val r = 100f
        for (i in 0 until rings) {
            val lat0 = -PI.toFloat() * 0.5f + PI.toFloat() * (i.toFloat() / rings)
            val lat1 = -PI.toFloat() * 0.5f + PI.toFloat() * ((i + 1).toFloat() / rings)
            val y0 = sin(lat0) * r; val rc0 = cos(lat0) * r
            val y1 = sin(lat1) * r; val rc1 = cos(lat1) * r
            for (j in 0 until sectors) {
                val lon0 = 2f * PI.toFloat() * (j.toFloat() / sectors)
                val lon1 = 2f * PI.toFloat() * ((j + 1).toFloat() / sectors)
                val x00 = cos(lon0) * rc0; val z00 = sin(lon0) * rc0
                val x01 = cos(lon1) * rc0; val z01 = sin(lon1) * rc0
                val x10 = cos(lon0) * rc1; val z10 = sin(lon0) * rc1
                val x11 = cos(lon1) * rc1; val z11 = sin(lon1) * rc1
                verts.add(x00); verts.add(y0); verts.add(z00)
                verts.add(x01); verts.add(y0); verts.add(z01)
                verts.add(x11); verts.add(y1); verts.add(z11)
                verts.add(x00); verts.add(y0); verts.add(z00)
                verts.add(x11); verts.add(y1); verts.add(z11)
                verts.add(x10); verts.add(y1); verts.add(z10)
            }
        }
        val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        verts.forEach { fb.put(it) }
        fb.position(0)
        return fb to (verts.size / 3)
    }

    private fun buildUnitCubeTexturedBuffer(): FloatBuffer {
        val d = floatArrayOf(
            0f,0f,1f, 1f,0f,1f, 1f,1f,1f, 0f,0f,1f, 1f,1f,1f, 0f,1f,1f,
            1f,0f,0f, 0f,0f,0f, 0f,1f,0f, 1f,0f,0f, 0f,1f,0f, 1f,1f,0f,
            0f,1f,1f, 1f,1f,1f, 1f,1f,0f, 0f,1f,1f, 1f,1f,0f, 0f,1f,0f,
            0f,0f,0f, 1f,0f,0f, 1f,0f,1f, 0f,0f,0f, 1f,0f,1f, 0f,0f,1f,
            1f,0f,1f, 1f,0f,0f, 1f,1f,0f, 1f,0f,1f, 1f,1f,0f, 1f,1f,1f,
            0f,0f,0f, 0f,0f,1f, 0f,1f,1f, 0f,0f,0f, 0f,1f,1f, 0f,1f,0f,
        )
        return ByteBuffer.allocateDirect(d.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(d); position(0) }
    }
}
