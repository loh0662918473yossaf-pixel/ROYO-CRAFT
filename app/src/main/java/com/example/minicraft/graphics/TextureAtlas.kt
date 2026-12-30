package com.example.minicraft.graphics

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates a high-detail 1024x1024 (16x16 grid of 64x64 px tiles) procedural voxel albedo atlas
 * AND a paired 1024x1024 tangent-space Normal/Relief map derived via Sobel height gradients so
 * stone, brick, bark, wood planks, cherry blossoms, castle masonry, portals, and ores catch directional light.
 */
object TextureAtlas {
    const val GRID = 16
    const val TILE_PX = 64
    const val ATLAS_PX = GRID * TILE_PX // 1024

    fun uploadAtlasTexture(useSmoothing: Boolean = false, albedoSource: Bitmap? = null): Int {
        val bmp = albedoSource ?: generateAtlasBitmap()
        val texId = uploadBitmap(bmp, useSmoothing)
        if (albedoSource == null) bmp.recycle()
        return texId
    }

    fun uploadNormalAtlasTexture(albedoSource: Bitmap? = null): Int {
        val src = albedoSource ?: generateAtlasBitmap()
        val normalBmp = generateNormalMap(src)
        val texId = uploadBitmap(normalBmp, useSmoothing = true)
        normalBmp.recycle()
        if (albedoSource == null) src.recycle()
        return texId
    }

    private fun uploadBitmap(bmp: Bitmap, useSmoothing: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val minFilter = if (useSmoothing) GLES20.GL_LINEAR_MIPMAP_NEAREST else GLES20.GL_NEAREST_MIPMAP_NEAREST
        val magFilter = if (useSmoothing) GLES20.GL_LINEAR else GLES20.GL_NEAREST
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minFilter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, magFilter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        return texId
    }

    fun generateAtlasBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(ATLAS_PX, ATLAS_PX, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(ATLAS_PX * ATLAS_PX)
        val rng = Random(2026)

        fun drawTile(tileIdx: Int, painter: (lx: Int, ly: Int, r: Float) -> Int) {
            val ox = (tileIdx % GRID) * TILE_PX
            val oy = (tileIdx / GRID) * TILE_PX
            for (ly in 0 until TILE_PX) {
                val sy = (ly * 32) / TILE_PX
                val rowOff = (oy + ly) * ATLAS_PX + ox
                for (lx in 0 until TILE_PX) {
                    val sx = (lx * 32) / TILE_PX
                    val base = painter(sx, sy, rng.nextFloat())
                    val a = (base ushr 24) and 0xFF
                    val out = if (a > 220) {
                        val sub = ((((lx xor ly) and 1) * 2 - 1) * 2.5f + (rng.nextFloat() - 0.5f) * 8f).toInt()
                        val r = (((base ushr 16) and 0xFF) + sub).coerceIn(0, 255)
                        val g = (((base ushr 8) and 0xFF) + sub).coerceIn(0, 255)
                        val b = ((base and 0xFF) + sub).coerceIn(0, 255)
                        (a shl 24) or (r shl 16) or (g shl 8) or b
                    } else base
                    pixels[rowOff + lx] = out
                }
            }
        }

        // 0: Grass Top (rich blades, clover speckles, subtle dark micro-shadowing)
        drawTile(0) { x, y, r ->
            val blade = sin(x * 0.65 + y * 0.35) * cos(y * 0.55 - x * 0.25)
            val edge = x == 0 || y == 0 || x == 31 || y == 31
            val flowerDot = ((x * 23 + y * 41) % 137 == 0)
            val base = when {
                flowerDot -> Color.rgb(122, 214, 92)
                blade > 0.52 -> Color.rgb(86, 204, 84)
                blade < -0.52 -> Color.rgb(48, 142, 54)
                edge -> Color.rgb(52, 150, 58)
                else -> Color.rgb(66, 176, 70)
            }
            shade(base, (r - 0.5f) * 22f)
        }

        // 1: Grass Side (lush overhanging fringe + stratified soil)
        drawTile(1) { x, y, r ->
            val drip = 6 + ((sin(x * 0.7) * 2.5 + cos(x * 1.3) * 1.8).toInt())
            val pebble = ((x * 17 + y * 31) % 43 == 0)
            when {
                y < drip -> shade(Color.rgb(68, 182, 72), (r - 0.5f) * 24f + if (y < 2) 12f else -4f)
                y == drip -> Color.rgb(38, 108, 42)
                y == drip + 1 -> Color.rgb(92, 60, 34)
                pebble -> shade(Color.rgb(106, 70, 42), (r - 0.5f) * 18f)
                else -> shade(Color.rgb(138, 92, 54), (r - 0.5f) * 26f)
            }
        }

        // 2: Dirt (organic soil clods, roots, mineral pebbles & micro-pores)
        drawTile(2) { x, y, r ->
            val clod = sin(x * 0.5 + y * 0.4) * cos(x * 0.3 - y * 0.6)
            val pebble = ((x * 19 + y * 37) % 53 == 0) || ((x * 13 + y * 29) % 71 == 0)
            val tinyQuartz = ((x * 31 + y * 17) % 109 == 0)
            val rootlet = (abs((x - y * 0.7f)) < 0.8f && y in 4..18 && r > 0.35f)
            val base = when {
                tinyQuartz -> Color.rgb(168, 156, 138)
                rootlet -> Color.rgb(92, 62, 36)
                pebble -> Color.rgb(102, 74, 52)
                clod > 0.45 -> Color.rgb(156, 106, 64)
                clod < -0.45 -> Color.rgb(108, 70, 40)
                else -> Color.rgb(134, 88, 50)
            }
            shade(base, (r - 0.5f) * 26f)
        }

        // 3: Stone (layered geological strata, granite speckles & fine fractures)
        drawTile(3) { x, y, r ->
            val strata = sin(y * 0.42 + sin(x * 0.25) * 1.4) + cos(x * 0.32 - y * 0.18) * 0.25
            val crack = ((y == 11 || y == 23) && ((x + y * 3) % 11 < 6)) ||
                (x == 19 && y in 11..18) ||
                (x == 7 && y in 4..9 && (y + x) % 2 == 0)
            val mica = r > 0.965f
            val base = when {
                crack -> Color.rgb(78, 84, 92)
                mica -> Color.rgb(164, 172, 182)
                strata > 0.55 -> Color.rgb(148, 156, 165)
                strata < -0.55 -> Color.rgb(104, 112, 122)
                else -> Color.rgb(126, 134, 144)
            }
            shade(base, (r - 0.5f) * 22f)
        }

        // 4: Cobblestone (rounded beveled stone masonry with deep mortar)
        drawTile(4) { x, y, r ->
            val row = y / 8
            val off = if (row % 2 == 0) 0 else 5
            val lx = (x + off) % 10
            val ly = y % 8
            val mortar = lx == 0 || ly == 0
            val bevelHi = lx == 1 || ly == 1
            val bevelLo = lx == 9 || ly == 7
            val cell = (((x + off) / 10) * 31 + row * 17) % 4
            val base = when {
                mortar -> Color.rgb(54, 58, 64)
                cell == 0 -> Color.rgb(118, 126, 134)
                cell == 1 -> Color.rgb(142, 148, 156)
                cell == 2 -> Color.rgb(104, 110, 118)
                else -> Color.rgb(128, 132, 138)
            }
            val delta = (if (bevelHi) 18f else if (bevelLo) -18f else 0f) + (r - 0.5f) * 18f
            shade(base, delta)
        }

        // 5: Sand (wind-swept dune ripples + fine sparkling quartz grains)
        drawTile(5) { x, y, r ->
            val wave = sin(y * 0.55 + sin(x * 0.25) * 1.1)
            val sparkle = r > 0.965f
            val base = when {
                sparkle -> Color.rgb(252, 244, 210)
                wave > 0.45 -> Color.rgb(240, 216, 152)
                wave < -0.45 -> Color.rgb(208, 180, 114)
                else -> Color.rgb(226, 198, 132)
            }
            shade(base, (r - 0.5f) * 14f)
        }

        // 6: Gravel (multi-toned rounded stones)
        drawTile(6) { x, y, r ->
            val cell = ((x / 3) * 17 + (y / 3) * 29) % 5
            val edge = (x % 3 == 0 && y % 3 == 0)
            val base = when {
                edge -> Color.rgb(86, 82, 80)
                cell == 0 -> Color.rgb(168, 162, 156)
                cell == 1 -> Color.rgb(138, 132, 128)
                cell == 2 -> Color.rgb(112, 108, 106)
                cell == 3 -> Color.rgb(154, 148, 140)
                else -> Color.rgb(122, 116, 112)
            }
            shade(base, (r - 0.5f) * 18f)
        }

        // 7: Oak Wood Side (deep vertical bark fissures + subtle forest moss flecks)
        drawTile(7) { x, y, r ->
            val grain = sin(x * 1.15 + sin(y * 0.22) * 1.2)
            val fissure = grain < -0.70
            val hi = grain > 0.62
            val moss = y > 22 && grain > 0.35 && r > 0.72f
            val base = when {
                moss -> Color.rgb(74, 112, 58)
                fissure -> Color.rgb(66, 42, 22)
                hi -> Color.rgb(148, 102, 62)
                else -> Color.rgb(118, 80, 46)
            }
            shade(base, (r - 0.5f) * 18f)
        }

        // 8: Oak Wood Top (concentric growth rings + bark rim)
        drawTile(8) { x, y, r ->
            val d = maxOf(abs(x - 15.5f), abs(y - 15.5f))
            val radial = sqrt(((x - 15.5f) * (x - 15.5f) + (y - 15.5f) * (y - 15.5f)).toDouble()).toFloat()
            val ring = sin(radial * 1.35)
            val base = when {
                d > 13.8f -> Color.rgb(78, 50, 28)
                d > 12.2f -> Color.rgb(116, 78, 44)
                ring > 0.2 -> Color.rgb(198, 158, 104)
                else -> Color.rgb(156, 116, 70)
            }
            shade(base, (r - 0.5f) * 14f)
        }

        // 9: Leaves (layered botanical clusters with sunlit tips & cutout gaps)
        drawTile(9) { x, y, r ->
            val cluster = sin(x * 0.8 + y * 0.4) * cos(y * 0.85 - x * 0.45)
            val gap = cluster < -0.62 && ((x + y) % 3 == 0)
            when {
                gap -> Color.argb(0, 0, 0, 0)
                cluster > 0.45 -> shade(Color.rgb(78, 178, 82), (r - 0.5f) * 20f)
                cluster < -0.25 -> shade(Color.rgb(34, 98, 44), (r - 0.5f) * 16f)
                else -> shade(Color.rgb(48, 134, 58), (r - 0.5f) * 22f)
            }
        }

        // 10: Glass (crisp beveled architectural frame + diagonal specular glint)
        drawTile(10) { x, y, _ ->
            val border = x <= 1 || y <= 1 || x >= 30 || y >= 30
            val innerFrame = x == 2 || y == 2 || x == 29 || y == 29
            val glintA = (x + y in 11..14) && x in 5..12
            val glintB = (x + y in 42..44) && x in 20..26
            when {
                border -> Color.argb(235, 208, 242, 252)
                innerFrame -> Color.argb(140, 148, 206, 232)
                glintA || glintB -> Color.argb(165, 244, 253, 255)
                else -> Color.argb(62, 162, 224, 248)
            }
        }

        // 11: Bricks (terracotta kiln bricks with recessed mortar & subtle color variation)
        drawTile(11) { x, y, r ->
            val row = y / 8
            val off = if (row % 2 == 0) 0 else 8
            val lx = (x + off) % 16
            val ly = y % 8
            val mortar = ly == 0 || lx == 0
            val hi = ly == 1 || lx == 1
            val brickVar = (row * 19 + ((x + off) / 16) * 7) % 3
            val base = when {
                mortar -> Color.rgb(198, 190, 178)
                brickVar == 0 -> Color.rgb(184, 78, 56)
                brickVar == 1 -> Color.rgb(166, 68, 48)
                else -> Color.rgb(196, 92, 66)
            }
            shade(base, (if (hi && !mortar) 14f else 0f) + (r - 0.5f) * 20f)
        }

        // 12: Planks (warm oak boards with wood grain, bevels & nail heads)
        drawTile(12) { x, y, r ->
            val plank = y / 8
            val ly = y % 8
            val vSeam = (plank % 2 == 0 && x == 16) || (plank % 2 == 1 && x == 8)
            val seam = ly == 0 || vSeam
            val nail = (ly == 2 || ly == 6) && ((plank % 2 == 0 && x == 14) || (plank % 2 == 1 && x == 10))
            val grain = sin(x * 0.35 + plank * 2.1 + sin(y * 1.1) * 0.8).toFloat() * 10f
            val base = when {
                seam -> Color.rgb(104, 70, 38)
                nail -> Color.rgb(74, 58, 44)
                plank % 2 == 0 -> Color.rgb(202, 156, 94)
                else -> Color.rgb(188, 142, 82)
            }
            shade(base, grain + (if (ly == 1 && !seam) 12f else 0f) + (r - 0.5f) * 12f)
        }

        // 13: Bedrock (fractured dark basalt)
        drawTile(13) { x, y, r ->
            val cell = sin(x * 0.7) * cos(y * 0.7)
            val base = when {
                cell > 0.45 -> Color.rgb(78, 86, 96)
                cell < -0.45 -> Color.rgb(22, 24, 28)
                else -> Color.rgb(46, 50, 58)
            }
            shade(base, (r - 0.5f) * 22f)
        }

        // 14: Water (translucent layered caustic ripples)
        drawTile(14) { x, y, r ->
            val caust = abs(sin(x * 0.38 + y * 0.24) + cos(y * 0.42 - x * 0.18))
            val crest = caust > 1.38
            val a = 174
            when {
                crest -> Color.argb(a + 24, 118, 212, 255)
                caust > 0.9 -> Color.argb(a, 44, 156, 232)
                else -> Color.argb(a, 24, 114 + (r * 16).toInt(), 202)
            }
        }

        // 15: Lava (molten magma veins with cooled dark crust)
        drawTile(15) { x, y, r ->
            val heat = sin(x * 0.36 + cos(y * 0.32) * 1.6) + cos(y * 0.40 + sin(x * 0.28) * 1.4)
            when {
                heat > 1.15 -> Color.rgb(255, 242, 138)
                heat > 0.35 -> Color.rgb(255, 134, 28)
                heat > -0.4 -> Color.rgb(220, 62, 16)
                else -> shade(Color.rgb(92, 24, 14), (r - 0.5f) * 18f)
            }
        }

        // 16..20: High-detail recessed stone ores with crystalline glints
        fun drawOre(idx: Int, veinColor: Int, glowColor: Int) {
            drawTile(idx) { x, y, r ->
                val dx1 = x - 8f; val dy1 = y - 8f
                val dx2 = x - 22f; val dy2 = y - 10f
                val dx3 = x - 11f; val dy3 = y - 23f
                val dx4 = x - 24f; val dy4 = y - 24f
                val d = minOf(
                    dx1 * dx1 + dy1 * dy1,
                    dx2 * dx2 + dy2 * dy2,
                    dx3 * dx3 + dy3 * dy3,
                    dx4 * dx4 + dy4 * dy4,
                )
                val strata = sin(y * 0.42 + sin(x * 0.25) * 1.3).toFloat() * 12f
                when {
                    d < 10.5f -> glowColor
                    d < 22f -> shade(veinColor, (r - 0.5f) * 20f)
                    d < 28f -> Color.rgb(86, 92, 100) // recessed socket shadow
                    else -> shade(Color.rgb(126, 134, 142), strata + (r - 0.5f) * 20f)
                }
            }
        }
        drawOre(16, Color.rgb(34, 38, 44), Color.rgb(74, 80, 90))
        drawOre(17, Color.rgb(208, 168, 134), Color.rgb(246, 218, 192))
        drawOre(18, Color.rgb(236, 182, 30), Color.rgb(255, 240, 128))
        drawOre(19, Color.rgb(28, 198, 236), Color.rgb(172, 255, 255))
        drawOre(20, Color.rgb(28, 192, 82), Color.rgb(154, 255, 178))

        // 21: Snow (soft powder drifts with tiny icy sparkles)
        drawTile(21) { x, y, r ->
            val drift = sin(x * 0.22 + y * 0.18).toFloat() * 10f
            if (r > 0.96f) Color.rgb(255, 255, 255)
            else shade(Color.rgb(232, 242, 250), drift + (r - 0.5f) * 10f)
        }

        // 22: Ice (glacial translucent cyan with crisp fracture streaks)
        drawTile(22) { x, y, r ->
            val streak = abs((x - y) + 6) < 2 || abs((x - y) - 10) < 2
            val a = 198
            if (streak) Color.argb(a + 24, 226, 249, 255)
            else Color.argb(a, 118, 194 + (r * 18).toInt(), 240)
        }

        // 23: Cactus Side
        drawTile(23) { x, y, r ->
            val stripe = x % 8 == 0
            val spine = (x % 8 == 4 && y % 8 == 2)
            when {
                spine -> Color.rgb(228, 232, 196)
                stripe -> Color.rgb(28, 92, 40)
                else -> shade(Color.rgb(54, 146, 68), (r - 0.5f) * 18f)
            }
        }
        // 24: Cactus Top
        drawTile(24) { x, y, r ->
            val border = x <= 1 || y <= 1 || x >= 30 || y >= 30
            if (border) Color.rgb(30, 96, 44) else shade(Color.rgb(68, 158, 76), (r - 0.5f) * 18f)
        }

        // 25: Torch (glowing layered flame + wooden shaft)
        drawTile(25) { x, y, _ ->
            when {
                y in 2..9 && x in 12..19 -> {
                    if (y in 4..8 && x in 14..17) Color.rgb(255, 248, 186)
                    else Color.rgb(255, 162, 34)
                }
                y in 10..31 && x in 14..17 -> Color.rgb(138, 92, 48)
                else -> Color.argb(0, 0, 0, 0)
            }
        }

        // 26: Chest Side
        drawTile(26) { x, y, r ->
            val frame = x < 4 || x > 27 || y < 4 || y > 27 || y in 12..13
            val latch = x in 13..18 && y in 10..16
            when {
                latch -> Color.rgb(250, 212, 74)
                frame -> Color.rgb(88, 50, 22)
                else -> shade(Color.rgb(172, 110, 46), (r - 0.5f) * 16f)
            }
        }
        // 27: Chest Top
        drawTile(27) { x, y, r ->
            val frame = x < 4 || x > 27 || y < 4 || y > 27
            if (frame) Color.rgb(88, 50, 22) else shade(Color.rgb(188, 126, 54), (r - 0.5f) * 14f)
        }
        // 28: Farmland (tilled wet soil furrows)
        drawTile(28) { _, y, r ->
            val furrow = sin(y * 0.85) < -0.25
            if (furrow) shade(Color.rgb(62, 36, 16), (r - 0.5f) * 12f)
            else shade(Color.rgb(98, 60, 30), (r - 0.5f) * 18f)
        }
        // 29: Wheat Crop (rich golden stalks, alpha cutout)
        drawTile(29) { x, y, r ->
            val stalk = (x in 5..7 || x in 11..13 || x in 18..20 || x in 24..26) && y > 6
            val grain = stalk && y in 6..16
            when {
                grain -> shade(Color.rgb(246, 206, 68), (r - 0.5f) * 24f)
                stalk -> shade(Color.rgb(138, 182, 58), (r - 0.5f) * 16f)
                else -> Color.argb(0, 0, 0, 0)
            }
        }
        // 30: Enchanting Table Top
        drawTile(30) { x, y, r ->
            val border = x < 4 || x > 27 || y < 4 || y > 27
            val rune = (x in 10..21 && y in 10..21) && ((x + y) % 3 == 0)
            when {
                rune -> Color.rgb(96, 236, 255)
                border -> Color.rgb(42, 28, 62)
                else -> shade(Color.rgb(172, 48, 92), (r - 0.5f) * 20f)
            }
        }
        // 31: Enchanting Table Side
        drawTile(31) { x, y, r ->
            val corner = (x < 6 || x > 25) && y < 14
            when {
                corner -> Color.rgb(58, 224, 248)
                y < 8 -> Color.rgb(172, 48, 92)
                else -> shade(Color.rgb(42, 26, 64), (r - 0.5f) * 16f)
            }
        }
        // 38: Obsidian (deep volcanic glass with violet sheen)
        drawTile(38) { x, y, r ->
            val glint = sin(x * 0.45 + y * 0.55) > 0.65
            if (glint) Color.rgb(104, 62, 162) else shade(Color.rgb(32, 20, 48), (r - 0.5f) * 16f)
        }
        // 39: Gold Block (beveled brushed bullion)
        drawTile(39) { x, y, r ->
            val bevelHi = x <= 2 || y <= 2
            val bevelLo = x >= 29 || y >= 29
            val shine = abs(x + y - 28) < 4
            when {
                bevelLo -> Color.rgb(196, 134, 18)
                bevelHi || shine -> Color.rgb(255, 240, 128)
                else -> shade(Color.rgb(248, 204, 54), (r - 0.5f) * 14f)
            }
        }
        // 40: Mossy Stone
        drawTile(40) { x, y, r ->
            val moss = sin(x * 0.5 + y * 0.45) + cos(x * 0.35 - y * 0.6) > 0.35
            if (moss) shade(Color.rgb(74, 134, 66), (r - 0.5f) * 20f)
            else shade(Color.rgb(112, 118, 126), (r - 0.5f) * 20f)
        }
        // 41: Boss Altar
        drawTile(41) { x, y, r ->
            val core = x in 10..21 && y in 10..21
            val ring = x in 6..25 && y in 6..25 && !core
            when {
                core -> Color.rgb(255, 48, 102)
                ring -> Color.rgb(255, 186, 62)
                else -> shade(Color.rgb(38, 20, 48), (r - 0.5f) * 16f)
            }
        }

        // 42..47: Phase 3 Living World Cross-Quad Botanical Tiles (alpha cutout!)
        // 42: Tall Grass
        drawTile(42) { x, y, r ->
            val h = 31 - y
            val bladeA = abs(x - (8 + (h * h) / 140)) <= 1 && h in 0..24
            val bladeB = abs(x - (16 - h / 8)) <= 1 && h in 0..29
            val bladeC = abs(x - (23 + (h * h) / 160)) <= 1 && h in 0..22
            val bladeD = abs(x - (12 + h / 6)) <= 1 && h in 0..20
            if (bladeA || bladeB || bladeC || bladeD) {
                val tipLight = (h * 2).toFloat()
                shade(Color.rgb(66, 168, 62), tipLight + (r - 0.5f) * 18f)
            } else Color.argb(0, 0, 0, 0)
        }
        // 43: Red Poppy Flower
        drawTile(43) { x, y, _ ->
            val dx = x - 16f; val dy = y - 10f
            val dist = dx * dx + dy * dy
            when {
                dist < 8f -> Color.rgb(42, 26, 22)
                dist < 38f -> Color.rgb(236, 48, 42)
                x in 15..16 && y in 15..31 -> Color.rgb(52, 148, 54)
                y in 22..26 && (x in 11..14 || x in 17..20) -> Color.rgb(66, 168, 62)
                else -> Color.argb(0, 0, 0, 0)
            }
        }
        // 44: Golden Wildflower
        drawTile(44) { x, y, _ ->
            val dx = x - 16f; val dy = y - 11f
            val dist = dx * dx + dy * dy
            when {
                dist < 7f -> Color.rgb(196, 118, 22)
                dist < 34f -> Color.rgb(255, 218, 56)
                x in 15..16 && y in 15..31 -> Color.rgb(58, 152, 54)
                y in 23..26 && x in 12..19 -> Color.rgb(74, 176, 62)
                else -> Color.argb(0, 0, 0, 0)
            }
        }
        // 45: Dry Desert Shrub
        drawTile(45) { x, y, r ->
            val h = 31 - y
            val twig1 = abs((x - 16) - h / 2) <= 1 && h in 0..22
            val twig2 = abs((x - 16) + h / 2) <= 1 && h in 0..22
            val twig3 = abs(x - 16) <= 1 && h in 0..16
            val twig4 = abs((x - 16) - (h - 6)) <= 1 && h in 6..18
            val twig5 = abs((x - 16) + (h - 6)) <= 1 && h in 6..18
            if (twig1 || twig2 || twig3 || twig4 || twig5) {
                shade(Color.rgb(148, 118, 68), (r - 0.5f) * 24f)
            } else Color.argb(0, 0, 0, 0)
        }
        // 46: Glowing Cave Mushroom
        drawTile(46) { x, y, r ->
            val dx = (x - 16f) / 1.25f; val dy = y - 15f
            val cap = dx * dx + dy * dy < 42f && y <= 17
            val stem = x in 14..18 && y in 16..31
            when {
                cap -> if (r > 0.85f) Color.rgb(206, 252, 255) else Color.rgb(66, 224, 246)
                stem -> Color.rgb(196, 214, 224)
                else -> Color.argb(0, 0, 0, 0)
            }
        }
        // 47: Aquatic Kelp / Seagrass
        drawTile(47) { x, y, r ->
            val sway = (sin(y * 0.38) * 3.5).toInt()
            val frondA = abs(x - (11 + sway)) <= 2 && y in 2..31
            val frondB = abs(x - (21 - sway)) <= 2 && y in 6..31
            if (frondA || frondB) shade(Color.rgb(28, 162, 114), (r - 0.5f) * 24f)
            else Color.argb(0, 0, 0, 0)
        }

        // 32..37: 6 Break Crack Overlay Stages (32px crisp fractures)
        for (stage in 0..5) {
            drawTile(32 + stage) { x, y, r ->
                val d = abs(x - 15.5f) + abs(y - 15.5f)
                val crackLine = (
                    (x in 15..16 || y in 15..16 || abs(x - y) <= 1 || abs(x + y - 31) <= 1) &&
                        d < (stage + 2) * 4.4f
                    )
                val extra = stage >= 2 && r > (0.94f - stage * 0.08f)
                if (crackLine || extra) Color.argb(175 + stage * 12, 16, 20, 24)
                else Color.argb(0, 0, 0, 0)
            }
        }

        // 48..55: V7 Cherry Blossom Grove, Medieval Castle & Glowing Portal Tiles
        // 48: Cherry Wood Side (deep espresso-plum bark with subtle pink lichen highlights)
        drawTile(48) { x, y, r ->
            val grain = sin(x * 1.1 + sin(y * 0.28) * 1.2)
            val fissure = grain < -0.68
            val hi = grain > 0.62
            val knot = (x in 13..18 && y in 11..15) && (abs(x - 15.5f) + abs(y - 13f) < 3.5f)
            val base = when {
                knot -> Color.rgb(36, 18, 26)
                fissure -> Color.rgb(38, 19, 28)
                hi -> Color.rgb(88, 50, 62)
                else -> Color.rgb(66, 34, 45)
            }
            shade(base, (r - 0.5f) * 14f)
        }
        // 49: Cherry Wood Top (dark plum bark rim + warm pale blush growth rings)
        drawTile(49) { x, y, r ->
            val d = maxOf(abs(x - 15.5f), abs(y - 15.5f))
            val radial = sqrt(((x - 15.5f) * (x - 15.5f) + (y - 15.5f) * (y - 15.5f)).toDouble()).toFloat()
            val ring = sin(radial * 1.45)
            val base = when {
                d > 13.5f -> Color.rgb(52, 24, 34)
                d > 11.8f -> Color.rgb(104, 62, 74)
                ring > 0.2 -> Color.rgb(228, 188, 182)
                else -> Color.rgb(198, 152, 148)
            }
            shade(base, (r - 0.5f) * 12f)
        }
        // 50: Cherry Leaves (lush layered pink blossom clusters with crisp cutout gaps)
        drawTile(50) { x, y, r ->
            val cluster = sin(x * 0.78 + y * 0.42) * cos(y * 0.82 - x * 0.48)
            val gap = cluster < -0.58 && ((x + y) % 3 == 0)
            when {
                gap -> Color.argb(0, 0, 0, 0)
                cluster > 0.52 -> shade(Color.rgb(255, 224, 236), (r - 0.5f) * 14f)
                cluster > 0.08 -> shade(Color.rgb(252, 178, 208), (r - 0.5f) * 18f)
                cluster < -0.22 -> shade(Color.rgb(218, 108, 152), (r - 0.5f) * 18f)
                else -> shade(Color.rgb(244, 148, 188), (r - 0.5f) * 18f)
            }
        }
        // 51: Pink Petals (scattered cherry blossoms on green tufts, alpha cutout)
        drawTile(51) { x, y, r ->
            val p1 = (x - 8) * (x - 8) + (y - 24) * (y - 24)
            val p2 = (x - 20) * (x - 20) + (y - 20) * (y - 20)
            val p3 = (x - 14) * (x - 14) + (y - 27) * (y - 27)
            val p4 = (x - 24) * (x - 24) + (y - 26) * (y - 26)
            val stem = (y >= 26 && (x in 7..9 || x in 19..21 || x in 13..15))
            when {
                p1 < 10 || p2 < 12 || p3 < 8 || p4 < 9 -> shade(Color.rgb(255, 198, 224), (r - 0.5f) * 20f)
                p1 < 16 || p2 < 18 -> Color.rgb(244, 128, 178)
                stem -> Color.rgb(72, 158, 64)
                else -> Color.argb(0, 0, 0, 0)
            }
        }
        // 52: Portal Obsidian Frame (dark volcanic glass with bright violet energy cracks)
        drawTile(52) { x, y, r ->
            val vein = sin(x * 0.55 + sin(y * 0.4) * 1.4) + cos(y * 0.6)
            when {
                vein > 1.25 -> Color.rgb(218, 92, 255)
                vein > 0.7 -> Color.rgb(122, 46, 178)
                else -> shade(Color.rgb(28, 16, 44), (r - 0.5f) * 14f)
            }
        }
        // 53: Portal Core (swirling glowing magenta-violet energy vortex)
        drawTile(53) { x, y, r ->
            val dx = x - 15.5f; val dy = y - 15.5f
            val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
            val swirl = sin(dist * 0.75 + kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat() * 3.0f)
            val wave = sin(x * 0.45 + y * 0.35) * cos(x * 0.32 - y * 0.48)
            val lum = swirl * 0.55f + wave * 0.45f
            when {
                lum > 0.45f -> Color.argb(228, 252, 176, 255)
                lum > 0.0f -> Color.argb(214, 214, 68, 255)
                lum > -0.45f -> Color.argb(202, 156, 32, 232)
                else -> Color.argb(190, 96, 18, 168 + (r * 24).toInt())
            }
        }
        // 54: Castle Stone (carved medieval ashlar masonry with warm limestone tint)
        drawTile(54) { x, y, r ->
            val row = y / 8
            val off = if (row % 2 == 0) 0 else 8
            val lx = (x + off) % 16
            val ly = y % 8
            val mortar = lx == 0 || ly == 0
            val bevelHi = lx == 1 || ly == 1
            val bevelLo = lx == 15 || ly == 7
            val blockVar = (row * 13 + ((x + off) / 16) * 7) % 4
            val base = when {
                mortar -> Color.rgb(66, 70, 76)
                blockVar == 0 -> Color.rgb(156, 160, 164)
                blockVar == 1 -> Color.rgb(142, 146, 150)
                blockVar == 2 -> Color.rgb(168, 168, 164)
                else -> Color.rgb(132, 138, 144)
            }
            val delta = (if (bevelHi && !mortar) 14f else if (bevelLo && !mortar) -14f else 0f) + (r - 0.5f) * 14f
            shade(base, delta)
        }
        // 55: Castle Roof (dark slate medieval shingles with cool blue-gray sheen)
        drawTile(55) { x, y, r ->
            val row = y / 6
            val off = if (row % 2 == 0) 0 else 4
            val lx = (x + off) % 8
            val ly = y % 6
            val edge = ly == 0 || (lx == 0 && ly > 1)
            val hi = ly == 1
            val base = when {
                edge -> Color.rgb(34, 42, 54)
                (row + ((x + off) / 8)) % 3 == 0 -> Color.rgb(74, 88, 108)
                else -> Color.rgb(58, 70, 88)
            }
            shade(base, (if (hi) 16f else 0f) + (r - 0.5f) * 12f)
        }

        bmp.setPixels(pixels, 0, ATLAS_PX, 0, 0, ATLAS_PX, ATLAS_PX)
        return bmp
    }

    /**
     * Builds a real tangent-space normal map from tile luminance gradients so directional
     * sunlight highlights stone cracks, bricks, wood planks, bark grooves, and ore sockets.
     */
    fun generateNormalMap(albedo: Bitmap): Bitmap {
        val w = albedo.width
        val h = albedo.height
        val total = w * h
        val srcPixels = IntArray(total)
        albedo.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val dstPixels = IntArray(total)
        val lum = FloatArray(total)
        val inv255 = 1f / 255f
        for (i in 0 until total) {
            val c = srcPixels[i]
            val a = (c ushr 24) and 0xFF
            lum[i] = if (a < 20) 0.5f
            else (((c ushr 16) and 0xFF) * 0.299f + ((c ushr 8) and 0xFF) * 0.587f + (c and 0xFF) * 0.114f) * inv255
        }
        val strength = 3.0f
        for (y in 0 until h) {
            val rowOff = y * w
            val ty = (y / TILE_PX) * TILE_PX
            val y0 = (ty + ((y - ty - 1 + TILE_PX) % TILE_PX)).coerceIn(0, h - 1) * w
            val y1 = (ty + ((y - ty + 1) % TILE_PX)).coerceIn(0, h - 1) * w
            for (x in 0 until w) {
                val tx = (x / TILE_PX) * TILE_PX
                val x0 = (tx + ((x - tx - 1 + TILE_PX) % TILE_PX)).coerceIn(0, w - 1)
                val x1 = (tx + ((x - tx + 1) % TILE_PX)).coerceIn(0, w - 1)

                val dx = (lum[rowOff + x1] - lum[rowOff + x0]) * strength
                val dy = (lum[y1 + x] - lum[y0 + x]) * strength
                val nxRaw = -dx
                val nyRaw = -dy
                val inv = 1f / sqrt(nxRaw * nxRaw + nyRaw * nyRaw + 1f)
                val nx = nxRaw * inv
                val ny = nyRaw * inv
                val nz = inv

                val nr = ((nx * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val ng = ((ny * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val nb = ((nz * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                dstPixels[rowOff + x] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        val normals = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        normals.setPixels(dstPixels, 0, w, 0, 0, w, h)
        return normals
    }

    private fun shade(color: Int, delta: Float): Int {
        val d = delta.toInt()
        val r = (((color ushr 16) and 0xFF) + d).coerceIn(0, 255)
        val g = (((color ushr 8) and 0xFF) + d).coerceIn(0, 255)
        val b = ((color and 0xFF) + d).coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun uvBounds(tileIdx: Int): FloatArray {
        val col = tileIdx % GRID
        val row = tileIdx / GRID
        val step = 1f / GRID
        val pad = 0.0008f // tuned for 64px tiles inside 1024px atlas
        val u0 = col * step + pad
        val v0 = row * step + pad
        val u1 = (col + 1) * step - pad
        val v1 = (row + 1) * step - pad
        return floatArrayOf(u0, v0, u1, v1)
    }
}
