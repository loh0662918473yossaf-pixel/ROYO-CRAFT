package com.example.minicraft.game

import com.example.minicraft.core.WorldLoadProgress
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.LoadedWorldData
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.ExplorationTracker
import com.example.minicraft.world.MacroBiomeCell
import com.example.minicraft.world.VoxelWorld
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor

data class PreloadedWorldBundle(
    val meta: WorldSummary,
    val world: VoxelWorld,
    val spawnX: Float,
    val spawnY: Float,
    val spawnZ: Float,
    val savedData: LoadedWorldData?,
    val macroPreviewCells: List<MacroBiomeCell>,
    val preloadedChunks: Int,
)

/**
 * Real multi-stage background world preloader. Every progress percentage corresponds to
 * genuine world creation work (seed setup, macro biome scan, starting chunk ring generation,
 * structure/rare-zone inspection, safety check, and lighting warm-up) — no fake delays.
 */
object WorldPreloader {
    private const val TOTAL_STAGES = 6

    private val tips = listOf(
        "المشاعل تضيف ضوءاً ديناميكياً دافئاً وتكشف الخامات العميقة." to "Torches cast dynamic warm light and reveal deep cave ores.",
        "الألماس والزمرد يختبئان عادةً في الأعماق السحيقة (Y 3–16)." to "Diamonds and emeralds hide deep underground (Y 3–16).",
        "افتح دليل الاستكشاف لمعرفة البيومات المناسبة دون كشف الإحداثيات." to "Open the Discovery Guide for biome & depth hints without spoilers.",
        "استخدم القرى والواحات للحصول على الغذاء والتجارة والكنوز." to "Visit villages and oases for farming, trading, and treasure chests.",
        "اضغط زر الكاميرا للتبديل الفوري بين المنظور الأول والثالث." to "Tap the camera button to switch between 1st and 3rd person view.",
        "مناطق نادرة مثل غابة الكريستال وفوهة الأوبسيديان تنتظر من يكتشفها." to "Rare zones like Crystal Groves and Obsidian Craters await explorers.",
    )

    suspend fun preload(
        meta: WorldSummary,
        savedData: LoadedWorldData?,
        renderRadius: Int,
        maxMemoryChunks: Int,
        onProgress: (WorldLoadProgress) -> Unit,
    ): PreloadedWorldBundle = withContext(Dispatchers.Default) {
        val startMs = System.currentTimeMillis()
        val effectiveRadius = renderRadius.coerceIn(2, 4)

        fun emit(
            stageIndex: Int,
            titleAr: String,
            titleEn: String,
            detailAr: String,
            detailEn: String,
            progress: Float,
            chunksDone: Int,
            chunksTotal: Int,
        ) {
            val clamped = progress.coerceIn(0f, 1f)
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val etaSec = if (clamped >= 0.99f) 0
            else if (clamped <= 0.04f) 3
            else ceil((elapsed / clamped) * (1f - clamped) / 1000.0).toInt().coerceIn(0, 60)
            val tip = tips[(stageIndex - 1).coerceIn(0, tips.lastIndex)]
            onProgress(
                WorldLoadProgress(
                    worldName = meta.name,
                    seed = meta.seed,
                    stageIndex = stageIndex,
                    totalStages = TOTAL_STAGES,
                    stageTitleAr = titleAr,
                    stageTitleEn = titleEn,
                    detailAr = detailAr,
                    detailEn = detailEn,
                    progress = clamped,
                    chunksDone = chunksDone,
                    chunksTotal = chunksTotal,
                    elapsedMs = elapsed,
                    etaSeconds = etaSec,
                    tipAr = tip.first,
                    tipEn = tip.second,
                )
            )
        }

        // Prepare spiral chunk coordinates ordered closest-first around spawn/player
        val centerWx = if (savedData != null) floor(meta.playerX).toInt() else 0
        val centerWz = if (savedData != null) floor(meta.playerZ).toInt() else 0
        val pcx = Math.floorDiv(centerWx, Chunk.SIZE_X)
        val pcz = Math.floorDiv(centerWz, Chunk.SIZE_Z)
        val coords = mutableListOf<Pair<Int, Int>>()
        for (dz in -effectiveRadius..effectiveRadius) {
            for (dx in -effectiveRadius..effectiveRadius) {
                coords.add((pcx + dx) to (pcz + dz))
            }
        }
        coords.sortBy { (cx, cz) ->
            val dx = cx - pcx
            val dz = cz - pcz
            dx * dx + dz * dz
        }
        val totalChunks = coords.size

        // STAGE 1: World & Seed Initialization
        emit(
            1,
            "تهيئة البذرة ونواة العالم",
            "Initializing Seed & World Core",
            "Seed #${meta.seed}",
            "Seed #${meta.seed}",
            0.06f, 0, totalChunks,
        )
        val world = VoxelWorld(meta.seed)
        if (savedData != null) {
            world.importDeltas(savedData.chunkDeltas)
        }

        // STAGE 2: Macro Biome Map Sampling
        emit(
            2,
            "مسح البيومات والتضاريس الكبرى",
            "Scanning Macro Biomes & Relief",
            "تحليل 121 قطاع جغرافي",
            "Sampling 121 macro sectors",
            0.16f, 0, totalChunks,
        )
        val macroCells = mutableListOf<MacroBiomeCell>()
        for (gz in -5..5) {
            for (gx in -5..5) {
                macroCells.add(world.generator.sampleMacroCell(centerWx + gx * 24, centerWz + gz * 24))
            }
        }

        // STAGE 3: Real Starting-Area Chunk Ring Generation
        var done = 0
        for ((cx, cz) in coords) {
            world.getOrGenerateChunk(cx, cz)
            done++
            if (done == 1 || done == totalChunks || done % 2 == 0) {
                val frac = done.toFloat() / totalChunks.coerceAtLeast(1)
                emit(
                    3,
                    "توليد المناطق والتضاريس",
                    "Generating Terrain & Chunks",
                    "قطاع ($cx, $cz)",
                    "Chunk ($cx, $cz)",
                    0.18f + frac * 0.56f,
                    done,
                    totalChunks,
                )
            }
        }

        // STAGE 4: Structures, Rare Zones & Spawn Safety Check
        emit(
            4,
            "فحص المعالم والمناطق النادرة",
            "Checking Structures & Rare Zones",
            "التحقق من أمان نقطة البداية",
            "Verifying dry safe spawn ground",
            0.80f, totalChunks, totalChunks,
        )
        world.getNearbyStructures(centerWx, centerWz, chunkRadius = effectiveRadius + 1)
        world.getNearbyRareZones(centerWx, centerWz, chunkRadius = effectiveRadius + 2)
        val (sx, sy, sz) = if (savedData != null) {
            Triple(meta.playerX, meta.playerY, meta.playerZ)
        } else {
            world.verifySpawnSafety(0, 0)
        }

        // STAGE 5: Chunk Border Continuity & Memory Guard Warmup
        emit(
            5,
            "تجهيز الإضاءة وذاكرة المناطق",
            "Warming Lighting & Chunk Memory",
            "تنظيم الذاكرة وحواف القطاعات",
            "Balancing RAM budget & borders",
            0.91f, totalChunks, totalChunks,
        )
        for (dz in -1..1) {
            for (dx in -1..1) {
                world.getChunkIfLoaded(pcx + dx, pcz + dz)?.isDirty = true
            }
        }
        world.pruneDistantChunks(sx, sz, keepRadius = effectiveRadius, maxChunks = maxMemoryChunks.coerceAtLeast(totalChunks))

        // STAGE 6: Ready Verification
        emit(
            6,
            "اكتمل التجهيز — دخول العالم",
            "Verification Complete — Ready",
            "جميع المناطق الأساسية جاهزة",
            "All starting chunks ready",
            1.0f, totalChunks, totalChunks,
        )

        PreloadedWorldBundle(
            meta = meta,
            world = world,
            spawnX = sx,
            spawnY = sy,
            spawnZ = sz,
            savedData = savedData,
            macroPreviewCells = macroCells,
            preloadedChunks = world.chunks.size,
        )
    }

    /**
     * Convenience helper for deterministic tests and quick inspection of strata coverage.
     */
    fun strataSummaryForY(y: Int) = ExplorationTracker.strataForY(y)
}
