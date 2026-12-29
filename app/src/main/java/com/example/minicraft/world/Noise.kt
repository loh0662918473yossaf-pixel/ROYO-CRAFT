package com.example.minicraft.world

import kotlin.math.floor

/**
 * Deterministic seeded 2D/3D gradient-value noise with fBM support.
 * Safe for pure JVM tests and fast on mobile devices.
 */
class SeededNoise(val seed: Long) {

    private fun hash2(x: Int, z: Int, salt: Long): Int {
        var h = seed xor salt
        h = h xor (x.toLong() * 374761393L)
        h = h xor (z.toLong() * 668265263L)
        h = (h xor (h ushr 13)) * 1274126177L
        return (h xor (h ushr 16)).toInt()
    }

    private fun hash3(x: Int, y: Int, z: Int, salt: Long): Int {
        var h = seed xor salt
        h = h xor (x.toLong() * 374761393L)
        h = h xor (y.toLong() * 2147483647L)
        h = h xor (z.toLong() * 668265263L)
        h = (h xor (h ushr 13)) * 1274126177L
        return (h xor (h ushr 16)).toInt()
    }

    private fun fade(t: Double): Double = t * t * t * (t * (t * 6.0 - 15.0) + 10.0)
    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    private fun val2(x: Int, z: Int, salt: Long): Double =
        (hash2(x, z, salt) and 0xFFFF).toDouble() / 65535.0 * 2.0 - 1.0

    private fun val3(x: Int, y: Int, z: Int, salt: Long): Double =
        (hash3(x, y, z, salt) and 0xFFFF).toDouble() / 65535.0 * 2.0 - 1.0

    fun noise2(x: Double, z: Double, salt: Long = 0L): Double {
        val ix = floor(x).toInt()
        val iz = floor(z).toInt()
        val fx = fade(x - ix)
        val fz = fade(z - iz)
        val n00 = val2(ix, iz, salt)
        val n10 = val2(ix + 1, iz, salt)
        val n01 = val2(ix, iz + 1, salt)
        val n11 = val2(ix + 1, iz + 1, salt)
        return lerp(lerp(n00, n10, fx), lerp(n01, n11, fx), fz)
    }

    fun noise3(x: Double, y: Double, z: Double, salt: Long = 0L): Double {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val iz = floor(z).toInt()
        val fx = fade(x - ix)
        val fy = fade(y - iy)
        val fz = fade(z - iz)

        val n000 = val3(ix, iy, iz, salt)
        val n100 = val3(ix + 1, iy, iz, salt)
        val n010 = val3(ix, iy + 1, iz, salt)
        val n110 = val3(ix + 1, iy + 1, iz, salt)
        val n001 = val3(ix, iy, iz + 1, salt)
        val n101 = val3(ix + 1, iy, iz + 1, salt)
        val n011 = val3(ix, iy + 1, iz + 1, salt)
        val n111 = val3(ix + 1, iy + 1, iz + 1, salt)

        val nx00 = lerp(n000, n100, fx)
        val nx10 = lerp(n010, n110, fx)
        val nx01 = lerp(n001, n101, fx)
        val nx11 = lerp(n011, n111, fx)
        val nxy0 = lerp(nx00, nx10, fy)
        val nxy1 = lerp(nx01, nx11, fy)
        return lerp(nxy0, nxy1, fz)
    }

    fun fbm2(x: Double, z: Double, octaves: Int = 4, salt: Long = 0L): Double {
        var total = 0.0
        var amp = 1.0
        var freq = 1.0
        var maxAmp = 0.0
        for (i in 0 until octaves) {
            total += noise2(x * freq, z * freq, salt + i * 97L) * amp
            maxAmp += amp
            amp *= 0.5
            freq *= 2.02
        }
        return total / maxAmp
    }

    fun random01(x: Int, y: Int, z: Int, salt: Long = 1337L): Double =
        (hash3(x, y, z, salt) and 0xFFFFFF).toDouble() / 0xFFFFFF.toDouble()
}
