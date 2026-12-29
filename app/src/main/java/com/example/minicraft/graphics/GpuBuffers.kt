package com.example.minicraft.graphics

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.floor

/**
 * Persistent GPU VRAM Vertex Buffer Object container for a single terrain chunk.
 * Eliminates per-frame CPU FloatBuffer streaming: vertices upload ONCE when a chunk is dirty.
 */
class ChunkGpuBuffers {
    var opaqueVbo: Int = 0
    var opaqueVertexCount: Int = 0
    var glassVbo: Int = 0
    var glassVertexCount: Int = 0
    var waterVbo: Int = 0
    var waterVertexCount: Int = 0
    var minX: Float = 0f
    var minY: Float = 0f
    var minZ: Float = 0f
    var maxX: Float = 0f
    var maxY: Float = 0f
    var maxZ: Float = 0f

    fun upload(data: ChunkMeshData) {
        minX = data.minX; minY = data.minY; minZ = data.minZ
        maxX = data.maxX; maxY = data.maxY; maxZ = data.maxZ
        opaqueVbo = uploadSingle(opaqueVbo, data.opaqueBuffer, data.opaqueVertexCount)
        opaqueVertexCount = data.opaqueVertexCount
        glassVbo = uploadSingle(glassVbo, data.glassBuffer, data.glassVertexCount)
        glassVertexCount = data.glassVertexCount
        waterVbo = uploadSingle(waterVbo, data.waterBuffer, data.waterVertexCount)
        waterVertexCount = data.waterVertexCount
    }

    private fun uploadSingle(existingId: Int, buffer: FloatBuffer, vertexCount: Int): Int {
        if (vertexCount <= 0) return existingId
        var id = existingId
        if (id == 0) {
            val arr = IntArray(1)
            GLES20.glGenBuffers(1, arr, 0)
            id = arr[0]
        }
        buffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertexCount * ChunkMesher.FLOATS_PER_VERTEX * 4,
            buffer,
            GLES20.GL_STATIC_DRAW,
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return id
    }

    fun release() {
        val ids = intArrayOf(opaqueVbo, glassVbo, waterVbo).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) {
            GLES20.glDeleteBuffers(ids.size, ids, 0)
        }
        opaqueVbo = 0; glassVbo = 0; waterVbo = 0
        opaqueVertexCount = 0; glassVertexCount = 0; waterVertexCount = 0
    }
}

/**
 * Offscreen Sun-Frustum Depth Shadow Map FBO (OpenGL ES 3.0 core depth texture).
 * Supports dynamic resizing (1024px Medium/High, 2048px Ultra) and safe completeness fallback.
 */
class ShadowMapPass {
    var fboId: Int = 0
        private set
    var depthTexId: Int = 0
        private set
    var size: Int = 0
        private set
    var isReady: Boolean = false
        private set

    val lightViewMatrix = FloatArray(16)
    val lightProjMatrix = FloatArray(16)
    val lightViewProjMatrix = FloatArray(16)

    fun ensureSize(targetSize: Int): Boolean {
        val clamped = targetSize.coerceIn(512, 2048)
        if (isReady && size == clamped) return true
        release()
        size = clamped

        val fboArr = IntArray(1)
        val texArr = IntArray(1)
        GLES20.glGenFramebuffers(1, fboArr, 0)
        GLES20.glGenTextures(1, texArr, 0)
        fboId = fboArr[0]
        depthTexId = texArr[0]

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, depthTexId)
        // Use universally supported GL_DEPTH_COMPONENT16 / GL_UNSIGNED_SHORT in ES 3.0
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_DEPTH_COMPONENT16,
            size, size, 0, GLES20.GL_DEPTH_COMPONENT, GLES20.GL_UNSIGNED_SHORT, null,
        )
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_TEXTURE_2D, depthTexId, 0)
        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

        isReady = (status == GLES20.GL_FRAMEBUFFER_COMPLETE)
        if (!isReady) release()
        return isReady
    }

    /**
     * Builds a texel-snapped orthographic sun matrix centered near the player to eliminate shimmering.
     */
    fun updateLightMatrix(playerX: Float, playerY: Float, playerZ: Float, sunDirX: Float, sunDirY: Float, sunDirZ: Float, halfExtent: Float = 36f) {
        val texelWorld = (halfExtent * 2f) / size.coerceAtLeast(1)
        val snapX = floor(playerX / texelWorld) * texelWorld
        val snapY = floor(playerY / texelWorld) * texelWorld
        val snapZ = floor(playerZ / texelWorld) * texelWorld
        val dist = 56f
        Matrix.setLookAtM(
            lightViewMatrix, 0,
            snapX + sunDirX * dist, snapY + sunDirY * dist, snapZ + sunDirZ * dist,
            snapX, snapY, snapZ,
            0f, 1f, 0f,
        )
        Matrix.orthoM(lightProjMatrix, 0, -halfExtent, halfExtent, -halfExtent, halfExtent, 4f, 130f)
        Matrix.multiplyMM(lightViewProjMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0)
    }

    fun release() {
        if (depthTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(depthTexId), 0)
            depthTexId = 0
        }
        if (fboId != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
            fboId = 0
        }
        size = 0
        isReady = false
    }
}

/**
 * Offscreen full-scene RGBA8 + Depth16 FBO driving real screen-space Post-Processing
 * (Bloom, radial God Rays, FXAA smoothing, dynamic exposure, ACES grading, vignette).
 */
class PostProcessPipeline {
    var fboId: Int = 0
        private set
    var colorTexId: Int = 0
        private set
    var depthRboId: Int = 0
        private set
    var width: Int = 0
        private set
    var height: Int = 0
        private set
    var isReady: Boolean = false
        private set

    val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(6 * 4 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(
                floatArrayOf(
                    // x, y, u, v
                    -1f, -1f, 0f, 0f,
                     1f, -1f, 1f, 0f,
                     1f,  1f, 1f, 1f,
                    -1f, -1f, 0f, 0f,
                     1f,  1f, 1f, 1f,
                    -1f,  1f, 0f, 1f,
                )
            )
            position(0)
        }

    fun ensureSize(w: Int, h: Int): Boolean {
        val tw = w.coerceAtLeast(16)
        val th = h.coerceAtLeast(16)
        if (isReady && width == tw && height == th) return true
        release()
        width = tw
        height = th

        val fboArr = IntArray(1)
        val texArr = IntArray(1)
        val rboArr = IntArray(1)
        GLES20.glGenFramebuffers(1, fboArr, 0)
        GLES20.glGenTextures(1, texArr, 0)
        GLES20.glGenRenderbuffers(1, rboArr, 0)
        fboId = fboArr[0]
        colorTexId = texArr[0]
        depthRboId = rboArr[0]

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, colorTexId)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, width, height, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, depthRboId)
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, width, height)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, colorTexId, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, depthRboId)

        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0)

        isReady = (status == GLES20.GL_FRAMEBUFFER_COMPLETE)
        if (!isReady) release()
        return isReady
    }

    fun release() {
        if (colorTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(colorTexId), 0)
            colorTexId = 0
        }
        if (depthRboId != 0) {
            GLES20.glDeleteRenderbuffers(1, intArrayOf(depthRboId), 0)
            depthRboId = 0
        }
        if (fboId != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
            fboId = 0
        }
        width = 0
        height = 0
        isReady = false
    }
}
