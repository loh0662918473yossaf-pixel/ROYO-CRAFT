package com.example.minicraft.graphics

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.HardwareProfileUi

/**
 * Analyzes device hardware capabilities (CPU cores, RAM, display resolution/refresh, OpenGL renderer)
 * and monitors rolling frame times + memory pressure to adapt graphics quality safely.
 */
class SmartGraphicsEngine(private val context: Context?) {
    private val frameWindow = FloatArray(60)
    private var frameIdx = 0
    private var frameCount = 0
    private var cooldownSec = 0f
    private var glRenderer: String = "OpenGL ES 2.0"

    @Volatile var profile: HardwareProfileUi = HardwareProfileUi()
        private set

    @Volatile var adaptiveQuality: GraphicsQuality = GraphicsQuality.MEDIUM
        private set

    @Volatile var adaptiveRenderDistance: Int = 3
        private set

    init {
        analyzeHardware()
    }

    fun setGlRenderer(name: String) {
        glRenderer = name.ifBlank { "OpenGL ES 2.0" }
        analyzeHardware()
    }

    fun analyzeHardware(): HardwareProfileUi {
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        var totalRamMb = 4096L
        var availRamMb = 2048L
        var width = 1280
        var height = 720
        var refreshHz = 60f

        context?.let { ctx ->
            runCatching {
                val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (am != null) {
                    val info = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(info)
                    totalRamMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
                    availRamMb = (info.availMem / (1024L * 1024L)).coerceAtLeast(128L)
                }
            }
            runCatching {
                val dm = ctx.getSystemService(DisplayManager::class.java)
                val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                if (display != null) {
                    refreshHz = display.refreshRate.coerceAtLeast(30f)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val wm = ctx.getSystemService(WindowManager::class.java)
                    val bounds = wm?.maximumWindowMetrics?.bounds
                    if (bounds != null) {
                        width = bounds.width()
                        height = bounds.height()
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val dmLegacy = DisplayMetrics()
                    @Suppress("DEPRECATION")
                    display?.getRealMetrics(dmLegacy)
                    if (dmLegacy.widthPixels > 0) {
                        width = dmLegacy.widthPixels
                        height = dmLegacy.heightPixels
                    }
                }
            }
        }

        val recommended = classifyHardware(cpuCores, totalRamMb, width * height, glRenderer)
        val pressure = (((totalRamMb - availRamMb).toFloat() / totalRamMb.coerceAtLeast(1L)) * 100f).toInt().coerceIn(0, 100)

        profile = HardwareProfileUi(
            cpuCores = cpuCores,
            totalRamMb = totalRamMb,
            availRamMb = availRamMb,
            screenWidth = width,
            screenHeight = height,
            refreshRateHz = refreshHz,
            glRenderer = glRenderer,
            recommendedQuality = recommended,
            memoryPressurePercent = pressure,
            avgFrameTimeMs = averageFrameTimeMs(),
        )
        adaptiveQuality = recommended
        adaptiveRenderDistance = recommended.renderRadius
        return profile
    }

    fun updateRenderStats(
        drawCalls: Int,
        visibleChunks: Int,
        totalTriangles: Int,
        worldLightsCount: Int = 0,
        graphicsBackend: String = profile.graphicsBackend,
        shadowMapSize: Int = profile.shadowMapSize,
        vboChunks: Int = profile.vboChunks,
    ) {
        profile = profile.copy(
            drawCalls = drawCalls,
            visibleChunks = visibleChunks,
            totalTriangles = totalTriangles,
            worldLightsCount = worldLightsCount,
            graphicsBackend = graphicsBackend,
            shadowMapSize = shadowMapSize,
            vboChunks = vboChunks,
        )
    }

    fun recordFrame(frameTimeMs: Float, dt: Float, autoEnabled: Boolean, manualQuality: GraphicsQuality, manualDistance: Int) {
        frameWindow[frameIdx] = frameTimeMs.coerceIn(1f, 200f)
        frameIdx = (frameIdx + 1) % frameWindow.size
        if (frameCount < frameWindow.size) frameCount++

        if (!autoEnabled || manualQuality == GraphicsQuality.CUSTOM) {
            adaptiveQuality = manualQuality
            adaptiveRenderDistance = manualDistance.coerceIn(2, 5)
            return
        }

        if (cooldownSec > 0f) {
            cooldownSec -= dt
            return
        }
        if (frameCount < 45) return

        val avgMs = averageFrameTimeMs()
        val rt = Runtime.getRuntime()
        val heapPct = ((rt.totalMemory() - rt.freeMemory()).toFloat() / rt.maxMemory().coerceAtLeast(1L)) * 100f

        profile = profile.copy(
            avgFrameTimeMs = avgMs,
            memoryPressurePercent = heapPct.toInt().coerceIn(0, 100),
        )

        val entries = GraphicsQuality.HARDWARE_PRESETS
        val currIdx = entries.indexOf(adaptiveQuality).coerceAtLeast(0)

        // Gradual downgrade on sustained low FPS (< ~30 fps) or high memory pressure
        if ((avgMs > 34f || heapPct > 84f) && currIdx > 0) {
            adaptiveQuality = entries[currIdx - 1]
            adaptiveRenderDistance = adaptiveQuality.renderRadius
            cooldownSec = 6.0f
        } else if (avgMs < 15.5f && heapPct < 62f && currIdx < entries.lastIndex) {
            val maxAllowed = entries.indexOf(profile.recommendedQuality).coerceAtLeast(0)
            if (currIdx < maxAllowed) {
                adaptiveQuality = entries[currIdx + 1]
                adaptiveRenderDistance = adaptiveQuality.renderRadius
                cooldownSec = 10.0f
            }
        }
    }

    fun averageFrameTimeMs(): Float {
        if (frameCount == 0) return 16.6f
        var sum = 0f
        for (i in 0 until frameCount) sum += frameWindow[i]
        return sum / frameCount
    }

    companion object {
        fun classifyHardware(cpuCores: Int, totalRamMb: Long, pixels: Int, renderer: String): GraphicsQuality {
            val isSoftware = renderer.contains("SwiftShader", ignoreCase = true) ||
                renderer.contains("llvmpipe", ignoreCase = true) ||
                renderer.contains("Android Emulator", ignoreCase = true)
            if (isSoftware) return GraphicsQuality.MEDIUM

            val score = (if (cpuCores >= 8) 3 else if (cpuCores >= 6) 2 else if (cpuCores >= 4) 1 else 0) +
                (if (totalRamMb >= 7500L) 3 else if (totalRamMb >= 5000L) 2 else if (totalRamMb >= 3200L) 1 else 0) +
                (if (pixels >= 2_500_000) 0 else 1)

            return when {
                score >= 6 -> GraphicsQuality.ULTRA
                score >= 4 -> GraphicsQuality.HIGH
                score >= 2 -> GraphicsQuality.MEDIUM
                else -> GraphicsQuality.LOW
            }
        }
    }
}
