package com.example.minicraft.graphics

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ToolKind
import com.example.minicraft.game.AiState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * ROYO CRAFT ™ v4.0.0 Articulated Voxel Character & Face System.
 * Zero-allocation reusable meshes delivering:
 * - Multi-part 3D Face System (sclera whites, colored irises, dark pupils, blinking eyelids,
 *   expressive brows reacting to AiState, 3D noses/beaks/snouts, mouths & fangs/teeth)
 * - Individual deterministic visual variation per entity id (coat tint, scale, horns, collars)
 * - Breathing idle, head look/glance, walk/run limb swing, flee fear wobble, attack lunge
 * - Grounded translucent Contact Shadow discs under players, creatures & dropped items
 */
object VoxelModels {
    private val cubePosData = floatArrayOf(
        // Front (+Z)
        -0.5f, -0.5f,  0.5f,  0.5f, -0.5f,  0.5f,  0.5f,  0.5f,  0.5f,
        -0.5f, -0.5f,  0.5f,  0.5f,  0.5f,  0.5f, -0.5f,  0.5f,  0.5f,
        // Back (-Z)
         0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f,  0.5f, -0.5f,
         0.5f, -0.5f, -0.5f, -0.5f,  0.5f, -0.5f,  0.5f,  0.5f, -0.5f,
        // Top (+Y)
        -0.5f,  0.5f,  0.5f,  0.5f,  0.5f,  0.5f,  0.5f,  0.5f, -0.5f,
        -0.5f,  0.5f,  0.5f,  0.5f,  0.5f, -0.5f, -0.5f,  0.5f, -0.5f,
        // Bottom (-Y)
        -0.5f, -0.5f, -0.5f,  0.5f, -0.5f, -0.5f,  0.5f, -0.5f,  0.5f,
        -0.5f, -0.5f, -0.5f,  0.5f, -0.5f,  0.5f, -0.5f, -0.5f,  0.5f,
        // Right (+X)
         0.5f, -0.5f,  0.5f,  0.5f, -0.5f, -0.5f,  0.5f,  0.5f, -0.5f,
         0.5f, -0.5f,  0.5f,  0.5f,  0.5f, -0.5f,  0.5f,  0.5f,  0.5f,
        // Left (-X)
        -0.5f, -0.5f, -0.5f, -0.5f, -0.5f,  0.5f, -0.5f,  0.5f,  0.5f,
        -0.5f, -0.5f, -0.5f, -0.5f,  0.5f,  0.5f, -0.5f,  0.5f, -0.5f,
    )

    private val faceShade = floatArrayOf(
        0.92f, // Front (+Z)
        0.84f, // Back (-Z, faces forward in our -Z convention)
        1.00f, // Top
        0.54f, // Bottom
        0.86f, // Right
        0.74f, // Left
    )

    // Pre-built octagonal soft contact shadow disc lying flat on XZ plane
    private val shadowVertCount = 24
    private val shadowPosBuf: FloatBuffer = run {
        val verts = FloatArray(shadowVertCount * 3)
        var off = 0
        for (i in 0 until 8) {
            val a0 = (i * 2.0 * PI / 8.0).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / 8.0).toFloat()
            verts[off++] = 0f; verts[off++] = 0f; verts[off++] = 0f
            verts[off++] = cos(a0) * 0.5f; verts[off++] = 0f; verts[off++] = sin(a0) * 0.5f
            verts[off++] = cos(a1) * 0.5f; verts[off++] = 0f; verts[off++] = sin(a1) * 0.5f
        }
        ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(verts); position(0)
        }
    }
    private val shadowColBuf: FloatBuffer = ByteBuffer.allocateDirect(shadowVertCount * 4 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val shadowColArr = FloatArray(shadowVertCount * 4)

    private val wireData = floatArrayOf(
        0f,0f,0f, 1f,0f,0f,  1f,0f,0f, 1f,0f,1f,  1f,0f,1f, 0f,0f,1f,  0f,0f,1f, 0f,0f,0f,
        0f,1f,0f, 1f,1f,0f,  1f,1f,0f, 1f,1f,1f,  1f,1f,1f, 0f,1f,1f,  0f,1f,1f, 0f,1f,0f,
        0f,0f,0f, 0f,1f,0f,  1f,0f,0f, 1f,1f,0f,  1f,0f,1f, 1f,1f,1f,  0f,0f,1f, 0f,1f,1f,
    )

    private val cubePosBuf: FloatBuffer = ByteBuffer.allocateDirect(cubePosData.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cubePosData); position(0) }

    private val wirePosBuf: FloatBuffer = ByteBuffer.allocateDirect(wireData.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(wireData); position(0) }

    private val scratchColor = FloatArray(36 * 4)
    private val scratchColorBuf: FloatBuffer = ByteBuffer.allocateDirect(36 * 4 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val scratchMat = FloatArray(16)
    private val scratchMvp = FloatArray(16)
    private val scratchBase = FloatArray(16)
    private val scratchVpLocal = FloatArray(16)
    private val scratchHeadMat = FloatArray(16)
    private val scratchHeadVp = FloatArray(16)
    private val scratchHeldModel = FloatArray(16)
    private val scratchHeldVp = FloatArray(16)

    // Deterministic visual trait helper for individual variation inside each species
    fun variantFactor(id: Int, salt: Int = 0): Float {
        var h = id * 374761393 + salt * 668265263
        h = (h xor (h shr 13)) * 1274126177
        h = h xor (h shr 16)
        return ((h and 0xFFFF) / 65535f)
    }

    fun isBlinking(timeSec: Float, seed: Int): Boolean {
        val period = 3.2f + variantFactor(seed, 11) * 2.4f
        val phase = (timeSec + variantFactor(seed, 17) * period) % period
        return phase < 0.14f
    }

    fun drawContactShadow(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        radius: Float,
        alpha: Float = 0.34f,
    ) {
        Matrix.setIdentityM(scratchMat, 0)
        Matrix.translateM(scratchMat, 0, x, y + 0.025f, z)
        Matrix.scaleM(scratchMat, 0, radius * 2f, 1f, radius * 2f)
        Matrix.multiplyMM(scratchMvp, 0, vpMatrix, 0, scratchMat, 0)

        var off = 0
        for (t in 0 until 8) {
            // Center vertex darker than feathered outer rim
            shadowColArr[off++] = 0.02f; shadowColArr[off++] = 0.03f; shadowColArr[off++] = 0.05f; shadowColArr[off++] = alpha
            shadowColArr[off++] = 0.02f; shadowColArr[off++] = 0.03f; shadowColArr[off++] = 0.05f; shadowColArr[off++] = 0f
            shadowColArr[off++] = 0.02f; shadowColArr[off++] = 0.03f; shadowColArr[off++] = 0.05f; shadowColArr[off++] = 0f
        }
        shadowColBuf.position(0)
        shadowColBuf.put(shadowColArr, 0, off)
        shadowColBuf.position(0)

        val mvpLoc = shader.unif("uMvp")
        val posLoc = shader.attr("aPos")
        val colLoc = shader.attr("aColor")

        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, scratchMvp, 0)
        shadowPosBuf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, shadowPosBuf)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, 0, shadowColBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, shadowVertCount)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    fun drawBox(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        pivotOffsetY: Float = 0f,
        ambientMul: Float = 1f,
    ) {
        Matrix.setIdentityM(scratchMat, 0)
        Matrix.translateM(scratchMat, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(scratchMat, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(scratchMat, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(scratchMat, 0, rotZDeg, 0f, 0f, 1f)
        if (pivotOffsetY != 0f) Matrix.translateM(scratchMat, 0, 0f, pivotOffsetY, 0f)
        Matrix.scaleM(scratchMat, 0, sx, sy, sz)
        Matrix.multiplyMM(scratchMvp, 0, vpMatrix, 0, scratchMat, 0)

        val mvpLoc = shader.unif("uMvp")
        val posLoc = shader.attr("aPos")
        val colLoc = shader.attr("aColor")

        var ci = 0
        for (f in 0 until 6) {
            val s = faceShade[f] * ambientMul
            val fr = (r * s).coerceIn(0f, 1f)
            val fg = (g * s).coerceIn(0f, 1f)
            val fb = (b * s).coerceIn(0f, 1f)
            for (v in 0 until 6) {
                scratchColor[ci++] = fr
                scratchColor[ci++] = fg
                scratchColor[ci++] = fb
                scratchColor[ci++] = a
            }
        }
        scratchColorBuf.position(0)
        scratchColorBuf.put(scratchColor, 0, 36 * 4)
        scratchColorBuf.position(0)

        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, scratchMvp, 0)
        cubePosBuf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, cubePosBuf)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, 0, scratchColorBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    /**
     * Reusable 3D Face Rig rendered in head-local space facing -Z:
     * - Sclera whites (unless emissive glow eyes), colored irises, dark pupils shifting with glance
     * - Periodic blinking eyelids matching skin/coat color
     * - Expressive eyebrows reacting to AiState (angry slanted for CHASE/ATTACK, raised worried for FLEE)
     * - Optional 3D nose, mouth & teeth/fangs
     */
    private fun drawDetailedFace(
        shader: ShaderProgram,
        headVp: FloatArray,
        frontZ: Float,
        eyeSpacing: Float,
        eyeY: Float,
        eyeW: Float,
        eyeH: Float,
        irisR: Float, irisG: Float, irisB: Float,
        lidR: Float, lidG: Float, lidB: Float,
        browR: Float, browG: Float, browB: Float,
        blinking: Boolean,
        emissiveEyes: Boolean,
        glanceX: Float,
        aiState: AiState,
        noseColor: FloatArray? = null,
        noseY: Float = eyeY - 0.09f,
        noseSize: Float = 0.08f,
        mouthColor: FloatArray? = null,
        mouthY: Float = eyeY - 0.16f,
        hasTeeth: Boolean = false,
        ambientMul: Float = 1f,
    ) {
        val browTilt = when (aiState) {
            AiState.CHASE, AiState.ATTACK -> 18f
            AiState.FLEE -> -16f
            else -> 0f
        }
        val browLift = when (aiState) {
            AiState.FLEE -> 0.032f
            AiState.CHASE, AiState.ATTACK -> -0.014f
            else -> 0f
        }
        val eyeAmb = if (emissiveEyes) 1f else ambientMul.coerceAtLeast(0.72f)

        // Left & Right Eyes
        for (side in -1..1 step 2) {
            val ex = side * eyeSpacing
            if (blinking) {
                // Closed eyelid bar
                drawBox(shader, headVp, ex, eyeY - eyeH * 0.12f, frontZ - 0.010f, eyeW * 1.15f, eyeH * 0.34f, 0.025f, lidR * 0.85f, lidG * 0.85f, lidB * 0.85f, 1f, ambientMul = ambientMul)
            } else if (emissiveEyes) {
                // Glowing socket + bright iris + core pupil
                drawBox(shader, headVp, ex, eyeY, frontZ - 0.010f, eyeW, eyeH, 0.022f, irisR * 0.65f, irisG * 0.65f, irisB * 0.65f, 1f, ambientMul = 1f)
                drawBox(shader, headVp, ex + glanceX * eyeW * 0.18f, eyeY, frontZ - 0.020f, eyeW * 0.56f, eyeH * 0.72f, 0.020f, irisR, irisG, irisB, 1f, ambientMul = 1f)
                drawBox(shader, headVp, ex + glanceX * eyeW * 0.24f, eyeY, frontZ - 0.028f, eyeW * 0.26f, eyeH * 0.44f, 0.016f, 1f, 1f, 0.96f, 1f, ambientMul = 1f)
            } else {
                // Sclera white
                drawBox(shader, headVp, ex, eyeY, frontZ - 0.010f, eyeW, eyeH, 0.020f, 0.96f, 0.97f, 0.99f, 1f, ambientMul = eyeAmb)
                // Colored iris
                drawBox(shader, headVp, ex + glanceX * eyeW * 0.18f, eyeY, frontZ - 0.019f, eyeW * 0.56f, eyeH * 0.76f, 0.018f, irisR, irisG, irisB, 1f, ambientMul = eyeAmb)
                // Dark pupil
                drawBox(shader, headVp, ex + glanceX * eyeW * 0.22f, eyeY, frontZ - 0.026f, eyeW * 0.30f, eyeH * 0.48f, 0.014f, 0.05f, 0.06f, 0.08f, 1f, ambientMul = 1f)
                // Specular eye glint
                drawBox(shader, headVp, ex - eyeW * 0.14f, eyeY + eyeH * 0.20f, frontZ - 0.030f, eyeW * 0.18f, eyeH * 0.20f, 0.010f, 1f, 1f, 1f, 1f, ambientMul = 1f)
            }
            // Expressive Eyebrow
            drawBox(
                shader, headVp,
                ex, eyeY + eyeH * 0.78f + browLift, frontZ - 0.018f,
                eyeW * 1.24f, (eyeH * 0.34f).coerceAtLeast(0.026f), 0.030f,
                browR, browG, browB, 1f,
                rotZDeg = -side * browTilt,
                ambientMul = ambientMul,
            )
        }

        // Optional 3D Nose
        if (noseColor != null) {
            drawBox(
                shader, headVp, 0f, noseY, frontZ - noseSize * 0.45f,
                noseSize, noseSize * 0.95f, noseSize * 0.85f,
                noseColor[0], noseColor[1], noseColor[2], 1f,
                ambientMul = ambientMul,
            )
        }

        // Optional Mouth & Teeth/Fangs
        if (mouthColor != null) {
            val mw = if (aiState == AiState.ATTACK || aiState == AiState.FLEE) eyeSpacing * 1.55f else eyeSpacing * 1.20f
            val mh = when (aiState) {
                AiState.ATTACK, AiState.FLEE -> 0.062f
                else -> 0.032f
            }
            drawBox(shader, headVp, 0f, mouthY, frontZ - 0.014f, mw, mh, 0.024f, mouthColor[0], mouthColor[1], mouthColor[2], 1f, ambientMul = ambientMul)
            if (hasTeeth) {
                drawBox(shader, headVp, -mw * 0.30f, mouthY + mh * 0.22f, frontZ - 0.024f, 0.034f, 0.036f, 0.018f, 0.96f, 0.95f, 0.90f, 1f, ambientMul = 1f)
                drawBox(shader, headVp,  mw * 0.30f, mouthY + mh * 0.22f, frontZ - 0.024f, 0.034f, 0.036f, 0.018f, 0.96f, 0.95f, 0.90f, 1f, ambientMul = 1f)
            }
        }
    }

    private fun pushHeadVp(baseVp: FloatArray, hx: Float, hy: Float, hz: Float, yawDeg: Float, pitchDeg: Float = 0f): FloatArray {
        Matrix.setIdentityM(scratchHeadMat, 0)
        Matrix.translateM(scratchHeadMat, 0, hx, hy, hz)
        if (yawDeg != 0f) Matrix.rotateM(scratchHeadMat, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(scratchHeadMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.multiplyMM(scratchHeadVp, 0, baseVp, 0, scratchHeadMat, 0)
        return scratchHeadVp
    }

    fun drawWireBox(shader: ShaderProgram, vpMatrix: FloatArray, bx: Int, by: Int, bz: Int, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(scratchMat, 0)
        Matrix.translateM(scratchMat, 0, bx - 0.01f, by - 0.01f, bz - 0.01f)
        Matrix.scaleM(scratchMat, 0, 1.02f, 1.02f, 1.02f)
        Matrix.multiplyMM(scratchMvp, 0, vpMatrix, 0, scratchMat, 0)

        val mvpLoc = shader.unif("uMvp")
        val posLoc = shader.attr("aPos")
        val colLoc = shader.attr("aColor")

        var ci = 0
        for (v in 0 until 24) {
            scratchColor[ci++] = r
            scratchColor[ci++] = g
            scratchColor[ci++] = b
            scratchColor[ci++] = 0.95f
        }
        scratchColorBuf.position(0)
        scratchColorBuf.put(scratchColor, 0, 24 * 4)
        scratchColorBuf.position(0)

        GLES20.glLineWidth(3.5f)
        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, scratchMvp, 0)
        wirePosBuf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, wirePosBuf)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, 0, scratchColorBuf)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
    }

    fun drawPlayer(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        px: Float, py: Float, pz: Float,
        yawDeg: Float,
        walkPhase: Float,
        swingProgress: Float,
        isCrouching: Boolean,
        ambientMul: Float,
        heldItem: ItemType? = null,
        tunicColor: FloatArray? = null,
        timeSec: Float = 0f,
    ) {
        val legSwing = sin(walkPhase) * 28f
        val armSwing = sin(walkPhase) * 24f + sin(swingProgress * PI).toFloat() * -58f
        val breathe = sin(timeSec * 2.4f) * 0.018f
        val crouchY = if (isCrouching) -0.18f else 0f

        drawContactShadow(shader, vpMatrix, px, py, pz, radius = 0.46f, alpha = 0.36f)

        Matrix.setIdentityM(scratchBase, 0)
        Matrix.translateM(scratchBase, 0, px, py + crouchY, pz)
        Matrix.rotateM(scratchBase, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(scratchVpLocal, 0, vpMatrix, 0, scratchBase, 0)
        val vpLocal = scratchVpLocal
        val tr = tunicColor?.get(0) ?: 0.12f
        val tg = tunicColor?.get(1) ?: 0.68f
        val tb = tunicColor?.get(2) ?: 0.64f

        // Articulated Legs + Dark Leather Boots
        for (side in -1..1 step 2) {
            val lRot = if (side < 0) legSwing else -legSwing
            drawBox(shader, vpLocal, side * 0.13f, 0.72f, 0f, 0.22f, 0.54f, 0.22f, 0.16f, 0.24f, 0.36f, 1f, rotXDeg = lRot, pivotOffsetY = -0.27f, ambientMul = ambientMul)
            drawBox(shader, vpLocal, side * 0.13f, 0.72f, 0f, 0.24f, 0.22f, 0.25f, 0.14f, 0.10f, 0.08f, 1f, rotXDeg = lRot, pivotOffsetY = -0.60f, ambientMul = ambientMul)
        }
        // Layered Torso + Chest Emblem + Belt + Golden Buckle
        drawBox(shader, vpLocal, 0f, 1.08f + breathe, 0f, 0.50f, 0.72f, 0.28f, tr, tg, tb, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, 0f, 1.18f + breathe, -0.15f, 0.24f, 0.24f, 0.04f, tr * 0.72f, tg * 1.15f, tb * 1.18f, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, 0f, 0.79f, 0f, 0.53f, 0.11f, 0.31f, 0.24f, 0.16f, 0.10f, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, 0f, 0.79f, -0.16f, 0.13f, 0.10f, 0.04f, 0.98f, 0.74f, 0.22f, 1f, ambientMul = 1f)

        // Flowing explorer cloak/cape on the back (+Z)
        val capeWave = 10f + abs(sin(walkPhase)) * 18f + sin(timeSec * 3.1f) * 5f
        drawBox(shader, vpLocal, 0f, 1.38f + breathe, 0.18f, 0.44f, 0.74f, 0.05f, tr * 0.48f, tg * 0.42f, tb * 0.55f, 1f, rotXDeg = capeWave, pivotOffsetY = -0.37f, ambientMul = ambientMul)

        // Shoulder Pauldrons & Arms with rolled cuffs
        for (side in -1..1 step 2) {
            val aRot = if (side < 0) -armSwing else armSwing
            drawBox(shader, vpLocal, side * 0.36f, 1.38f + breathe, 0f, 0.24f, 0.24f, 0.24f, tr * 0.85f, tg * 0.85f, tb * 0.90f, 1f, rotXDeg = aRot, pivotOffsetY = -0.06f, ambientMul = ambientMul)
            drawBox(shader, vpLocal, side * 0.36f, 1.38f + breathe, 0f, 0.20f, 0.52f, 0.20f, 0.92f, 0.73f, 0.56f, 1f, rotXDeg = aRot, pivotOffsetY = -0.38f, ambientMul = ambientMul)
        }

        // Articulated Head with layered hair, ears & detailed blinking 3D face
        val headVp = pushHeadVp(vpLocal, 0f, 1.66f + breathe, 0f, yawDeg = sin(timeSec * 0.9f) * 7f, pitchDeg = sin(timeSec * 1.4f) * 3f)
        drawBox(shader, headVp, 0f, 0f, 0f, 0.48f, 0.48f, 0.48f, 0.94f, 0.75f, 0.58f, 1f, ambientMul = ambientMul)
        // Layered Hair Crown + Side Locks
        drawBox(shader, headVp, 0f, 0.20f, 0.01f, 0.52f, 0.14f, 0.52f, 0.20f, 0.13f, 0.09f, 1f, ambientMul = ambientMul)
        drawBox(shader, headVp, 0f, 0.04f, 0.23f, 0.50f, 0.34f, 0.08f, 0.20f, 0.13f, 0.09f, 1f, ambientMul = ambientMul)
        drawBox(shader, headVp, -0.25f, 0f, 0f, 0.04f, 0.10f, 0.10f, 0.88f, 0.68f, 0.52f, 1f, ambientMul = ambientMul)
        drawBox(shader, headVp,  0.25f, 0f, 0f, 0.04f, 0.10f, 0.10f, 0.88f, 0.68f, 0.52f, 1f, ambientMul = ambientMul)

        drawDetailedFace(
            shader, headVp,
            frontZ = -0.24f,
            eyeSpacing = 0.115f, eyeY = 0.02f, eyeW = 0.10f, eyeH = 0.082f,
            irisR = 0.12f, irisG = 0.78f, irisB = 0.92f,
            lidR = 0.94f, lidG = 0.75f, lidB = 0.58f,
            browR = 0.18f, browG = 0.12f, browB = 0.08f,
            blinking = isBlinking(timeSec, 1),
            emissiveEyes = false,
            glanceX = sin(timeSec * 0.7f) * 0.4f,
            aiState = AiState.IDLE,
            noseColor = floatArrayOf(0.86f, 0.66f, 0.48f),
            noseY = -0.055f, noseSize = 0.068f,
            mouthColor = floatArrayOf(0.58f, 0.30f, 0.28f),
            mouthY = -0.145f,
            ambientMul = ambientMul,
        )

        if (heldItem != null) {
            val rgb = colorToFloats(heldItem.colorHex)
            drawBox(shader, vpLocal, 0.36f, 0.96f + breathe, -0.32f, 0.24f, 0.24f, 0.24f, rgb[0], rgb[1], rgb[2], 1f, ambientMul = if (heldItem == ItemType.TORCH) 1f else ambientMul)
        }
    }

    fun drawEntity(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        kind: EntityKind,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        animPhase: Float,
        ambientMul: Float,
        entityId: Int = 1,
        aiState: AiState = AiState.IDLE,
        timeSec: Float = 0f,
    ) {
        val vTint = 0.88f + variantFactor(entityId, 3) * 0.24f
        val vScale = 0.92f + variantFactor(entityId, 7) * 0.16f
        val fearShake = if (aiState == AiState.FLEE) sin(timeSec * 28f + entityId) * 0.035f else 0f
        val breath = sin(timeSec * 2.2f + entityId * 1.1f) * 0.018f
        val headLookYaw = sin(timeSec * 0.8f + entityId * 1.7f) * 14f
        val glanceX = sin(timeSec * 1.1f + entityId * 2.3f) * 0.55f
        val blink = isBlinking(timeSec, entityId)

        val shadowRad = when (kind) {
            EntityKind.OBSIDIAN_WARDEN -> 1.05f
            EntityKind.HORSE -> 0.72f
            EntityKind.COW, EntityKind.CAVE_CREATURE -> 0.62f
            EntityKind.CHICKEN -> 0.28f
            else -> 0.44f
        } * vScale
        drawContactShadow(shader, vpMatrix, x, y, z, shadowRad, alpha = 0.35f)

        Matrix.setIdentityM(scratchBase, 0)
        Matrix.translateM(scratchBase, 0, x + fearShake, y, z)
        Matrix.rotateM(scratchBase, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(scratchBase, 0, vScale, vScale, vScale)
        Matrix.multiplyMM(scratchVpLocal, 0, vpMatrix, 0, scratchBase, 0)
        val vpLocal = scratchVpLocal

        val leg = sin(animPhase) * (if (aiState == AiState.CHASE || aiState == AiState.FLEE) 36f else 24f)
        val tailWag = sin(timeSec * 5.2f + entityId) * 20f

        when (kind) {
            EntityKind.COW -> {
                val br = (0.42f * vTint).coerceIn(0f, 1f)
                val bg = (0.31f * vTint).coerceIn(0f, 1f)
                val bb = (0.22f * vTint).coerceIn(0f, 1f)
                // Body + Patchwork Spots + Udder + Wagging Tail
                drawBox(shader, vpLocal, 0f, 0.74f + breath, 0f, 0.72f, 0.58f, 1.16f, br, bg, bb, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0.16f, 0.90f + breath, -0.18f, 0.42f, 0.28f, 0.46f, 0.94f, 0.93f, 0.90f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.22f, 0.72f + breath, 0.28f, 0.30f, 0.36f, 0.34f, 0.92f, 0.90f, 0.86f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.42f, 0.22f, 0.30f, 0.12f, 0.26f, 0.96f, 0.70f, 0.74f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.82f, 0.62f, 0.08f, 0.38f, 0.08f, br * 0.7f, bg * 0.7f, bb * 0.7f, 1f, rotXDeg = 25f, rotZDeg = tailWag, pivotOffsetY = -0.18f, ambientMul = ambientMul)
                // Hooved legs
                drawQuadLegs(shader, vpLocal, 0.25f, 0.42f, 0.46f, 0.18f, 0.90f, 0.88f, 0.84f, 0.18f, 0.16f, 0.16f, leg, ambientMul)
                // Detailed Head + Snout + Nostrils + Horns + Ears
                val headVp = pushHeadVp(vpLocal, 0f, 0.96f + breath, -0.68f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.48f, 0.46f, 0.46f, 0.94f, 0.92f, 0.88f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, -0.10f, -0.27f, 0.34f, 0.18f, 0.16f, 0.94f, 0.72f, 0.76f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, -0.08f, -0.09f, -0.36f, 0.05f, 0.05f, 0.03f, 0.28f, 0.18f, 0.20f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp,  0.08f, -0.09f, -0.36f, 0.05f, 0.05f, 0.03f, 0.28f, 0.18f, 0.20f, 1f, ambientMul = ambientMul)
                // Curved horns & side ears
                for (s in -1..1 step 2) {
                    drawBox(shader, headVp, s * 0.22f, 0.27f, -0.02f, 0.09f, 0.18f, 0.09f, 0.86f, 0.82f, 0.72f, 1f, rotZDeg = s * -22f, ambientMul = ambientMul)
                    drawBox(shader, headVp, s * 0.30f, 0.10f, 0.04f, 0.14f, 0.09f, 0.07f, br, bg, bb, 1f, rotZDeg = s * 18f, ambientMul = ambientMul)
                }
                drawDetailedFace(
                    shader, headVp, -0.23f, 0.13f, 0.07f, 0.10f, 0.08f,
                    0.22f, 0.16f, 0.10f, 0.94f, 0.92f, 0.88f, 0.34f, 0.24f, 0.16f,
                    blink, false, glanceX, aiState, ambientMul = ambientMul,
                )
            }

            EntityKind.SHEEP -> {
                val woolR = (0.94f * (0.94f + variantFactor(entityId, 5) * 0.08f)).coerceIn(0f, 1f)
                val woolG = (0.92f * (0.90f + variantFactor(entityId, 9) * 0.10f)).coerceIn(0f, 1f)
                val woolB = (0.88f * (0.86f + variantFactor(entityId, 13) * 0.12f)).coerceIn(0f, 1f)
                // Fluffy outer wool coat + inner core + stub tail
                drawBox(shader, vpLocal, 0f, 0.72f + breath, 0f, 0.74f, 0.62f, 1.02f, woolR, woolG, woolB, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.98f + breath, -0.05f, 0.64f, 0.14f, 0.86f, woolR * 0.96f, woolG * 0.96f, woolB * 0.96f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.76f, 0.56f, 0.20f, 0.20f, 0.16f, woolR, woolG, woolB, 1f, ambientMul = ambientMul)
                drawQuadLegs(shader, vpLocal, 0.22f, 0.42f, 0.34f, 0.16f, 0.68f, 0.60f, 0.54f, 0.22f, 0.20f, 0.20f, leg, ambientMul)
                // Head with wool puff + floppy ears
                val headVp = pushHeadVp(vpLocal, 0f, 0.92f + breath, -0.58f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.38f, 0.38f, 0.44f, 0.76f, 0.68f, 0.62f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, 0.20f, 0.04f, 0.42f, 0.14f, 0.38f, woolR, woolG, woolB, 1f, ambientMul = ambientMul)
                for (s in -1..1 step 2) {
                    drawBox(shader, headVp, s * 0.24f, 0.05f, 0.02f, 0.13f, 0.08f, 0.08f, 0.66f, 0.58f, 0.54f, 1f, rotZDeg = s * 32f, ambientMul = ambientMul)
                }
                drawDetailedFace(
                    shader, headVp, -0.22f, 0.11f, 0.05f, 0.09f, 0.075f,
                    0.18f, 0.18f, 0.14f, 0.76f, 0.68f, 0.62f, 0.52f, 0.46f, 0.42f,
                    blink, false, glanceX, aiState,
                    noseColor = floatArrayOf(0.86f, 0.62f, 0.64f), noseY = -0.07f, noseSize = 0.08f,
                    mouthColor = floatArrayOf(0.32f, 0.22f, 0.24f), mouthY = -0.14f,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.PIG -> {
                val pr = (0.95f * vTint).coerceIn(0f, 1f)
                val pg = (0.60f * vTint).coerceIn(0f, 1f)
                val pb = (0.66f * vTint).coerceIn(0f, 1f)
                drawBox(shader, vpLocal, 0f, 0.60f + breath, 0f, 0.64f, 0.50f, 0.94f, pr, pg, pb, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.66f, 0.50f, 0.10f, 0.10f, 0.12f, pr * 0.9f, pg * 0.9f, pb * 0.9f, 1f, rotZDeg = tailWag, ambientMul = ambientMul)
                drawQuadLegs(shader, vpLocal, 0.22f, 0.36f, 0.34f, 0.17f, pr * 0.94f, pg * 0.92f, pb * 0.92f, 0.44f, 0.28f, 0.28f, leg, ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 0.76f + breath, -0.56f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.42f, 0.40f, 0.40f, pr, pg, pb, 1f, ambientMul = ambientMul)
                // Big snout + nostrils
                drawBox(shader, headVp, 0f, -0.07f, -0.25f, 0.24f, 0.16f, 0.14f, 0.98f, 0.74f, 0.78f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, -0.06f, -0.06f, -0.33f, 0.045f, 0.05f, 0.025f, 0.36f, 0.16f, 0.20f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp,  0.06f, -0.06f, -0.33f, 0.045f, 0.05f, 0.025f, 0.36f, 0.16f, 0.20f, 1f, ambientMul = ambientMul)
                for (s in -1..1 step 2) {
                    drawBox(shader, headVp, s * 0.20f, 0.18f, -0.04f, 0.12f, 0.11f, 0.06f, pr * 0.92f, pg * 0.90f, pb * 0.90f, 1f, rotZDeg = s * 20f, ambientMul = ambientMul)
                }
                drawDetailedFace(
                    shader, headVp, -0.20f, 0.12f, 0.07f, 0.09f, 0.075f,
                    0.18f, 0.14f, 0.16f, pr, pg, pb, 0.62f, 0.34f, 0.38f,
                    blink, false, glanceX, aiState, ambientMul = ambientMul,
                )
            }

            EntityKind.CHICKEN -> {
                val wingFlap = if (aiState == AiState.FLEE) sin(timeSec * 24f) * 48f else sin(timeSec * 3f + entityId) * 6f
                drawBox(shader, vpLocal, 0f, 0.44f + breath, 0f, 0.42f, 0.38f, 0.50f, 0.97f, 0.97f, 0.96f, 1f, ambientMul = ambientMul)
                // Wings + Tail feathers
                drawBox(shader, vpLocal, -0.23f, 0.48f, 0.02f, 0.07f, 0.22f, 0.36f, 0.90f, 0.90f, 0.92f, 1f, rotZDeg = -wingFlap, pivotOffsetY = -0.08f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.23f, 0.48f, 0.02f, 0.07f, 0.22f, 0.36f, 0.90f, 0.90f, 0.92f, 1f, rotZDeg = wingFlap, pivotOffsetY = -0.08f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.56f, 0.28f, 0.20f, 0.20f, 0.14f, 0.92f, 0.92f, 0.90f, 1f, rotXDeg = -25f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.10f, 0.24f, 0f, 0.06f, 0.24f, 0.06f, 0.96f, 0.72f, 0.18f, 1f, rotXDeg = leg, pivotOffsetY = -0.12f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.10f, 0.24f, 0f, 0.06f, 0.24f, 0.06f, 0.96f, 0.72f, 0.18f, 1f, rotXDeg = -leg, pivotOffsetY = -0.12f, ambientMul = ambientMul)
                // Head + Red Comb + Yellow 3D Beak + Red Wattle
                val headVp = pushHeadVp(vpLocal, 0f, 0.72f + breath, -0.22f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.28f, 0.28f, 0.28f, 0.97f, 0.97f, 0.96f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, 0.18f, -0.02f, 0.07f, 0.12f, 0.20f, 0.92f, 0.16f, 0.20f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, -0.04f, -0.20f, 0.13f, 0.07f, 0.16f, 0.98f, 0.76f, 0.16f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, -0.11f, -0.17f, 0.08f, 0.09f, 0.08f, 0.92f, 0.16f, 0.20f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.14f, 0.08f, 0.05f, 0.065f, 0.065f,
                    0.08f, 0.08f, 0.10f, 0.97f, 0.97f, 0.96f, 0.85f, 0.22f, 0.20f,
                    blink, false, glanceX, aiState, ambientMul = ambientMul,
                )
            }

            EntityKind.WOLF -> {
                val wr = (0.72f * vTint).coerceIn(0f, 1f)
                val wg = (0.75f * vTint).coerceIn(0f, 1f)
                val wb = (0.78f * vTint).coerceIn(0f, 1f)
                drawBox(shader, vpLocal, 0f, 0.62f + breath, 0f, 0.48f, 0.42f, 0.88f, wr, wg, wb, 1f, ambientMul = ambientMul)
                // Neck mane ruff + Collar accent
                drawBox(shader, vpLocal, 0f, 0.68f + breath, -0.34f, 0.56f, 0.48f, 0.30f, wr * 0.88f, wg * 0.90f, wb * 0.92f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.68f + breath, -0.44f, 0.52f, 0.12f, 0.10f, 0.92f, 0.24f, 0.26f, 1f, ambientMul = 1f)
                // Bushy swaying tail
                drawBox(shader, vpLocal, 0f, 0.72f, 0.58f, 0.14f, 0.14f, 0.44f, wr * 0.82f, wg * 0.84f, wb * 0.86f, 1f, rotXDeg = -22f, rotZDeg = tailWag, ambientMul = ambientMul)
                drawQuadLegs(shader, vpLocal, 0.16f, 0.42f, 0.30f, 0.13f, wr * 0.86f, wg * 0.88f, wb * 0.90f, 0.26f, 0.28f, 0.32f, leg, ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 0.78f + breath, -0.60f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.40f, 0.36f, 0.38f, wr, wg, wb, 1f, ambientMul = ambientMul)
                // Pointed Ears + Snout
                for (s in -1..1 step 2) {
                    drawBox(shader, headVp, s * 0.14f, 0.24f, 0.04f, 0.11f, 0.14f, 0.07f, wr * 0.8f, wg * 0.8f, wb * 0.82f, 1f, ambientMul = ambientMul)
                }
                drawBox(shader, headVp, 0f, -0.06f, -0.26f, 0.20f, 0.14f, 0.20f, wr * 0.92f, wg * 0.92f, wb * 0.94f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.19f, 0.11f, 0.06f, 0.085f, 0.07f,
                    0.96f, 0.74f, 0.18f, wr, wg, wb, 0.30f, 0.32f, 0.36f,
                    blink, aiState == AiState.CHASE || aiState == AiState.ATTACK, glanceX, aiState,
                    noseColor = floatArrayOf(0.10f, 0.10f, 0.12f), noseY = -0.02f, noseSize = 0.075f,
                    mouthColor = floatArrayOf(0.32f, 0.10f, 0.12f), mouthY = -0.11f,
                    hasTeeth = aiState == AiState.CHASE || aiState == AiState.ATTACK,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.HORSE -> {
                val hr = (0.58f * vTint).coerceIn(0f, 1f)
                val hg = (0.35f * vTint).coerceIn(0f, 1f)
                val hb = (0.20f * vTint).coerceIn(0f, 1f)
                drawBox(shader, vpLocal, 0f, 1.04f + breath, 0f, 0.68f, 0.62f, 1.38f, hr, hg, hb, 1f, ambientMul = ambientMul)
                // Neck + flowing mane + tail
                drawBox(shader, vpLocal, 0f, 1.48f + breath, -0.58f, 0.34f, 0.68f, 0.36f, hr * 0.94f, hg * 0.92f, hb * 0.92f, 1f, rotXDeg = -18f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.54f + breath, -0.38f, 0.10f, 0.62f, 0.14f, 0.18f, 0.11f, 0.07f, 1f, rotXDeg = -18f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.98f, 0.78f, 0.14f, 0.54f, 0.14f, 0.18f, 0.11f, 0.07f, 1f, rotXDeg = 18f, rotZDeg = tailWag * 0.6f, ambientMul = ambientMul)
                drawQuadLegs(shader, vpLocal, 0.23f, 0.78f, 0.52f, 0.18f, hr * 0.90f, hg * 0.88f, hb * 0.86f, 0.16f, 0.12f, 0.10f, leg, ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 1.82f + breath, -0.82f, headLookYaw, pitchDeg = 12f)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.36f, 0.36f, 0.56f, hr, hg, hb, 1f, ambientMul = ambientMul)
                for (s in -1..1 step 2) {
                    drawBox(shader, headVp, s * 0.13f, 0.24f, 0.12f, 0.08f, 0.16f, 0.08f, hr * 0.85f, hg * 0.82f, hb * 0.80f, 1f, ambientMul = ambientMul)
                }
                drawDetailedFace(
                    shader, headVp, -0.28f, 0.10f, 0.05f, 0.08f, 0.07f,
                    0.18f, 0.12f, 0.08f, hr, hg, hb, 0.22f, 0.14f, 0.08f,
                    blink, false, glanceX, aiState,
                    noseColor = floatArrayOf(0.22f, 0.16f, 0.14f), noseY = -0.06f, noseSize = 0.09f,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.VILLAGER -> {
                val robeR = (0.48f * vTint).coerceIn(0f, 1f)
                val robeG = (0.28f + variantFactor(entityId, 5) * 0.16f).coerceIn(0f, 1f)
                val robeB = (0.18f + variantFactor(entityId, 9) * 0.18f).coerceIn(0f, 1f)
                drawBox(shader, vpLocal, 0f, 0.90f + breath, 0f, 0.56f, 1.12f, 0.34f, robeR, robeG, robeB, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.05f + breath, -0.18f, 0.46f, 0.24f, 0.18f, robeR * 0.8f, robeG * 0.8f, robeB * 0.8f, 1f, ambientMul = ambientMul)
                // Emerald trader emblem
                drawBox(shader, vpLocal, 0f, 1.05f + breath, -0.28f, 0.12f, 0.12f, 0.04f, 0.22f, 0.90f, 0.42f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.13f, 0.32f, 0f, 0.20f, 0.64f, 0.20f, 0.36f, 0.22f, 0.14f, 1f, rotXDeg = leg * 0.45f, pivotOffsetY = -0.32f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.13f, 0.32f, 0f, 0.20f, 0.64f, 0.20f, 0.36f, 0.22f, 0.14f, 1f, rotXDeg = -leg * 0.45f, pivotOffsetY = -0.32f, ambientMul = ambientMul)
                // Head + Merchant brim hat + iconic nose + bushy eyebrows
                val headVp = pushHeadVp(vpLocal, 0f, 1.72f + breath, 0f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.46f, 0.52f, 0.46f, 0.88f, 0.68f, 0.50f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, 0.28f, 0f, 0.60f, 0.08f, 0.60f, 0.95f, 0.72f, 0.22f, 1f, ambientMul = ambientMul)
                drawBox(shader, headVp, 0f, 0.36f, 0f, 0.44f, 0.14f, 0.44f, 0.22f, 0.58f, 0.32f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.23f, 0.11f, 0.06f, 0.09f, 0.075f,
                    0.16f, 0.52f, 0.28f, 0.88f, 0.68f, 0.50f, 0.30f, 0.20f, 0.12f,
                    blink, false, glanceX, aiState,
                    noseColor = floatArrayOf(0.82f, 0.60f, 0.44f), noseY = -0.06f, noseSize = 0.11f,
                    mouthColor = floatArrayOf(0.46f, 0.26f, 0.20f), mouthY = -0.17f,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.NIGHT_CRAWLER -> {
                drawBox(shader, vpLocal, 0f, 1.05f + breath, 0f, 0.52f, 0.95f, 0.36f, 0.12f, 0.46f, 0.28f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.05f + breath, -0.19f, 0.36f, 0.52f, 0.05f, 0.22f, 0.72f, 0.42f, 1f, ambientMul = ambientMul)
                for (s in -1..1 step 2) {
                    drawBox(shader, vpLocal, s * 0.18f, 0.56f, 0f, 0.22f, 0.56f, 0.22f, 0.10f, 0.38f, 0.22f, 1f, rotXDeg = s * leg, pivotOffsetY = -0.28f, ambientMul = ambientMul)
                }
                val headVp = pushHeadVp(vpLocal, 0f, 1.72f + breath, 0f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.54f, 0.50f, 0.50f, 0.16f, 0.58f, 0.32f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.25f, 0.13f, 0.06f, 0.12f, 0.10f,
                    0.42f, 1f, 0.62f, 0.16f, 0.58f, 0.32f, 0.06f, 0.22f, 0.12f,
                    blink, true, glanceX, if (aiState == AiState.IDLE) AiState.CHASE else aiState,
                    mouthColor = floatArrayOf(0.05f, 0.16f, 0.08f), mouthY = -0.12f, hasTeeth = true,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.SHADOW_MONSTER -> {
                val attackLean = if (aiState == AiState.ATTACK) -14f else 0f
                drawBox(shader, vpLocal, 0f, 1.45f + breath, 0f, 0.50f, 0.90f, 0.28f, 0.08f, 0.07f, 0.14f, 1f, rotXDeg = attackLean, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.36f, 1.55f, 0f, 0.14f, 1.15f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = -leg, pivotOffsetY = -0.55f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.36f, 1.55f, 0f, 0.14f, 1.15f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = leg, pivotOffsetY = -0.55f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.14f, 1.0f, 0f, 0.14f, 1.0f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = leg, pivotOffsetY = -0.5f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.14f, 1.0f, 0f, 0.14f, 1.0f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = -leg, pivotOffsetY = -0.5f, ambientMul = ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 2.15f + breath, 0f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.48f, 0.48f, 0.48f, 0.10f, 0.08f, 0.18f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.24f, 0.12f, 0.04f, 0.13f, 0.08f,
                    0.94f, 0.24f, 1.0f, 0.10f, 0.08f, 0.18f, 0.34f, 0.12f, 0.46f,
                    false, true, glanceX, AiState.CHASE,
                    mouthColor = floatArrayOf(0.55f, 0.08f, 0.72f), mouthY = -0.12f, hasTeeth = true,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.SKELETON -> {
                drawBox(shader, vpLocal, 0f, 1.12f + breath, 0f, 0.40f, 0.64f, 0.20f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                // Dark gaps simulating ribcage stripes
                drawBox(shader, vpLocal, 0f, 1.24f + breath, -0.11f, 0.34f, 0.06f, 0.03f, 0.24f, 0.24f, 0.26f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.08f + breath, -0.11f, 0.34f, 0.06f, 0.03f, 0.24f, 0.24f, 0.26f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.32f, 1.32f, -0.22f, 0.13f, 0.13f, 0.56f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.32f, 1.32f, -0.22f, 0.13f, 0.13f, 0.56f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.13f, 0.72f, 0f, 0.13f, 0.72f, 0.13f, 0.84f, 0.82f, 0.76f, 1f, rotXDeg = leg, pivotOffsetY = -0.36f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.13f, 0.72f, 0f, 0.13f, 0.72f, 0.13f, 0.84f, 0.82f, 0.76f, 1f, rotXDeg = -leg, pivotOffsetY = -0.36f, ambientMul = ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 1.66f + breath, 0f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.44f, 0.44f, 0.44f, 0.92f, 0.90f, 0.84f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.22f, 0.11f, 0.04f, 0.10f, 0.09f,
                    0.96f, 0.25f, 0.18f, 0.92f, 0.90f, 0.84f, 0.55f, 0.52f, 0.48f,
                    false, true, glanceX, aiState,
                    noseColor = floatArrayOf(0.14f, 0.14f, 0.16f), noseY = -0.05f, noseSize = 0.06f,
                    mouthColor = floatArrayOf(0.18f, 0.18f, 0.20f), mouthY = -0.14f, hasTeeth = true,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.CAVE_CREATURE -> {
                drawBox(shader, vpLocal, 0f, 0.65f + breath, 0f, 0.90f, 0.56f, 0.86f, 0.36f, 0.33f, 0.38f, 1f, ambientMul = ambientMul)
                // Crystal dorsal spikes
                drawBox(shader, vpLocal, -0.18f, 1.02f + breath, 0.10f, 0.16f, 0.26f, 0.16f, 1.0f, 0.64f, 0.16f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.20f, 0.98f + breath, -0.14f, 0.14f, 0.20f, 0.14f, 1.0f, 0.72f, 0.24f, 1f, ambientMul = 1f)
                drawQuadLegs(shader, vpLocal, 0.34f, 0.38f, 0.25f, 0.20f, 0.26f, 0.24f, 0.28f, 0.14f, 0.12f, 0.16f, leg, ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 0.82f + breath, -0.52f, headLookYaw)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.56f, 0.44f, 0.42f, 0.44f, 0.40f, 0.46f, 1f, ambientMul = ambientMul)
                drawDetailedFace(
                    shader, headVp, -0.21f, 0.14f, 0.06f, 0.12f, 0.085f,
                    1.0f, 0.62f, 0.12f, 0.44f, 0.40f, 0.46f, 0.22f, 0.18f, 0.24f,
                    blink, true, glanceX, AiState.CHASE,
                    mouthColor = floatArrayOf(0.16f, 0.10f, 0.10f), mouthY = -0.11f, hasTeeth = true,
                    ambientMul = ambientMul,
                )
            }

            EntityKind.OBSIDIAN_WARDEN -> {
                val pulse = 0.85f + 0.15f * sin(timeSec * 4.5f)
                drawBox(shader, vpLocal, 0f, 1.75f + breath * 1.6f, 0f, 1.28f, 1.45f, 0.72f, 0.18f, 0.10f, 0.26f, 1f, ambientMul = ambientMul)
                // Glowing pulsing crimson core
                drawBox(shader, vpLocal, 0f, 1.80f + breath * 1.6f, -0.39f, 0.46f * pulse, 0.46f * pulse, 0.09f, 1.0f, 0.18f, 0.42f, 1f, ambientMul = 1f)
                // Golden-rimmed Shoulder Pauldrons
                drawBox(shader, vpLocal, -0.82f, 2.38f, 0f, 0.48f, 0.34f, 0.58f, 0.26f, 0.14f, 0.36f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.82f, 2.38f, 0f, 0.48f, 0.34f, 0.58f, 0.26f, 0.14f, 0.36f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.84f, 1.75f, 0f, 0.36f, 1.45f, 0.36f, 0.22f, 0.12f, 0.32f, 1f, rotXDeg = -leg, pivotOffsetY = -0.65f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.84f, 1.75f, 0f, 0.36f, 1.45f, 0.36f, 0.22f, 0.12f, 0.32f, 1f, rotXDeg = leg, pivotOffsetY = -0.65f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.34f, 0.95f, 0f, 0.40f, 1.05f, 0.40f, 0.14f, 0.08f, 0.20f, 1f, rotXDeg = leg * 0.7f, pivotOffsetY = -0.52f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.34f, 0.95f, 0f, 0.40f, 1.05f, 0.40f, 0.14f, 0.08f, 0.20f, 1f, rotXDeg = -leg * 0.7f, pivotOffsetY = -0.52f, ambientMul = ambientMul)
                val headVp = pushHeadVp(vpLocal, 0f, 2.86f + breath * 1.6f, 0f, headLookYaw * 0.6f)
                drawBox(shader, headVp, 0f, 0f, 0f, 0.88f, 0.78f, 0.76f, 0.14f, 0.08f, 0.22f, 1f, ambientMul = ambientMul)
                // Royal Horned Crown
                drawBox(shader, headVp, -0.50f, 0.48f, 0f, 0.20f, 0.56f, 0.20f, 1.0f, 0.74f, 0.22f, 1f, rotZDeg = 18f, ambientMul = 1f)
                drawBox(shader, headVp,  0.50f, 0.48f, 0f, 0.20f, 0.56f, 0.20f, 1.0f, 0.74f, 0.22f, 1f, rotZDeg = -18f, ambientMul = 1f)
                drawBox(shader, headVp, 0f, 0.52f, -0.05f, 0.18f, 0.30f, 0.14f, 1.0f, 0.22f, 0.44f, 1f, ambientMul = 1f)
                drawDetailedFace(
                    shader, headVp, -0.38f, 0.22f, 0.05f, 0.20f, 0.13f,
                    1.0f, 0.18f, 0.42f, 0.14f, 0.08f, 0.22f, 1.0f, 0.72f, 0.20f,
                    false, true, glanceX, AiState.ATTACK,
                    mouthColor = floatArrayOf(0.45f, 0.06f, 0.18f), mouthY = -0.20f, hasTeeth = true,
                    ambientMul = ambientMul,
                )
            }
        }
    }

    private fun drawQuadLegs(
        shader: ShaderProgram,
        vpLocal: FloatArray,
        lx: Float, legH: Float, lz: Float, legW: Float,
        r: Float, g: Float, b: Float,
        hr: Float, hg: Float, hb: Float,
        legDeg: Float,
        ambientMul: Float,
    ) {
        val upperH = legH * 0.76f
        val hoofH = legH * 0.26f
        for (i in 0 until 4) {
            val sx = if (i % 2 == 0) -lx else lx
            val sz = if (i < 2) -lz else lz
            val rot = if (i == 0 || i == 3) legDeg else -legDeg
            drawBox(shader, vpLocal, sx, legH, sz, legW, upperH, legW, r, g, b, 1f, rotXDeg = rot, pivotOffsetY = -upperH * 0.5f, ambientMul = ambientMul)
            drawBox(shader, vpLocal, sx, legH, sz, legW * 1.08f, hoofH, legW * 1.08f, hr, hg, hb, 1f, rotXDeg = rot, pivotOffsetY = -legH + hoofH * 0.5f, ambientMul = ambientMul)
        }
    }

    fun drawFirstPersonHeld(
        shader: ShaderProgram,
        projMatrix: FloatArray,
        item: ItemType?,
        swingProgress: Float,
        bobPhase: Float,
        bobAmount: Float,
    ) {
        val swing = sin(swingProgress * PI).toFloat()
        val bobX = sin(bobPhase).coerceIn(-1f, 1f) * 0.03f * bobAmount
        val bobY = abs(sin(bobPhase)) * 0.035f * bobAmount

        Matrix.setIdentityM(scratchHeldModel, 0)
        Matrix.translateM(scratchHeldModel, 0, 0.58f + bobX - swing * 0.24f, -0.48f - bobY + swing * 0.14f, -1.05f - swing * 0.25f)
        Matrix.rotateM(scratchHeldModel, 0, -25f + swing * -55f, 1f, 0f, 0f)
        Matrix.rotateM(scratchHeldModel, 0, -22f + swing * 25f, 0f, 1f, 0f)
        Matrix.multiplyMM(scratchHeldVp, 0, projMatrix, 0, scratchHeldModel, 0)
        val vp = scratchHeldVp

        if (item == null) {
            drawBox(shader, vp, 0f, -0.1f, 0f, 0.24f, 0.58f, 0.24f, 0.92f, 0.72f, 0.55f, 1f)
            return
        }

        val c = colorToFloats(item.colorHex)
        when (item.toolKind) {
            ToolKind.PICKAXE -> {
                drawBox(shader, vp, 0f, 0f, 0f, 0.07f, 0.65f, 0.07f, 0.58f, 0.38f, 0.20f)
                drawBox(shader, vp, 0f, 0.30f, 0f, 0.50f, 0.11f, 0.11f, c[0], c[1], c[2])
            }
            ToolKind.AXE -> {
                drawBox(shader, vp, 0f, 0f, 0f, 0.07f, 0.65f, 0.07f, 0.58f, 0.38f, 0.20f)
                drawBox(shader, vp, -0.12f, 0.24f, 0f, 0.24f, 0.22f, 0.10f, c[0], c[1], c[2])
            }
            ToolKind.SHOVEL -> {
                drawBox(shader, vp, 0f, -0.05f, 0f, 0.07f, 0.65f, 0.07f, 0.58f, 0.38f, 0.20f)
                drawBox(shader, vp, 0f, 0.30f, 0f, 0.20f, 0.22f, 0.06f, c[0], c[1], c[2])
            }
            ToolKind.SWORD -> {
                drawBox(shader, vp, 0f, -0.2f, 0f, 0.08f, 0.22f, 0.08f, 0.44f, 0.28f, 0.14f)
                drawBox(shader, vp, 0f, -0.06f, 0f, 0.30f, 0.07f, 0.10f, 0.96f, 0.72f, 0.20f)
                drawBox(shader, vp, 0f, 0.28f, 0f, 0.11f, 0.62f, 0.05f, c[0], c[1], c[2])
                drawBox(shader, vp, 0f, 0.30f, -0.03f, 0.04f, 0.56f, 0.02f, 1f, 1f, 1f, 0.7f)
            }
            ToolKind.BOW -> {
                drawBox(shader, vp, 0f, 0f, 0f, 0.06f, 0.62f, 0.08f, 0.62f, 0.42f, 0.22f)
                drawBox(shader, vp, 0.08f, 0.25f, 0f, 0.14f, 0.07f, 0.07f, 0.52f, 0.34f, 0.18f)
                drawBox(shader, vp, 0.08f, -0.25f, 0f, 0.14f, 0.07f, 0.07f, 0.52f, 0.34f, 0.18f)
                drawBox(shader, vp, 0.16f, 0f, 0f, 0.02f, 0.48f, 0.02f, 0.92f, 0.92f, 0.92f)
            }
            ToolKind.FISHING_ROD -> {
                drawBox(shader, vp, 0f, 0.12f, -0.08f, 0.05f, 0.85f, 0.05f, 0.58f, 0.40f, 0.22f, rotXDeg = -18f)
                drawBox(shader, vp, 0f, 0.16f, -0.42f, 0.02f, 0.62f, 0.02f, 0.90f, 0.95f, 1.0f)
            }
            ToolKind.HOE -> {
                drawBox(shader, vp, 0f, 0f, 0f, 0.06f, 0.65f, 0.06f, 0.58f, 0.38f, 0.20f)
                drawBox(shader, vp, 0.10f, 0.30f, 0f, 0.28f, 0.08f, 0.08f, c[0], c[1], c[2])
            }
            ToolKind.NONE -> {
                if (item == ItemType.TORCH) {
                    drawBox(shader, vp, 0f, -0.04f, 0f, 0.10f, 0.46f, 0.10f, 0.54f, 0.36f, 0.18f)
                    drawBox(shader, vp, 0f, 0.24f, 0f, 0.14f, 0.16f, 0.14f, 1.0f, 0.78f, 0.24f)
                    drawBox(shader, vp, 0f, 0.30f, 0f, 0.08f, 0.10f, 0.08f, 1.0f, 0.96f, 0.72f)
                } else {
                    drawBox(shader, vp, 0f, 0f, 0f, 0.36f, 0.36f, 0.36f, c[0], c[1], c[2])
                }
            }
        }
    }

    fun colorToFloats(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )
}
