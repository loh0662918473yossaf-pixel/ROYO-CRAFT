package com.example.minicraft.graphics

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ToolKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.sin

/**
 * Reusable unit cube mesh (centered at 0,0,0 size 1x1x1) with per-face normals brightness
 * so articulated voxel characters, creatures, tools, dropped items, and particles render
 * with razor-sharp 3D shading and minimal memory allocations.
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
        0.90f, // Front
        0.78f, // Back
        1.00f, // Top
        0.58f, // Bottom
        0.84f, // Right
        0.72f, // Left
    )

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
    private val scratchHeldModel = FloatArray(16)
    private val scratchHeldVp = FloatArray(16)

    fun drawBox(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        pivotOffsetY: Float = 0f,
        ambientMul: Float = 1f,
    ) {
        Matrix.setIdentityM(scratchMat, 0)
        Matrix.translateM(scratchMat, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(scratchMat, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(scratchMat, 0, rotXDeg, 1f, 0f, 0f)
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
    ) {
        val legSwing = sin(walkPhase) * 28f
        val armSwing = sin(walkPhase) * 24f + sin(swingProgress * Math.PI).toFloat() * -55f
        val crouchY = if (isCrouching) -0.18f else 0f

        Matrix.setIdentityM(scratchBase, 0)
        Matrix.translateM(scratchBase, 0, px, py + crouchY, pz)
        Matrix.rotateM(scratchBase, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(scratchVpLocal, 0, vpMatrix, 0, scratchBase, 0)
        val vpLocal = scratchVpLocal
        val tr = tunicColor?.get(0) ?: 0.14f
        val tg = tunicColor?.get(1) ?: 0.68f
        val tb = tunicColor?.get(2) ?: 0.62f

        // Legs (deep slate trousers)
        drawBox(shader, vpLocal, -0.13f, 0.72f, 0f, 0.22f, 0.72f, 0.22f, 0.16f, 0.24f, 0.36f, 1f, rotXDeg = legSwing, pivotOffsetY = -0.36f, ambientMul = ambientMul)
        drawBox(shader, vpLocal,  0.13f, 0.72f, 0f, 0.22f, 0.72f, 0.22f, 0.16f, 0.24f, 0.36f, 1f, rotXDeg = -legSwing, pivotOffsetY = -0.36f, ambientMul = ambientMul)
        // Torso
        drawBox(shader, vpLocal, 0f, 1.08f, 0f, 0.50f, 0.72f, 0.28f, tr, tg, tb, 1f, ambientMul = ambientMul)
        // Belt
        drawBox(shader, vpLocal, 0f, 0.79f, 0f, 0.52f, 0.12f, 0.30f, 0.96f, 0.68f, 0.20f, 1f, ambientMul = ambientMul)
        // Arms
        drawBox(shader, vpLocal, -0.36f, 1.38f, 0f, 0.20f, 0.66f, 0.20f, 0.92f, 0.73f, 0.56f, 1f, rotXDeg = -armSwing, pivotOffsetY = -0.32f, ambientMul = ambientMul)
        drawBox(shader, vpLocal,  0.36f, 1.38f, 0f, 0.20f, 0.66f, 0.20f, 0.92f, 0.73f, 0.56f, 1f, rotXDeg = armSwing, pivotOffsetY = -0.32f, ambientMul = ambientMul)
        // Head + hair + eyes
        drawBox(shader, vpLocal, 0f, 1.66f, 0f, 0.48f, 0.48f, 0.48f, 0.94f, 0.75f, 0.58f, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, 0f, 1.84f, 0f, 0.51f, 0.16f, 0.51f, 0.22f, 0.14f, 0.08f, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, -0.11f, 1.66f, -0.245f, 0.09f, 0.07f, 0.03f, 0.12f, 0.85f, 0.95f, 1f, ambientMul = 1f)
        drawBox(shader, vpLocal,  0.11f, 1.66f, -0.245f, 0.09f, 0.07f, 0.03f, 0.12f, 0.85f, 0.95f, 1f, ambientMul = 1f)

        if (heldItem != null) {
            val rgb = colorToFloats(heldItem.colorHex)
            drawBox(shader, vpLocal, 0.36f, 0.96f, -0.28f, 0.24f, 0.24f, 0.24f, rgb[0], rgb[1], rgb[2], 1f, ambientMul = ambientMul)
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
    ) {
        Matrix.setIdentityM(scratchBase, 0)
        Matrix.translateM(scratchBase, 0, x, y, z)
        Matrix.rotateM(scratchBase, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(scratchVpLocal, 0, vpMatrix, 0, scratchBase, 0)
        val vpLocal = scratchVpLocal

        val leg = sin(animPhase) * 26f
        when (kind) {
            EntityKind.COW -> {
                drawQuadruped(shader, vpLocal, 0.72f, 0.56f, 1.15f, 0.45f, 0.38f, 0.28f, 0.22f, 0.18f, 0.95f, 0.95f, 0.95f, leg, ambientMul)
            }
            EntityKind.SHEEP -> {
                drawQuadruped(shader, vpLocal, 0.68f, 0.58f, 0.98f, 0.42f, 0.92f, 0.92f, 0.94f, 0.78f, 0.70f, 0.62f, 0.60f, leg, ambientMul)
            }
            EntityKind.PIG -> {
                drawQuadruped(shader, vpLocal, 0.62f, 0.48f, 0.92f, 0.36f, 0.94f, 0.58f, 0.64f, 0.98f, 0.66f, 0.70f, 0.58f, leg, ambientMul)
            }
            EntityKind.CHICKEN -> {
                drawBox(shader, vpLocal, 0f, 0.45f, 0f, 0.42f, 0.38f, 0.50f, 0.96f, 0.96f, 0.96f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.72f, -0.22f, 0.28f, 0.28f, 0.28f, 0.96f, 0.96f, 0.96f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.68f, -0.40f, 0.14f, 0.08f, 0.14f, 0.98f, 0.76f, 0.18f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.10f, 0.25f, 0f, 0.07f, 0.26f, 0.07f, 0.95f, 0.72f, 0.18f, 1f, rotXDeg = leg, pivotOffsetY = -0.13f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.10f, 0.25f, 0f, 0.07f, 0.26f, 0.07f, 0.95f, 0.72f, 0.18f, 1f, rotXDeg = -leg, pivotOffsetY = -0.13f, ambientMul = ambientMul)
            }
            EntityKind.WOLF -> {
                drawQuadruped(shader, vpLocal, 0.48f, 0.42f, 0.88f, 0.42f, 0.72f, 0.75f, 0.78f, 0.58f, 0.60f, 0.64f, 0.52f, leg, ambientMul)
            }
            EntityKind.HORSE -> {
                drawQuadruped(shader, vpLocal, 0.68f, 0.64f, 1.38f, 0.78f, 0.56f, 0.34f, 0.18f, 0.48f, 0.28f, 0.14f, 0.42f, leg, ambientMul)
            }
            EntityKind.NIGHT_CRAWLER -> {
                // Tall glowing green-cyan ambush creature
                drawBox(shader, vpLocal, 0f, 1.05f, 0f, 0.52f, 0.95f, 0.36f, 0.12f, 0.46f, 0.28f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.72f, 0f, 0.54f, 0.50f, 0.50f, 0.16f, 0.58f, 0.32f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.12f, 1.75f, -0.26f, 0.12f, 0.10f, 0.04f, 0.40f, 1f, 0.55f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.12f, 1.75f, -0.26f, 0.12f, 0.10f, 0.04f, 0.40f, 1f, 0.55f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.18f, 0.56f, 0f, 0.22f, 0.56f, 0.22f, 0.10f, 0.38f, 0.22f, 1f, rotXDeg = leg, pivotOffsetY = -0.28f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.18f, 0.56f, 0f, 0.22f, 0.56f, 0.22f, 0.10f, 0.38f, 0.22f, 1f, rotXDeg = -leg, pivotOffsetY = -0.28f, ambientMul = ambientMul)
            }
            EntityKind.SHADOW_MONSTER -> {
                // Tall obsidian figure with piercing violet eyes
                drawBox(shader, vpLocal, 0f, 1.45f, 0f, 0.50f, 0.90f, 0.28f, 0.08f, 0.07f, 0.14f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 2.15f, 0f, 0.48f, 0.48f, 0.48f, 0.10f, 0.08f, 0.18f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.12f, 2.15f, -0.25f, 0.14f, 0.08f, 0.03f, 0.92f, 0.25f, 1f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.12f, 2.15f, -0.25f, 0.14f, 0.08f, 0.03f, 0.92f, 0.25f, 1f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.36f, 1.55f, 0f, 0.14f, 1.15f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = -leg, pivotOffsetY = -0.55f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.36f, 1.55f, 0f, 0.14f, 1.15f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = leg, pivotOffsetY = -0.55f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.14f, 1.0f, 0f, 0.14f, 1.0f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = leg, pivotOffsetY = -0.5f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.14f, 1.0f, 0f, 0.14f, 1.0f, 0.14f, 0.07f, 0.06f, 0.12f, 1f, rotXDeg = -leg, pivotOffsetY = -0.5f, ambientMul = ambientMul)
            }
            EntityKind.SKELETON -> {
                // Pale bone warrior with outstretched arms
                drawBox(shader, vpLocal, 0f, 1.08f, 0f, 0.42f, 0.72f, 0.22f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.66f, 0f, 0.44f, 0.44f, 0.44f, 0.92f, 0.90f, 0.84f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.11f, 1.66f, -0.23f, 0.10f, 0.09f, 0.03f, 0.08f, 0.08f, 0.10f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.11f, 1.66f, -0.23f, 0.10f, 0.09f, 0.03f, 0.08f, 0.08f, 0.10f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.32f, 1.32f, -0.22f, 0.13f, 0.13f, 0.56f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.32f, 1.32f, -0.22f, 0.13f, 0.13f, 0.56f, 0.88f, 0.86f, 0.80f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.13f, 0.72f, 0f, 0.13f, 0.72f, 0.13f, 0.84f, 0.82f, 0.76f, 1f, rotXDeg = leg, pivotOffsetY = -0.36f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.13f, 0.72f, 0f, 0.13f, 0.72f, 0.13f, 0.84f, 0.82f, 0.76f, 1f, rotXDeg = -leg, pivotOffsetY = -0.36f, ambientMul = ambientMul)
            }
            EntityKind.CAVE_CREATURE -> {
                // Rocky subterranean crawler with amber glowing eyes
                drawBox(shader, vpLocal, 0f, 0.65f, 0f, 0.90f, 0.56f, 0.86f, 0.36f, 0.33f, 0.38f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 0.80f, -0.45f, 0.56f, 0.44f, 0.42f, 0.44f, 0.40f, 0.46f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.14f, 0.86f, -0.67f, 0.12f, 0.08f, 0.04f, 1.0f, 0.62f, 0.12f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.14f, 0.86f, -0.67f, 0.12f, 0.08f, 0.04f, 1.0f, 0.62f, 0.12f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.34f, 0.35f, -0.25f, 0.20f, 0.38f, 0.20f, 0.26f, 0.24f, 0.28f, 1f, rotXDeg = leg, pivotOffsetY = -0.18f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.34f, 0.35f, -0.25f, 0.20f, 0.38f, 0.20f, 0.26f, 0.24f, 0.28f, 1f, rotXDeg = -leg, pivotOffsetY = -0.18f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.34f, 0.35f,  0.25f, 0.20f, 0.38f, 0.20f, 0.26f, 0.24f, 0.28f, 1f, rotXDeg = -leg, pivotOffsetY = -0.18f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.34f, 0.35f,  0.25f, 0.20f, 0.38f, 0.20f, 0.26f, 0.24f, 0.28f, 1f, rotXDeg = leg, pivotOffsetY = -0.18f, ambientMul = ambientMul)
            }
            EntityKind.VILLAGER -> {
                // Warm robe merchant with crossed arms and emerald badge
                drawBox(shader, vpLocal, 0f, 0.90f, 0f, 0.56f, 1.12f, 0.34f, 0.52f, 0.32f, 0.18f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.05f, -0.18f, 0.44f, 0.24f, 0.16f, 0.42f, 0.24f, 0.12f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.05f, -0.27f, 0.12f, 0.12f, 0.04f, 0.22f, 0.85f, 0.36f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, 0f, 1.72f, 0f, 0.46f, 0.52f, 0.46f, 0.88f, 0.68f, 0.50f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 2.02f, 0f, 0.52f, 0.10f, 0.52f, 0.95f, 0.72f, 0.22f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.62f, -0.26f, 0.10f, 0.18f, 0.10f, 0.82f, 0.60f, 0.44f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.13f, 0.32f, 0f, 0.20f, 0.64f, 0.20f, 0.38f, 0.24f, 0.14f, 1f, rotXDeg = leg * 0.5f, pivotOffsetY = -0.32f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.13f, 0.32f, 0f, 0.20f, 0.64f, 0.20f, 0.38f, 0.24f, 0.14f, 1f, rotXDeg = -leg * 0.5f, pivotOffsetY = -0.32f, ambientMul = ambientMul)
            }
            EntityKind.OBSIDIAN_WARDEN -> {
                // Towering Boss with crimson core and horned crown
                drawBox(shader, vpLocal, 0f, 1.75f, 0f, 1.28f, 1.45f, 0.72f, 0.18f, 0.10f, 0.26f, 1f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, 0f, 1.80f, -0.38f, 0.44f, 0.44f, 0.08f, 1.0f, 0.18f, 0.40f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, 0f, 2.85f, 0f, 0.88f, 0.78f, 0.76f, 0.14f, 0.08f, 0.22f, 1f, ambientMul = ambientMul)
                // Horns & glowing eyes
                drawBox(shader, vpLocal, -0.50f, 3.32f, 0f, 0.18f, 0.50f, 0.18f, 1.0f, 0.72f, 0.20f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.50f, 3.32f, 0f, 0.18f, 0.50f, 0.18f, 1.0f, 0.72f, 0.20f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.22f, 2.86f, -0.40f, 0.18f, 0.12f, 0.05f, 1.0f, 0.18f, 0.42f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal,  0.22f, 2.86f, -0.40f, 0.18f, 0.12f, 0.05f, 1.0f, 0.18f, 0.42f, 1f, ambientMul = 1f)
                drawBox(shader, vpLocal, -0.84f, 1.75f, 0f, 0.36f, 1.45f, 0.36f, 0.22f, 0.12f, 0.32f, 1f, rotXDeg = -leg, pivotOffsetY = -0.65f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.84f, 1.75f, 0f, 0.36f, 1.45f, 0.36f, 0.22f, 0.12f, 0.32f, 1f, rotXDeg = leg, pivotOffsetY = -0.65f, ambientMul = ambientMul)
                drawBox(shader, vpLocal, -0.34f, 0.95f, 0f, 0.40f, 1.05f, 0.40f, 0.14f, 0.08f, 0.20f, 1f, rotXDeg = leg * 0.7f, pivotOffsetY = -0.52f, ambientMul = ambientMul)
                drawBox(shader, vpLocal,  0.34f, 0.95f, 0f, 0.40f, 1.05f, 0.40f, 0.14f, 0.08f, 0.20f, 1f, rotXDeg = -leg * 0.7f, pivotOffsetY = -0.52f, ambientMul = ambientMul)
            }
        }
    }

    private fun drawQuadruped(
        shader: ShaderProgram,
        vpLocal: FloatArray,
        bw: Float, bh: Float, bl: Float,
        legH: Float,
        br: Float, bg: Float, bb: Float,
        hr: Float, hg: Float, hb: Float,
        headSize: Float,
        legDeg: Float,
        ambientMul: Float,
    ) {
        drawBox(shader, vpLocal, 0f, legH + bh * 0.5f, 0f, bw, bh, bl, br, bg, bb, 1f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, 0f, legH + bh * 0.85f, -bl * 0.55f, headSize, headSize, headSize, hr, hg, hb, 1f, ambientMul = ambientMul)
        val lx = bw * 0.35f
        val lz = bl * 0.36f
        val legW = (bw * 0.24f).coerceAtLeast(0.12f)
        drawBox(shader, vpLocal, -lx, legH, -lz, legW, legH, legW, hr * 0.9f, hg * 0.9f, hb * 0.9f, 1f, rotXDeg = legDeg, pivotOffsetY = -legH * 0.5f, ambientMul = ambientMul)
        drawBox(shader, vpLocal,  lx, legH, -lz, legW, legH, legW, hr * 0.9f, hg * 0.9f, hb * 0.9f, 1f, rotXDeg = -legDeg, pivotOffsetY = -legH * 0.5f, ambientMul = ambientMul)
        drawBox(shader, vpLocal, -lx, legH,  lz, legW, legH, legW, hr * 0.9f, hg * 0.9f, hb * 0.9f, 1f, rotXDeg = -legDeg, pivotOffsetY = -legH * 0.5f, ambientMul = ambientMul)
        drawBox(shader, vpLocal,  lx, legH,  lz, legW, legH, legW, hr * 0.9f, hg * 0.9f, hb * 0.9f, 1f, rotXDeg = legDeg, pivotOffsetY = -legH * 0.5f, ambientMul = ambientMul)
    }

    fun drawFirstPersonHeld(
        shader: ShaderProgram,
        projMatrix: FloatArray,
        item: ItemType?,
        swingProgress: Float,
        bobPhase: Float,
        bobAmount: Float,
    ) {
        val swing = sin(swingProgress * Math.PI).toFloat()
        val bobX = sin(bobPhase).coerceIn(-1f, 1f) * 0.03f * bobAmount
        val bobY = kotlin.math.abs(sin(bobPhase)) * 0.035f * bobAmount

        Matrix.setIdentityM(scratchHeldModel, 0)
        Matrix.translateM(scratchHeldModel, 0, 0.58f + bobX - swing * 0.24f, -0.48f - bobY + swing * 0.14f, -1.05f - swing * 0.25f)
        Matrix.rotateM(scratchHeldModel, 0, -25f + swing * -55f, 1f, 0f, 0f)
        Matrix.rotateM(scratchHeldModel, 0, -22f + swing * 25f, 0f, 1f, 0f)
        Matrix.multiplyMM(scratchHeldVp, 0, projMatrix, 0, scratchHeldModel, 0)
        val vp = scratchHeldVp

        if (item == null) {
            // Bare arm
            drawBox(shader, vp, 0f, -0.1f, 0f, 0.24f, 0.58f, 0.24f, 0.92f, 0.72f, 0.55f, 1f)
            return
        }

        val c = colorToFloats(item.colorHex)
        when (item.toolKind) {
            ToolKind.PICKAXE -> {
                drawBox(shader, vp, 0f, 0f, 0f, 0.07f, 0.65f, 0.07f, 0.58f, 0.38f, 0.20f)
                drawBox(shader, vp, 0f, 0.30f, 0f, 0.48f, 0.10f, 0.10f, c[0], c[1], c[2])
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
                drawBox(shader, vp, 0f, -0.2f, 0f, 0.08f, 0.22f, 0.08f, 0.48f, 0.32f, 0.16f)
                drawBox(shader, vp, 0f, -0.06f, 0f, 0.28f, 0.07f, 0.10f, 0.96f, 0.72f, 0.20f)
                drawBox(shader, vp, 0f, 0.28f, 0f, 0.11f, 0.62f, 0.05f, c[0], c[1], c[2])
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
                drawBox(shader, vp, 0f, 0f, 0f, 0.36f, 0.36f, 0.36f, c[0], c[1], c[2])
            }
        }
    }

    fun colorToFloats(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )
}
