package com.example.minicraft.graphics

import com.example.minicraft.core.BlockType
import com.example.minicraft.core.MaterialClass
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.VoxelWorld
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Each vertex = 11 floats:
 *   x, y, z (3), u, v (2), nx, ny, nz (3), light(AO * skyExposure) (1), matClass (1), emissive (1)
 *
 * Output is split cleanly into THREE separate render passes:
 *   1. opaqueBuffer  — solid blocks, foliage, torches, cross-quad flora
 *   2. glassBuffer   — GLASS and ICE (crisp reflections, NO water waves!)
 *   3. waterBuffer   — WATER (multi-wave animated surface, Fresnel, caustics, foam)
 */
class ChunkMeshData(
    val opaqueBuffer: FloatBuffer,
    val opaqueVertexCount: Int,
    val glassBuffer: FloatBuffer,
    val glassVertexCount: Int,
    val waterBuffer: FloatBuffer,
    val waterVertexCount: Int,
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
) {
    val totalTriangles: Int get() = (opaqueVertexCount + glassVertexCount + waterVertexCount) / 3
}

object ChunkMesher {
    const val FLOATS_PER_VERTEX = 11

    fun buildMesh(world: VoxelWorld, chunk: Chunk, enableAo: Boolean): ChunkMeshData {
        val opaque = FloatList(20480)
        val glass = FloatList(1024)
        val water = FloatList(2560)

        val baseX = chunk.chunkX * Chunk.SIZE_X
        val baseZ = chunk.chunkZ * Chunk.SIZE_Z

        // Precompute highest solid/opaque roof per (lx, lz) column for fast cave sky-exposure darkness
        val topRoof = IntArray(Chunk.SIZE_X * Chunk.SIZE_Z)
        for (lz in 0 until Chunk.SIZE_Z) {
            for (lx in 0 until Chunk.SIZE_X) {
                var roof = 0
                for (y in Chunk.SIZE_Y - 1 downTo 0) {
                    val blk = chunk.getBlock(lx, y, lz)
                    if (blk != BlockType.AIR && !blk.isTransparent) {
                        roof = y
                        break
                    }
                }
                topRoof[lz * Chunk.SIZE_X + lx] = roof
            }
        }

        for (y in 0 until Chunk.SIZE_Y) {
            for (lz in 0 until Chunk.SIZE_Z) {
                for (lx in 0 until Chunk.SIZE_X) {
                    val b = chunk.getBlock(lx, y, lz)
                    if (b == BlockType.AIR) continue
                    val wx = baseX + lx
                    val wz = baseZ + lz

                    if (b == BlockType.TORCH) {
                        addTorch(opaque, wx, y, wz)
                        continue
                    }

                    val roof = topRoof[lz * Chunk.SIZE_X + lx]
                    val skyExposure = computeSkyExposure(y, roof, b)

                    if (b.isCrossPlant) {
                        val emissive = if (b.emitsLight) 0.88f else 0f
                        addCrossPlant(opaque, b, wx, y, wz, skyExposure, emissive)
                        continue
                    }

                    val target = when {
                        b == BlockType.WATER -> water
                        b == BlockType.GLASS || b == BlockType.ICE || b == BlockType.PORTAL_BLOCK -> glass
                        else -> opaque
                    }
                    val matCode = b.materialClass.code
                    val emissive = when {
                        b == BlockType.PORTAL_BLOCK -> 0.99f
                        b.emitsLight -> 0.92f
                        else -> 0f
                    }
                    val jitter = if (b.isLiquid || b.emitsLight || b == BlockType.GLASS) 1.0f else blockShadeJitter(wx, y, wz)

                    // +Y Top
                    if (shouldRenderFace(b, world.getBlock(wx, y + 1, wz))) {
                        val uv = TextureAtlas.uvBounds(b.topTile)
                        val yTop = if (b.isLiquid) y + 0.88f else y + 1f
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.TOP, yTop, uv, 1.0f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                    // -Y Bottom
                    if (shouldRenderFace(b, world.getBlock(wx, y - 1, wz))) {
                        val uv = TextureAtlas.uvBounds(b.bottomTile)
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.BOTTOM, y.toFloat(), uv, 0.54f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                    // +X East
                    if (shouldRenderFace(b, world.getBlock(wx + 1, y, wz))) {
                        val uv = TextureAtlas.uvBounds(b.sideTile)
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.EAST, 0f, uv, 0.84f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                    // -X West
                    if (shouldRenderFace(b, world.getBlock(wx - 1, y, wz))) {
                        val uv = TextureAtlas.uvBounds(b.sideTile)
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.WEST, 0f, uv, 0.72f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                    // +Z South
                    if (shouldRenderFace(b, world.getBlock(wx, y, wz + 1))) {
                        val uv = TextureAtlas.uvBounds(b.sideTile)
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.SOUTH, 0f, uv, 0.88f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                    // -Z North
                    if (shouldRenderFace(b, world.getBlock(wx, y, wz - 1))) {
                        val uv = TextureAtlas.uvBounds(b.sideTile)
                        emitFace(target, wx.toFloat(), y.toFloat(), wz.toFloat(), Face.NORTH, 0f, uv, 0.76f * skyExposure * jitter, matCode, emissive, world, wx, y, wz, enableAo && !b.isLiquid)
                    }
                }
            }
        }

        return ChunkMeshData(
            opaqueBuffer = opaque.toBuffer(),
            opaqueVertexCount = opaque.size / FLOATS_PER_VERTEX,
            glassBuffer = glass.toBuffer(),
            glassVertexCount = glass.size / FLOATS_PER_VERTEX,
            waterBuffer = water.toBuffer(),
            waterVertexCount = water.size / FLOATS_PER_VERTEX,
            minX = baseX.toFloat(),
            minY = 0f,
            minZ = baseZ.toFloat(),
            maxX = (baseX + Chunk.SIZE_X).toFloat(),
            maxY = Chunk.SIZE_Y.toFloat(),
            maxZ = (baseZ + Chunk.SIZE_Z).toFloat(),
        )
    }

    /**
     * Natural cave darkness: blocks tucked beneath solid ceilings progressively darken so
     * caves feel atmospheric and torches / glowing mushrooms / lava shine with real contrast.
     */
    fun computeSkyExposure(y: Int, roofY: Int, block: BlockType): Float {
        if (block.emitsLight) return 1.0f
        val depthBelowRoof = roofY - y
        return when {
            depthBelowRoof <= 0 -> 1.0f
            depthBelowRoof == 1 -> 0.90f
            depthBelowRoof == 2 -> 0.76f
            depthBelowRoof == 3 -> 0.60f
            depthBelowRoof <= 5 -> 0.45f
            else -> 0.28f
        }
    }

    /**
     * Subtle deterministic per-block brightness variation (0.94..1.05) to give cliffs,
     * forests, and plains organic depth without adding extra vertices or draw calls.
     */
    private fun blockShadeJitter(wx: Int, wy: Int, wz: Int): Float {
        var h = wx * 374761393 + wy * 668265263 + wz * 2147483647
        h = (h xor (h shr 13)) * 1274126177
        val unit = ((h xor (h shr 16)) and 0xFF) / 255f
        return 0.94f + unit * 0.11f
    }

    private fun shouldRenderFace(self: BlockType, neighbor: BlockType): Boolean {
        if (neighbor == BlockType.AIR || neighbor == BlockType.TORCH || neighbor.isCrossPlant) return true
        if (self.isLiquid || self == BlockType.GLASS || self == BlockType.ICE) {
            return neighbor != self && neighbor.isTransparent
        }
        return neighbor.isTransparent
    }

    private enum class Face(val nx: Float, val ny: Float, val nz: Float) {
        TOP(0f, 1f, 0f),
        BOTTOM(0f, -1f, 0f),
        EAST(1f, 0f, 0f),
        WEST(-1f, 0f, 0f),
        SOUTH(0f, 0f, 1f),
        NORTH(0f, 0f, -1f),
    }

    private fun emitFace(
        out: FloatList,
        x: Float, y: Float, z: Float,
        face: Face,
        customY: Float,
        uv: FloatArray,
        dirShade: Float,
        matCode: Float,
        emissive: Float,
        world: VoxelWorld,
        wx: Int, wy: Int, wz: Int,
        aoOn: Boolean,
    ) {
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        val p0x: Float; val p0y: Float; val p0z: Float
        val p1x: Float; val p1y: Float; val p1z: Float
        val p2x: Float; val p2y: Float; val p2z: Float
        val p3x: Float; val p3y: Float; val p3z: Float
        val a0: Float; val a1: Float; val a2: Float; val a3: Float

        when (face) {
            Face.TOP -> {
                val yy = customY
                p0x = x;     p0y = yy; p0z = z + 1
                p1x = x + 1; p1y = yy; p1z = z + 1
                p2x = x + 1; p2y = yy; p2z = z
                p3x = x;     p3y = yy; p3z = z
                a0 = ao(world, wx - 1, wy + 1, wz, wx, wy + 1, wz + 1, wx - 1, wy + 1, wz + 1, aoOn)
                a1 = ao(world, wx + 1, wy + 1, wz, wx, wy + 1, wz + 1, wx + 1, wy + 1, wz + 1, aoOn)
                a2 = ao(world, wx + 1, wy + 1, wz, wx, wy + 1, wz - 1, wx + 1, wy + 1, wz - 1, aoOn)
                a3 = ao(world, wx - 1, wy + 1, wz, wx, wy + 1, wz - 1, wx - 1, wy + 1, wz - 1, aoOn)
            }
            Face.BOTTOM -> {
                p0x = x;     p0y = y; p0z = z
                p1x = x + 1; p1y = y; p1z = z
                p2x = x + 1; p2y = y; p2z = z + 1
                p3x = x;     p3y = y; p3z = z + 1
                a0 = ao(world, wx - 1, wy - 1, wz, wx, wy - 1, wz - 1, wx - 1, wy - 1, wz - 1, aoOn)
                a1 = ao(world, wx + 1, wy - 1, wz, wx, wy - 1, wz - 1, wx + 1, wy - 1, wz - 1, aoOn)
                a2 = ao(world, wx + 1, wy - 1, wz, wx, wy - 1, wz + 1, wx + 1, wy - 1, wz + 1, aoOn)
                a3 = ao(world, wx - 1, wy - 1, wz, wx, wy - 1, wz + 1, wx - 1, wy - 1, wz + 1, aoOn)
            }
            Face.EAST -> {
                p0x = x + 1; p0y = y;     p0z = z + 1
                p1x = x + 1; p1y = y;     p1z = z
                p2x = x + 1; p2y = y + 1; p2z = z
                p3x = x + 1; p3y = y + 1; p3z = z + 1
                a0 = ao(world, wx + 1, wy - 1, wz, wx + 1, wy, wz + 1, wx + 1, wy - 1, wz + 1, aoOn)
                a1 = ao(world, wx + 1, wy - 1, wz, wx + 1, wy, wz - 1, wx + 1, wy - 1, wz - 1, aoOn)
                a2 = ao(world, wx + 1, wy + 1, wz, wx + 1, wy, wz - 1, wx + 1, wy + 1, wz - 1, aoOn)
                a3 = ao(world, wx + 1, wy + 1, wz, wx + 1, wy, wz + 1, wx + 1, wy + 1, wz + 1, aoOn)
            }
            Face.WEST -> {
                p0x = x; p0y = y;     p0z = z
                p1x = x; p1y = y;     p1z = z + 1
                p2x = x; p2y = y + 1; p2z = z + 1
                p3x = x; p3y = y + 1; p3z = z
                a0 = ao(world, wx - 1, wy - 1, wz, wx - 1, wy, wz - 1, wx - 1, wy - 1, wz - 1, aoOn)
                a1 = ao(world, wx - 1, wy - 1, wz, wx - 1, wy, wz + 1, wx - 1, wy - 1, wz + 1, aoOn)
                a2 = ao(world, wx - 1, wy + 1, wz, wx - 1, wy, wz + 1, wx - 1, wy + 1, wz + 1, aoOn)
                a3 = ao(world, wx - 1, wy + 1, wz, wx - 1, wy, wz - 1, wx - 1, wy + 1, wz - 1, aoOn)
            }
            Face.SOUTH -> {
                p0x = x;     p0y = y;     p0z = z + 1
                p1x = x + 1; p1y = y;     p1z = z + 1
                p2x = x + 1; p2y = y + 1; p2z = z + 1
                p3x = x;     p3y = y + 1; p3z = z + 1
                a0 = ao(world, wx - 1, wy, wz + 1, wx, wy - 1, wz + 1, wx - 1, wy - 1, wz + 1, aoOn)
                a1 = ao(world, wx + 1, wy, wz + 1, wx, wy - 1, wz + 1, wx + 1, wy - 1, wz + 1, aoOn)
                a2 = ao(world, wx + 1, wy, wz + 1, wx, wy + 1, wz + 1, wx + 1, wy + 1, wz + 1, aoOn)
                a3 = ao(world, wx - 1, wy, wz + 1, wx, wy + 1, wz + 1, wx - 1, wy + 1, wz + 1, aoOn)
            }
            Face.NORTH -> {
                p0x = x + 1; p0y = y;     p0z = z
                p1x = x;     p1y = y;     p1z = z
                p2x = x;     p2y = y + 1; p2z = z
                p3x = x + 1; p3y = y + 1; p3z = z
                a0 = ao(world, wx + 1, wy, wz - 1, wx, wy - 1, wz - 1, wx + 1, wy - 1, wz - 1, aoOn)
                a1 = ao(world, wx - 1, wy, wz - 1, wx, wy - 1, wz - 1, wx - 1, wy - 1, wz - 1, aoOn)
                a2 = ao(world, wx - 1, wy, wz - 1, wx, wy + 1, wz - 1, wx - 1, wy + 1, wz - 1, aoOn)
                a3 = ao(world, wx + 1, wy, wz - 1, wx, wy + 1, wz - 1, wx + 1, wy + 1, wz - 1, aoOn)
            }
        }

        val l0 = dirShade * a0; val l1 = dirShade * a1; val l2 = dirShade * a2; val l3 = dirShade * a3
        val nx = face.nx; val ny = face.ny; val nz = face.nz

        if (a0 + a2 > a1 + a3) {
            out.v(p0x, p0y, p0z, u0, v1, nx, ny, nz, l0, matCode, emissive)
            out.v(p1x, p1y, p1z, u1, v1, nx, ny, nz, l1, matCode, emissive)
            out.v(p2x, p2y, p2z, u1, v0, nx, ny, nz, l2, matCode, emissive)
            out.v(p0x, p0y, p0z, u0, v1, nx, ny, nz, l0, matCode, emissive)
            out.v(p2x, p2y, p2z, u1, v0, nx, ny, nz, l2, matCode, emissive)
            out.v(p3x, p3y, p3z, u0, v0, nx, ny, nz, l3, matCode, emissive)
        } else {
            out.v(p1x, p1y, p1z, u1, v1, nx, ny, nz, l1, matCode, emissive)
            out.v(p2x, p2y, p2z, u1, v0, nx, ny, nz, l2, matCode, emissive)
            out.v(p3x, p3y, p3z, u0, v0, nx, ny, nz, l3, matCode, emissive)
            out.v(p1x, p1y, p1z, u1, v1, nx, ny, nz, l1, matCode, emissive)
            out.v(p3x, p3y, p3z, u0, v0, nx, ny, nz, l3, matCode, emissive)
            out.v(p0x, p0y, p0z, u0, v1, nx, ny, nz, l0, matCode, emissive)
        }
    }

    /**
     * Emits two crossed diagonal double-sided alpha-cutout quads with FOLIAGE wind sway flag.
     */
    private fun addCrossPlant(
        out: FloatList,
        block: BlockType,
        wx: Int, wy: Int, wz: Int,
        skyExposure: Float,
        emissive: Float,
    ) {
        val uv = TextureAtlas.uvBounds(block.sideTile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        val x0 = wx + 0.14f; val x1 = wx + 0.86f
        val z0 = wz + 0.14f; val z1 = wz + 0.86f
        val y0 = wy.toFloat()
        val y1 = wy + if (block == BlockType.KELP) 0.96f else 0.88f
        val light = (0.94f * skyExposure).coerceAtLeast(if (emissive > 0f) 0.9f else 0.3f)
        val mat = MaterialClass.FOLIAGE.code

        // Diagonal A (+XZ) front & back
        emitQuadBothSides(out, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, u0, v0, u1, v1, light, mat, emissive)
        // Diagonal B (-XZ) front & back
        emitQuadBothSides(out, x1, y0, z0, x0, y0, z1, x0, y1, z1, x1, y1, z0, u0, v0, u1, v1, light, mat, emissive)
    }

    private fun emitQuadBothSides(
        out: FloatList,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        light: Float, mat: Float, emissive: Float,
    ) {
        // Front
        out.v(ax, ay, az, u0, v1, 0f, 1f, 0f, light, mat, emissive)
        out.v(bx, by, bz, u1, v1, 0f, 1f, 0f, light, mat, emissive)
        out.v(cx, cy, cz, u1, v0, 0f, 1f, 0f, light, mat, emissive)
        out.v(ax, ay, az, u0, v1, 0f, 1f, 0f, light, mat, emissive)
        out.v(cx, cy, cz, u1, v0, 0f, 1f, 0f, light, mat, emissive)
        out.v(dx, dy, dz, u0, v0, 0f, 1f, 0f, light, mat, emissive)
        // Back (reverse winding so visible from all angles with culling enabled)
        out.v(cx, cy, cz, u1, v0, 0f, 1f, 0f, light, mat, emissive)
        out.v(bx, by, bz, u1, v1, 0f, 1f, 0f, light, mat, emissive)
        out.v(ax, ay, az, u0, v1, 0f, 1f, 0f, light, mat, emissive)
        out.v(dx, dy, dz, u0, v0, 0f, 1f, 0f, light, mat, emissive)
        out.v(cx, cy, cz, u1, v0, 0f, 1f, 0f, light, mat, emissive)
        out.v(ax, ay, az, u0, v1, 0f, 1f, 0f, light, mat, emissive)
    }

    private fun ao(
        world: VoxelWorld,
        s1x: Int, s1y: Int, s1z: Int,
        s2x: Int, s2y: Int, s2z: Int,
        cx: Int, cy: Int, cz: Int,
        enabled: Boolean,
    ): Float {
        if (!enabled) return 1.0f
        val side1 = if (world.isSolid(s1x, s1y, s1z) && !world.getBlock(s1x, s1y, s1z).isTransparent) 1 else 0
        val side2 = if (world.isSolid(s2x, s2y, s2z) && !world.getBlock(s2x, s2y, s2z).isTransparent) 1 else 0
        val corner = if (world.isSolid(cx, cy, cz) && !world.getBlock(cx, cy, cz).isTransparent) 1 else 0
        val occ = if (side1 == 1 && side2 == 1) 3 else side1 + side2 + corner
        return when (occ) {
            0 -> 1.0f
            1 -> 0.80f
            2 -> 0.62f
            else -> 0.45f
        }
    }

    private fun addTorch(out: FloatList, wx: Int, wy: Int, wz: Int) {
        val uv = TextureAtlas.uvBounds(BlockType.TORCH.sideTile)
        val cx = wx + 0.5f; val cz = wz + 0.5f; val h = 0.72f; val w = 0.08f
        val y0 = wy.toFloat(); val y1 = wy + h
        val mat = MaterialClass.EMISSIVE.code
        val faces = arrayOf(
            floatArrayOf(cx - w, y0, cz + w, cx + w, y0, cz + w, cx + w, y1, cz + w, cx - w, y1, cz + w, 0f, 0f, 1f),
            floatArrayOf(cx + w, y0, cz - w, cx - w, y0, cz - w, cx - w, y1, cz - w, cx + w, y1, cz - w, 0f, 0f, -1f),
            floatArrayOf(cx + w, y0, cz + w, cx + w, y0, cz - w, cx + w, y1, cz - w, cx + w, y1, cz + w, 1f, 0f, 0f),
            floatArrayOf(cx - w, y0, cz - w, cx - w, y0, cz + w, cx - w, y1, cz + w, cx - w, y1, cz - w, -1f, 0f, 0f),
        )
        for (f in faces) {
            out.v(f[0], f[1], f[2], uv[0], uv[3], f[12], f[13], f[14], 1f, mat, 1f)
            out.v(f[3], f[4], f[5], uv[2], uv[3], f[12], f[13], f[14], 1f, mat, 1f)
            out.v(f[6], f[7], f[8], uv[2], uv[1], f[12], f[13], f[14], 1f, mat, 1f)
            out.v(f[0], f[1], f[2], uv[0], uv[3], f[12], f[13], f[14], 1f, mat, 1f)
            out.v(f[6], f[7], f[8], uv[2], uv[1], f[12], f[13], f[14], 1f, mat, 1f)
            out.v(f[9], f[10], f[11], uv[0], uv[1], f[12], f[13], f[14], 1f, mat, 1f)
        }
    }

    private class FloatList(initialCap: Int) {
        private var data = FloatArray(initialCap)
        var size = 0

        fun v(
            x: Float, y: Float, z: Float,
            u: Float, v: Float,
            nx: Float, ny: Float, nz: Float,
            light: Float, matCode: Float, emissive: Float,
        ) {
            if (size + FLOATS_PER_VERTEX > data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = x
            data[size++] = y
            data[size++] = z
            data[size++] = u
            data[size++] = v
            data[size++] = nx
            data[size++] = ny
            data[size++] = nz
            data[size++] = light
            data[size++] = matCode
            data[size++] = emissive
        }

        fun toBuffer(): FloatBuffer {
            val bb = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
            val fb = bb.asFloatBuffer()
            fb.put(data, 0, size)
            fb.position(0)
            return fb
        }
    }
}
