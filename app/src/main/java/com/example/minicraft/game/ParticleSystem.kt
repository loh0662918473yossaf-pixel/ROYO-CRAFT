package com.example.minicraft.game

import com.example.minicraft.core.WeatherType
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pooled zero-allocation 3D particle system with living-world atmospheric effects:
 * block debris, footsteps, weather (rain/snow/storm), falling leaves, fireflies/butterflies,
 * water splashes, cave spores, dust motes, and mountain wind streaks.
 */
class ParticleSystem(val maxParticles: Int = 380) {
    val active = BooleanArray(maxParticles)
    val x = FloatArray(maxParticles)
    val y = FloatArray(maxParticles)
    val z = FloatArray(maxParticles)
    val vx = FloatArray(maxParticles)
    val vy = FloatArray(maxParticles)
    val vz = FloatArray(maxParticles)
    val r = FloatArray(maxParticles)
    val g = FloatArray(maxParticles)
    val b = FloatArray(maxParticles)
    val size = FloatArray(maxParticles)
    val life = FloatArray(maxParticles)
    val maxLife = FloatArray(maxParticles)
    val isGravity = BooleanArray(maxParticles)
    val kind = ByteArray(maxParticles) // 0=normal, 1=leaf, 2=firefly/butterfly, 3=windstreak, 4=spore, 5=cherry petal

    private var cursor = 0
    private var swayClock = 0f
    private val rng = Random(42)

    private fun allocate(): Int {
        for (i in 0 until maxParticles) {
            val idx = (cursor + i) % maxParticles
            if (!active[idx]) {
                cursor = (idx + 1) % maxParticles
                return idx
            }
        }
        val idx = cursor
        cursor = (cursor + 1) % maxParticles
        return idx
    }

    fun spawnBlockBreak(bx: Int, by: Int, bz: Int, colorHex: Long, count: Int = 14) {
        val cr = ((colorHex shr 16) and 0xFF) / 255f
        val cg = ((colorHex shr 8) and 0xFF) / 255f
        val cb = (colorHex and 0xFF) / 255f
        for (i in 0 until count) {
            val idx = allocate()
            active[idx] = true
            x[idx] = bx + 0.15f + rng.nextFloat() * 0.7f
            y[idx] = by + 0.15f + rng.nextFloat() * 0.7f
            z[idx] = bz + 0.15f + rng.nextFloat() * 0.7f
            vx[idx] = (rng.nextFloat() - 0.5f) * 3.8f
            vy[idx] = 1.6f + rng.nextFloat() * 3.2f
            vz[idx] = (rng.nextFloat() - 0.5f) * 3.8f
            val shade = 0.78f + rng.nextFloat() * 0.3f
            r[idx] = (cr * shade).coerceIn(0f, 1f)
            g[idx] = (cg * shade).coerceIn(0f, 1f)
            b[idx] = (cb * shade).coerceIn(0f, 1f)
            size[idx] = 0.08f + rng.nextFloat() * 0.08f
            maxLife[idx] = 0.45f + rng.nextFloat() * 0.45f
            life[idx] = maxLife[idx]
            isGravity[idx] = true
            kind[idx] = 0
        }
    }

    fun spawnFootstep(px: Float, py: Float, pz: Float, colorHex: Long) {
        val cr = ((colorHex shr 16) and 0xFF) / 255f
        val cg = ((colorHex shr 8) and 0xFF) / 255f
        val cb = (colorHex and 0xFF) / 255f
        for (i in 0 until 3) {
            val idx = allocate()
            active[idx] = true
            x[idx] = px + (rng.nextFloat() - 0.5f) * 0.3f
            y[idx] = py + 0.06f
            z[idx] = pz + (rng.nextFloat() - 0.5f) * 0.3f
            vx[idx] = (rng.nextFloat() - 0.5f) * 0.9f
            vy[idx] = 0.6f + rng.nextFloat() * 0.8f
            vz[idx] = (rng.nextFloat() - 0.5f) * 0.9f
            r[idx] = cr; g[idx] = cg; b[idx] = cb
            size[idx] = 0.07f
            maxLife[idx] = 0.28f + rng.nextFloat() * 0.16f
            life[idx] = maxLife[idx]
            isGravity[idx] = true
            kind[idx] = 0
        }
    }

    fun spawnWaterSplash(px: Float, py: Float, pz: Float, count: Int = 10) {
        for (i in 0 until count) {
            val idx = allocate()
            active[idx] = true
            x[idx] = px + (rng.nextFloat() - 0.5f) * 0.6f
            y[idx] = py + 0.1f
            z[idx] = pz + (rng.nextFloat() - 0.5f) * 0.6f
            vx[idx] = (rng.nextFloat() - 0.5f) * 2.6f
            vy[idx] = 2.0f + rng.nextFloat() * 2.8f
            vz[idx] = (rng.nextFloat() - 0.5f) * 2.6f
            r[idx] = 0.62f; g[idx] = 0.88f; b[idx] = 1.0f
            size[idx] = 0.075f + rng.nextFloat() * 0.05f
            maxLife[idx] = 0.42f + rng.nextFloat() * 0.28f
            life[idx] = maxLife[idx]
            isGravity[idx] = true
            kind[idx] = 0
        }
    }

    fun spawnFallingLeaf(px: Float, py: Float, pz: Float) {
        val idx = allocate()
        active[idx] = true
        x[idx] = px + (rng.nextFloat() - 0.5f) * 14f
        y[idx] = py + 3.5f + rng.nextFloat() * 5.5f
        z[idx] = pz + (rng.nextFloat() - 0.5f) * 14f
        vx[idx] = 0.45f + rng.nextFloat() * 0.55f
        vy[idx] = -0.75f - rng.nextFloat() * 0.45f
        vz[idx] = (rng.nextFloat() - 0.5f) * 0.45f
        when (rng.nextInt(3)) {
            0 -> { r[idx] = 0.34f; g[idx] = 0.72f; b[idx] = 0.26f }
            1 -> { r[idx] = 0.56f; g[idx] = 0.78f; b[idx] = 0.24f }
            else -> { r[idx] = 0.88f; g[idx] = 0.66f; b[idx] = 0.22f }
        }
        size[idx] = 0.095f
        maxLife[idx] = 4.2f
        life[idx] = maxLife[idx]
        isGravity[idx] = false
        kind[idx] = 1
    }

    fun spawnCherryPetal(px: Float, py: Float, pz: Float) {
        val idx = allocate()
        active[idx] = true
        x[idx] = px + (rng.nextFloat() - 0.5f) * 18f
        y[idx] = py + 3.0f + rng.nextFloat() * 6.5f
        z[idx] = pz + (rng.nextFloat() - 0.5f) * 18f
        vx[idx] = 0.65f + rng.nextFloat() * 0.55f
        vy[idx] = -0.58f - rng.nextFloat() * 0.35f
        vz[idx] = (rng.nextFloat() - 0.5f) * 0.5f
        when (rng.nextInt(3)) {
            0 -> { r[idx] = 1.0f; g[idx] = 0.72f; b[idx] = 0.84f }
            1 -> { r[idx] = 0.98f; g[idx] = 0.58f; b[idx] = 0.76f }
            else -> { r[idx] = 1.0f; g[idx] = 0.86f; b[idx] = 0.92f }
        }
        size[idx] = 0.105f
        maxLife[idx] = 5.0f
        life[idx] = maxLife[idx]
        isGravity[idx] = false
        kind[idx] = 5
    }

    fun spawnFireflyOrButterfly(px: Float, py: Float, pz: Float, isNight: Boolean) {
        val idx = allocate()
        active[idx] = true
        x[idx] = px + (rng.nextFloat() - 0.5f) * 16f
        y[idx] = py + 0.5f + rng.nextFloat() * 3.5f
        z[idx] = pz + (rng.nextFloat() - 0.5f) * 16f
        vx[idx] = (rng.nextFloat() - 0.5f) * 1.1f
        vy[idx] = (rng.nextFloat() - 0.5f) * 0.35f
        vz[idx] = (rng.nextFloat() - 0.5f) * 1.1f
        if (isNight) {
            r[idx] = 1.0f; g[idx] = 0.94f; b[idx] = 0.42f
            size[idx] = 0.085f
        } else {
            when (rng.nextInt(3)) {
                0 -> { r[idx] = 1.0f; g[idx] = 0.78f; b[idx] = 0.24f }
                1 -> { r[idx] = 0.42f; g[idx] = 0.86f; b[idx] = 1.0f }
                else -> { r[idx] = 1.0f; g[idx] = 0.46f; b[idx] = 0.68f }
            }
            size[idx] = 0.11f
        }
        maxLife[idx] = 3.8f + rng.nextFloat() * 2.2f
        life[idx] = maxLife[idx]
        isGravity[idx] = false
        kind[idx] = 2
    }

    fun spawnCaveSpore(px: Float, py: Float, pz: Float) {
        val idx = allocate()
        active[idx] = true
        x[idx] = px + (rng.nextFloat() - 0.5f) * 10f
        y[idx] = py + (rng.nextFloat() - 0.3f) * 4f
        z[idx] = pz + (rng.nextFloat() - 0.5f) * 10f
        vx[idx] = (rng.nextFloat() - 0.5f) * 0.22f
        vy[idx] = 0.18f + rng.nextFloat() * 0.24f
        vz[idx] = (rng.nextFloat() - 0.5f) * 0.22f
        r[idx] = 0.45f; g[idx] = 0.94f; b[idx] = 1.0f
        size[idx] = 0.06f
        maxLife[idx] = 3.5f
        life[idx] = maxLife[idx]
        isGravity[idx] = false
        kind[idx] = 4
    }

    fun spawnWindStreak(px: Float, py: Float, pz: Float) {
        val idx = allocate()
        active[idx] = true
        x[idx] = px - 8f + rng.nextFloat() * 16f
        y[idx] = py + rng.nextFloat() * 4.5f
        z[idx] = pz + (rng.nextFloat() - 0.5f) * 14f
        vx[idx] = 5.5f + rng.nextFloat() * 2.5f
        vy[idx] = -0.3f
        vz[idx] = 0.8f
        r[idx] = 0.92f; g[idx] = 0.96f; b[idx] = 1.0f
        size[idx] = 0.05f
        maxLife[idx] = 1.2f
        life[idx] = maxLife[idx]
        isGravity[idx] = false
        kind[idx] = 3
    }

    fun spawnBurst(px: Float, py: Float, pz: Float, cr: Float, cg: Float, cb: Float, count: Int = 10) {
        for (i in 0 until count) {
            val idx = allocate()
            active[idx] = true
            x[idx] = px
            y[idx] = py
            z[idx] = pz
            vx[idx] = (rng.nextFloat() - 0.5f) * 3.5f
            vy[idx] = 1.2f + rng.nextFloat() * 2.5f
            vz[idx] = (rng.nextFloat() - 0.5f) * 3.5f
            r[idx] = cr; g[idx] = cg; b[idx] = cb
            size[idx] = 0.09f
            maxLife[idx] = 0.35f + rng.nextFloat() * 0.35f
            life[idx] = maxLife[idx]
            isGravity[idx] = false
            kind[idx] = 0
        }
    }

    fun spawnWeatherAround(px: Float, py: Float, pz: Float, weather: WeatherType, budget: Int) {
        if (weather == WeatherType.CLEAR) return
        val isSnow = weather == WeatherType.SNOW
        val spawnCount = if (weather == WeatherType.STORM) budget / 10 else budget / 16
        for (i in 0 until spawnCount.coerceAtLeast(1)) {
            val idx = allocate()
            active[idx] = true
            x[idx] = px + (rng.nextFloat() - 0.5f) * 24f
            y[idx] = py + 5f + rng.nextFloat() * 10f
            z[idx] = pz + (rng.nextFloat() - 0.5f) * 24f
            vx[idx] = if (isSnow) (rng.nextFloat() - 0.5f) * 1.1f else -0.6f
            vy[idx] = if (isSnow) -2.2f - rng.nextFloat() * 1.2f else -14.5f - rng.nextFloat() * 3f
            vz[idx] = if (isSnow) (rng.nextFloat() - 0.5f) * 1.1f else -0.3f
            if (isSnow) {
                r[idx] = 0.94f; g[idx] = 0.97f; b[idx] = 1.0f
                size[idx] = 0.11f
                maxLife[idx] = 2.6f
            } else {
                r[idx] = 0.58f; g[idx] = 0.78f; b[idx] = 0.98f
                size[idx] = 0.06f
                maxLife[idx] = 0.95f
            }
            life[idx] = maxLife[idx]
            isGravity[idx] = false
            kind[idx] = 0
        }
    }

    fun update(dt: Float) {
        swayClock += dt
        for (i in 0 until maxParticles) {
            if (!active[i]) continue
            life[i] -= dt
            if (life[i] <= 0f) {
                active[i] = false
                continue
            }
            if (isGravity[i]) vy[i] -= 13.5f * dt
            when (kind[i].toInt()) {
                1, 5 -> {
                    // Gently spiraling falling leaf or cherry blossom petal
                    val amp = if (kind[i].toInt() == 5) 0.82f else 0.55f
                    x[i] += (vx[i] + sin(swayClock * 2.1f + i) * amp) * dt
                    y[i] += vy[i] * dt
                    z[i] += (vz[i] + sin(swayClock * 1.6f + i * 0.5f) * 0.45f) * dt
                }
                2 -> {
                    // Fluttering butterfly / bobbing firefly
                    x[i] += vx[i] * dt
                    y[i] += (vy[i] + sin(swayClock * 4.2f + i) * 0.45f) * dt
                    z[i] += vz[i] * dt
                }
                else -> {
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                    z[i] += vz[i] * dt
                }
            }
        }
    }

    fun activeCount(): Int {
        var c = 0
        for (i in 0 until maxParticles) if (active[i]) c++
        return c
    }

    fun clear() {
        active.fill(false)
    }
}
