package com.example.minicraft.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.minicraft.core.SoundGroup
import com.example.minicraft.core.WeatherType
import com.example.minicraft.world.Biome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class AudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null
    private val sampleRate = 22050
    private val rng = Random(77)

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var soundVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.45f

    enum class AmbientProfile {
        PLAINS_BREEZE, FOREST_BIRDS, MOUNTAIN_WIND, OCEAN_WAVES, CAVE_DRIPS, UNDERWATER_HUM, STORM_RAIN
    }

    private var ambientJob: Job? = null
    @Volatile var currentAmbient: AmbientProfile = AmbientProfile.PLAINS_BREEZE
        private set

    fun updateAmbienceContext(biome: Biome, weather: WeatherType, altitudeY: Float, isUnderwater: Boolean) {
        currentAmbient = selectAmbientProfile(biome, weather, altitudeY, isUnderwater)
    }

    fun startMusic() {
        if (musicJob?.isActive != true) {
            musicJob = scope.launch {
                val notes = listOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 329.63, 392.00)
                var idx = 0
                while (isActive) {
                    if (musicEnabled && musicVolume > 0.01f) {
                        val f1 = notes[idx % notes.size]
                        val f2 = f1 * 0.5
                        playTone(
                            samples = synthesizePad(f1, f2, durationSec = 2.6f),
                            gain = musicVolume * 0.14f,
                        )
                        idx++
                    }
                    delay(3200L)
                }
            }
        }
        if (ambientJob?.isActive != true) {
            ambientJob = scope.launch {
                while (isActive) {
                    if (soundEnabled && soundVolume > 0.02f) {
                        val (samples, gainMul, pauseMs) = when (currentAmbient) {
                            AmbientProfile.STORM_RAIN -> Triple(synthesizeNoiseBurst(1.1f, 340f, 0.85f), 0.11f, 950L)
                            AmbientProfile.MOUNTAIN_WIND -> Triple(synthesizeNoiseBurst(1.2f, 180f, 0.72f), 0.09f, 1800L)
                            AmbientProfile.OCEAN_WAVES -> Triple(synthesizeNoiseBurst(1.4f, 120f, 0.68f), 0.10f, 2100L)
                            AmbientProfile.CAVE_DRIPS -> Triple(synthesizeChime(880.0, 620.0, 0.08f), 0.07f, 2600L)
                            AmbientProfile.UNDERWATER_HUM -> Triple(synthesizePad(110.0, 82.4, 1.4f), 0.10f, 1600L)
                            AmbientProfile.FOREST_BIRDS -> Triple(synthesizeSweep(1240.0, 1780.0, 0.11f), 0.06f, 2900L)
                            AmbientProfile.PLAINS_BREEZE -> Triple(synthesizeNoiseBurst(0.9f, 260f, 0.55f), 0.05f, 3400L)
                        }
                        playTone(samples, soundVolume * gainMul)
                        delay(pauseMs)
                    } else {
                        delay(1500L)
                    }
                }
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        ambientJob?.cancel()
        ambientJob = null
    }

    companion object {
        fun selectAmbientProfile(
            biome: Biome,
            weather: WeatherType,
            altitudeY: Float,
            isUnderwater: Boolean,
        ): AmbientProfile = when {
            isUnderwater -> AmbientProfile.UNDERWATER_HUM
            weather == WeatherType.RAIN || weather == WeatherType.STORM -> AmbientProfile.STORM_RAIN
            altitudeY < 19f -> AmbientProfile.CAVE_DRIPS
            biome == Biome.OCEAN || biome == Biome.BEACH || biome == Biome.RIVER -> AmbientProfile.OCEAN_WAVES
            biome == Biome.MOUNTAINS || biome == Biome.SNOWY || altitudeY > 36f -> AmbientProfile.MOUNTAIN_WIND
            biome == Biome.FOREST || biome == Biome.SWAMP -> AmbientProfile.FOREST_BIRDS
            else -> AmbientProfile.PLAINS_BREEZE
        }
    }

    fun playFootstep(group: SoundGroup) {
        if (!soundEnabled) return
        scope.launch {
            val baseFreq = when (group) {
                SoundGroup.GRASS -> 140f
                SoundGroup.DIRT -> 110f
                SoundGroup.STONE -> 260f
                SoundGroup.WOOD -> 185f
                SoundGroup.SAND -> 160f
                SoundGroup.SNOW -> 210f
                SoundGroup.WATER -> 320f
                SoundGroup.GLASS -> 520f
                SoundGroup.LAVA -> 95f
            }
            val data = synthesizeNoiseBurst(0.08f, baseFreq, 0.45f)
            playTone(data, soundVolume * 0.25f)
        }
    }

    fun playBlockBreak(group: SoundGroup) {
        if (!soundEnabled) return
        scope.launch {
            val freq = when (group) {
                SoundGroup.STONE -> 240f
                SoundGroup.GLASS -> 880f
                SoundGroup.WOOD -> 170f
                SoundGroup.SAND, SoundGroup.SNOW -> 300f
                else -> 140f
            }
            val data = synthesizeNoiseBurst(0.16f, freq, 0.78f)
            playTone(data, soundVolume * 0.42f)
        }
    }

    fun playBlockPlace(group: SoundGroup) {
        if (!soundEnabled) return
        scope.launch {
            val freq = when (group) {
                SoundGroup.STONE -> 210f
                SoundGroup.WOOD -> 160f
                SoundGroup.GLASS -> 620f
                else -> 130f
            }
            val data = synthesizeThud(freq, 0.09f)
            playTone(data, soundVolume * 0.4f)
        }
    }

    fun playPickup() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeChime(587.33, 880.0, 0.14f)
            playTone(data, soundVolume * 0.35f)
        }
    }

    fun playCraft() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeChime(440.0, 659.25, 0.18f)
            playTone(data, soundVolume * 0.38f)
        }
    }

    fun playSwing() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeNoiseBurst(0.07f, 480f, 0.28f)
            playTone(data, soundVolume * 0.22f)
        }
    }

    fun playHit() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeThud(95f, 0.14f)
            playTone(data, soundVolume * 0.55f)
        }
    }

    fun playCreature(isHostile: Boolean) {
        if (!soundEnabled) return
        scope.launch {
            val data = if (isHostile) {
                synthesizeSweep(170.0, 82.0, 0.28f)
            } else {
                synthesizeSweep(290.0, 360.0, 0.20f)
            }
            playTone(data, soundVolume * 0.28f)
        }
    }

    fun playThunder() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeNoiseBurst(0.95f, 65f, 0.9f)
            playTone(data, soundVolume * 0.48f)
        }
    }

    fun playUiClick() {
        if (!soundEnabled) return
        scope.launch {
            val data = synthesizeThud(520f, 0.045f)
            playTone(data, soundVolume * 0.25f)
        }
    }

    private fun synthesizePad(f1: Double, f2: Double, durationSec: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = (sin(PI * (t / durationSec))).coerceIn(0.0, 1.0) * exp(-t * 0.85)
            val s = sin(2.0 * PI * f1 * t) * 0.65 + sin(2.0 * PI * f2 * t) * 0.35
            buf[i] = (s * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buf
    }

    private fun synthesizeThud(freq: Float, durationSec: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 28.0)
            val f = freq * (1.0 - t * 2.5).coerceAtLeast(0.4)
            val s = sin(2.0 * PI * f * t) + (rng.nextFloat() * 2f - 1f) * 0.2
            buf[i] = (s * env * 0.7 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buf
    }

    private fun synthesizeChime(f1: Double, f2: Double, durationSec: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val freq = if (t < durationSec * 0.45f) f1 else f2
            val env = exp(-t * 14.0)
            val s = sin(2.0 * PI * freq * t)
            buf[i] = (s * env * 0.6 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buf
    }

    private fun synthesizeSweep(fStart: Double, fEnd: Double, durationSec: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val p = i.toDouble() / len
            val freq = fStart + (fEnd - fStart) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * p) * exp(-p * 1.4)
            val s = sin(phase) * 0.75 + sin(phase * 1.5) * 0.25
            buf[i] = (s * env * 0.55 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buf
    }

    private fun synthesizeNoiseBurst(durationSec: Float, toneHz: Float, roughness: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        var low = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * (6.5 / durationSec).coerceAtLeast(3.0))
            val n = rng.nextFloat() * 2f - 1f
            low = low * 0.72f + n * 0.28f
            val s = (low * roughness + sin(2.0 * PI * toneHz * t).toFloat() * (1f - roughness * 0.5f))
            buf[i] = (s * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buf
    }

    private fun playTone(samples: ShortArray, gain: Float) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.setVolume(gain.coerceIn(0f, 1f))
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(((samples.size.toFloat() / sampleRate) * 1000f).toLong() + 40L)
            track.release()
        } catch (_: Throwable) {
            // Silently ignore in headless/JVM test environments
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
