package com.example.minicraft.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.minicraft.cloud.LockedCloudGamingGateway
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.CameraMode
import com.example.minicraft.core.CustomGraphicsConfig
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.MinimapBlip
import com.example.minicraft.core.PlayerStatsUi
import com.example.minicraft.core.RemotePlayerInfo
import com.example.minicraft.core.ScreenRoute
import com.example.minicraft.core.SoundGroup
import com.example.minicraft.core.Strings
import com.example.minicraft.core.ToolKind
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.LoadedWorldData
import com.example.minicraft.data.StoredProgressData
import com.example.minicraft.graphics.SmartGraphicsEngine
import com.example.minicraft.multiplayer.LanMultiplayerManager
import com.example.minicraft.updates.DefaultUpdateManager
import com.example.minicraft.world.Biome
import com.example.minicraft.world.ExplorationTracker
import com.example.minicraft.world.RaycastHit
import com.example.minicraft.world.VoxelWorld
import kotlin.math.floor
import kotlin.random.Random

class GameEngine(private val context: Context?) {
    val entityLock = Any()
    val slotLock = Any()

    // Phase 2 Core Engines
    val smartGraphics = SmartGraphicsEngine(context)
    val multiplayer = LanMultiplayerManager()
    val cloudGateway = LockedCloudGamingGateway()
    val updateManager = DefaultUpdateManager()

    @Volatile var world: VoxelWorld = VoxelWorld(seed = 202607L)
    val player = PlayerController()
    val entityManager = EntityManager()
    val particleSystem = ParticleSystem()
    val audioEngine = AudioEngine()

    @Volatile var screenRoute: ScreenRoute = ScreenRoute.TITLE
    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var activeWorldMeta: WorldSummary? = null

    @Volatile var timeOfDay: Float = 0.42f
    @Volatile var weather: WeatherType = WeatherType.CLEAR
    @Volatile var lightningFlash: Float = 0f

    // Player stats & progression
    var health: Float = 20f
    var hunger: Float = 20f
    var armor: Float = 0f
    var xp: Int = 0
    var level: Int = 1
    var equippedArmor: ItemType? = null
    val allSlots: MutableList<InventorySlot?> = MutableList(36) { null }
    var selectedSlot: Int = 0

    var playerStats: PlayerStatsUi = PlayerStatsUi()
    val claimedQuests: MutableSet<String> = mutableSetOf()
    val unlockedAchievements: MutableSet<String> = mutableSetOf()

    // Smart graphics effective values
    @Volatile var effectiveQuality: GraphicsQuality = smartGraphics.adaptiveQuality
    @Volatile var effectiveRenderDistance: Int = smartGraphics.adaptiveRenderDistance

    // Input states from Compose HUD
    @Volatile var moveForward: Float = 0f
    @Volatile var moveRight: Float = 0f
    @Volatile var jumpHeld: Boolean = false
    @Volatile var crouchHeld: Boolean = false
    @Volatile var mineHeld: Boolean = false
    @Volatile var isInventoryOpen: Boolean = false

    // Interaction state
    @Volatile var currentHit: RaycastHit? = null
    @Volatile var currentEntityTarget: WorldEntity? = null
    @Volatile var breakProgress: Float = 0f
    private var lastBreakBlockKey: String = ""
    private var hurtFlash: Float = 0f
    private var fishingCast: Boolean = false
    private var fishingTimer: Float = 0f
    private var toastText: String? = null
    private var toastTimer: Float = 0f
    private var weatherTimer: Float = 55f
    private var hungerDrainTimer: Float = 0f
    private var healTimer: Float = 0f
    private var lavaDamageTimer: Float = 0f
    private var ambientCreatureTimer: Float = 14f
    private var autoSaveTimer: Float = 0f
    private var playTimeAccum: Float = 0f
    private var uiPushTimer: Float = 0f
    private var lastFrameMs: Float = 16.6f
    private var villageTraderCheckTimer: Float = 0f
    private var livingParticleTimer: Float = 0f

    // v4.0.0 Dynamic World Point Lights (up to 4 nearest glowing blocks)
    val worldLightPos = FloatArray(12)
    val worldLightCol = FloatArray(12)
    val worldLightRad = FloatArray(4)
    @Volatile var worldLightCount: Int = 0
    private var lightScanTimer: Float = 0f

    // v4.0.0 Dynamic Exposure Adaptation (bright valleys -> dark caves)
    @Volatile var currentExposure: Float = 1.0f

    // v4.0.0 Optional Cinematic World Entry Flyover
    val worldIntroDuration: Float = 4.2f
    @Volatile var worldIntroTimer: Float = 0f
    @Volatile var worldIntroActive: Boolean = false
    val worldIntroProgress: Float
        get() = if (!worldIntroActive) 1f else (1f - (worldIntroTimer / worldIntroDuration)).coerceIn(0f, 1f)

    // v6.0.0 Exploration Tracker, Region Banner & Smart Memory Guard
    val explorationTracker = ExplorationTracker()
    @Volatile var isDiscoveryOpen: Boolean = false
    private var regionBannerTitle: String? = null
    private var regionBannerSubtitle: String? = null
    private var regionBannerColor: Long = 0xFF2FE4FF
    private var regionBannerTimer: Float = 0f
    private var discoveryCheckTimer: Float = 0f
    private var memoryGuardTimer: Float = 4f

    // Callbacks
    var onHudSnapshot: ((GameHudState) -> Unit)? = null
    var onAutoSaveRequested: (() -> Unit)? = null
    var onProgressDirty: ((StoredProgressData) -> Unit)? = null
    var onOpenSpecialTab: ((Int) -> Unit)? = null // 3 = Trading, 4 = Enchanting

    private val rng = Random(System.currentTimeMillis())

    init {
        wireMultiplayerCallbacks()
        prepareTitleShowcaseWorld()
    }

    private fun wireMultiplayerCallbacks() {
        multiplayer.onRequestInitialSync = {
            val deltas = mutableListOf<LanMultiplayerManager.BlockDeltaPacket>()
            val exported = world.exportDeltas()
            for ((chunkKey, edits) in exported) {
                val baseX = com.example.minicraft.world.Chunk.keyX(chunkKey) * com.example.minicraft.world.Chunk.SIZE_X
                val baseZ = com.example.minicraft.world.Chunk.keyZ(chunkKey) * com.example.minicraft.world.Chunk.SIZE_Z
                for ((idx, blockId) in edits) {
                    val y = idx / (com.example.minicraft.world.Chunk.SIZE_X * com.example.minicraft.world.Chunk.SIZE_Z)
                    val rem = idx % (com.example.minicraft.world.Chunk.SIZE_X * com.example.minicraft.world.Chunk.SIZE_Z)
                    val lz = rem / com.example.minicraft.world.Chunk.SIZE_X
                    val lx = rem % com.example.minicraft.world.Chunk.SIZE_X
                    deltas.add(LanMultiplayerManager.BlockDeltaPacket(baseX + lx, y, baseZ + lz, blockId))
                }
            }
            timeOfDay to deltas
        }
        multiplayer.onRemoteBlockEdit = { x, y, z, block ->
            world.setBlock(x, y, z, block)
        }
        multiplayer.onWorldSyncReceived = { seed, time, deltas ->
            val meta = WorldSummary(
                id = "lan_session_${seed}",
                name = "LAN: ${multiplayer.worldName}",
                seed = seed,
                mode = GameMode.SURVIVAL,
                timeOfDay = time,
                weather = WeatherType.CLEAR,
                playerX = 0.5f,
                playerY = 30f,
                playerZ = 0.5f,
                yaw = 0f,
                pitch = -8f,
                health = 20f,
                hunger = 20f,
                armor = 0f,
                xp = 0,
                level = 1,
                lastPlayed = System.currentTimeMillis(),
                selectedHotbar = 0,
            )
            startNewWorld(meta)
            deltas.forEach { d -> world.setBlock(d.x, d.y, d.z, BlockType.fromId(d.blockId)) }
            showToast(if (settings.language == AppLanguage.AR) "تمت مزامنة عالم LAN ✓" else "LAN world synced ✓")
        }
    }

    fun onGlRendererDetected(name: String) {
        smartGraphics.setGlRenderer(name)
        refreshEffectiveGraphics()
    }

    private fun refreshEffectiveGraphics() {
        if (settings.autoGraphics && settings.graphicsQuality != GraphicsQuality.CUSTOM) {
            effectiveQuality = smartGraphics.adaptiveQuality
            effectiveRenderDistance = smartGraphics.adaptiveRenderDistance
        } else if (settings.graphicsQuality == GraphicsQuality.CUSTOM) {
            effectiveQuality = GraphicsQuality.CUSTOM
            effectiveRenderDistance = settings.customGraphics.renderDistance.coerceIn(2, 5)
        } else {
            effectiveQuality = settings.graphicsQuality
            effectiveRenderDistance = settings.renderDistance.coerceIn(2, 5)
        }
    }

    fun effectiveCustomGraphics(): CustomGraphicsConfig =
        if (effectiveQuality == GraphicsQuality.CUSTOM) settings.customGraphics
        else CustomGraphicsConfig.fromPreset(effectiveQuality)

    fun getRemotePlayersForRender(): List<RemotePlayerInfo> =
        multiplayer.remotePlayers.values.toList()

    fun applyLoadedProgress(data: StoredProgressData) {
        playerStats = data.stats
        claimedQuests.clear()
        claimedQuests.addAll(data.claimedQuests)
        unlockedAchievements.clear()
        unlockedAchievements.addAll(data.unlockedAchievements)
        checkAndRecordAchievements()
    }

    fun exportProgress(): StoredProgressData = StoredProgressData(
        stats = playerStats,
        claimedQuests = claimedQuests.toSet(),
        unlockedAchievements = unlockedAchievements.toSet(),
    )

    fun prepareTitleShowcaseWorld() {
        world = VoxelWorld(seed = 847291L)
        val (sx, sy, sz) = world.findSpawnPoint()
        player.x = sx; player.y = sy; player.z = sz
        synchronized(entityLock) {
            entityManager.clear()
            entityManager.seedInitialCreatures(world, sx, sz)
        }
        timeOfDay = 0.44f
        weather = WeatherType.CLEAR
        screenRoute = ScreenRoute.TITLE
    }

    fun startNewWorld(meta: WorldSummary) {
        activeWorldMeta = meta
        world = VoxelWorld(meta.seed)
        val (sx, sy, sz) = world.findSpawnPoint()
        player.x = sx; player.y = sy; player.z = sz
        player.vx = 0f; player.vy = 0f; player.vz = 0f
        player.yaw = 0f; player.pitch = -8f
        player.isFlying = meta.mode == GameMode.CREATIVE && meta.isFlying
        world.ensureChunksAround(sx, sz, radius = effectiveRenderDistance, maxGeneratePerTick = 30)

        synchronized(entityLock) {
            entityManager.clear()
            entityManager.seedInitialCreatures(world, sx, sz)
        }
        particleSystem.clear()

        timeOfDay = 0.36f
        weather = WeatherType.CLEAR
        health = 20f; hunger = 20f; armor = 0f; xp = 0; level = 1
        equippedArmor = null
        synchronized(slotLock) {
            allSlots.fill(null)
            if (meta.mode == GameMode.CREATIVE) {
                allSlots[0] = InventorySlot(ItemType.DIAMOND_PICKAXE, 1)
                allSlots[1] = InventorySlot(ItemType.GRASS, 64)
                allSlots[2] = InventorySlot(ItemType.PLANKS, 64)
                allSlots[3] = InventorySlot(ItemType.BRICKS, 64)
                allSlots[4] = InventorySlot(ItemType.CHEST, 16)
                allSlots[5] = InventorySlot(ItemType.ENCHANT_TABLE, 8)
                allSlots[6] = InventorySlot(ItemType.BOSS_ALTAR, 4)
                allSlots[7] = InventorySlot(ItemType.OBSIDIAN_BLADE, 1)
                allSlots[8] = InventorySlot(ItemType.HOE, 1)
            } else {
                allSlots[0] = InventorySlot(ItemType.WOODEN_PICKAXE, 1)
                allSlots[1] = InventorySlot(ItemType.AXE, 1)
                allSlots[2] = InventorySlot(ItemType.SHOVEL, 1)
                allSlots[3] = InventorySlot(ItemType.HOE, 1)
                allSlots[4] = InventorySlot(ItemType.SWORD, 1)
                allSlots[5] = InventorySlot(ItemType.TORCH, 12)
                allSlots[6] = InventorySlot(ItemType.PLANKS, 16)
                allSlots[7] = InventorySlot(ItemType.APPLE, 5)
                allSlots[8] = InventorySlot(ItemType.FISHING_ROD, 1)
                allSlots[9] = InventorySlot(ItemType.SEEDS, 6)
                allSlots[10] = InventorySlot(ItemType.EMERALD, 3)
                allSlots[11] = InventorySlot(ItemType.BOW, 1)
                allSlots[12] = InventorySlot(ItemType.ARROW, 12)
            }
        }
        selectedSlot = 0
        breakProgress = 0f; hurtFlash = 0f; fishingCast = false; isInventoryOpen = false
        lightScanTimer = 0f
        currentExposure = 1.0f
        startWorldIntroIfEnabled()

        screenRoute = ScreenRoute.PLAYING
        audioEngine.startMusic()
        pushHudSnapshot(60)
    }

    fun loadWorldData(data: LoadedWorldData) {
        val meta = data.summary
        activeWorldMeta = meta
        world = VoxelWorld(meta.seed)
        world.importDeltas(data.chunkDeltas)

        player.x = meta.playerX; player.y = meta.playerY; player.z = meta.playerZ
        player.vx = 0f; player.vy = 0f; player.vz = 0f
        player.yaw = meta.yaw; player.pitch = meta.pitch
        player.isFlying = meta.isFlying
        world.ensureChunksAround(player.x, player.z, radius = effectiveRenderDistance, maxGeneratePerTick = 30)

        synchronized(entityLock) {
            entityManager.clear()
            if (data.savedEntities.isNotEmpty()) {
                entityManager.entities.addAll(data.savedEntities)
            } else {
                entityManager.seedInitialCreatures(world, player.x, player.z)
            }
        }
        particleSystem.clear()

        timeOfDay = meta.timeOfDay
        weather = meta.weather
        health = meta.health.coerceIn(1f, 20f)
        hunger = meta.hunger.coerceIn(0f, 20f)
        armor = meta.armor.coerceIn(0f, 20f)
        xp = meta.xp
        level = meta.level.coerceAtLeast(1)
        selectedSlot = meta.selectedHotbar.coerceIn(0, 8)
        equippedArmor = runCatching { ItemType.valueOf(meta.armorItemName) }.getOrNull()
        synchronized(slotLock) {
            for (i in 0 until 36) {
                allSlots[i] = data.slots.getOrNull(i)
            }
        }
        breakProgress = 0f; hurtFlash = 0f; fishingCast = false; isInventoryOpen = false
        lightScanTimer = 0f
        currentExposure = 1.0f
        startWorldIntroIfEnabled()

        screenRoute = ScreenRoute.PLAYING
        audioEngine.startMusic()
        pushHudSnapshot(60)
    }

    /**
     * v6.0.0 Applies a preloaded world bundle built asynchronously on Dispatchers.Default
     * by WorldPreloader so entering gameplay is instantaneous and stutter-free.
     */
    fun applyPreloadedWorld(bundle: PreloadedWorldBundle) {
        val meta = bundle.meta
        val saved = bundle.savedData
        activeWorldMeta = meta
        world = bundle.world
        explorationTracker.reset()
        regionBannerTitle = null
        regionBannerSubtitle = null
        regionBannerTimer = 0f

        player.x = bundle.spawnX; player.y = bundle.spawnY; player.z = bundle.spawnZ
        player.vx = 0f; player.vy = 0f; player.vz = 0f
        player.yaw = saved?.summary?.yaw ?: 0f
        player.pitch = saved?.summary?.pitch ?: -8f
        player.isFlying = if (saved != null) saved.summary.isFlying else (meta.mode == GameMode.CREATIVE && meta.isFlying)

        synchronized(entityLock) {
            entityManager.clear()
            if (saved != null && saved.savedEntities.isNotEmpty()) {
                entityManager.entities.addAll(saved.savedEntities)
            } else {
                entityManager.seedInitialCreatures(world, player.x, player.z)
            }
        }
        particleSystem.clear()

        if (saved != null) {
            timeOfDay = saved.summary.timeOfDay
            weather = saved.summary.weather
            health = saved.summary.health.coerceIn(1f, 20f)
            hunger = saved.summary.hunger.coerceIn(0f, 20f)
            armor = saved.summary.armor.coerceIn(0f, 20f)
            xp = saved.summary.xp
            level = saved.summary.level.coerceAtLeast(1)
            selectedSlot = saved.summary.selectedHotbar.coerceIn(0, 8)
            equippedArmor = runCatching { ItemType.valueOf(saved.summary.armorItemName) }.getOrNull()
            synchronized(slotLock) {
                for (i in 0 until 36) {
                    allSlots[i] = saved.slots.getOrNull(i)
                }
            }
        } else {
            timeOfDay = 0.36f
            weather = WeatherType.CLEAR
            health = 20f; hunger = 20f; armor = 0f; xp = 0; level = 1
            equippedArmor = null
            synchronized(slotLock) {
                allSlots.fill(null)
                if (meta.mode == GameMode.CREATIVE) {
                    allSlots[0] = InventorySlot(ItemType.DIAMOND_PICKAXE, 1)
                    allSlots[1] = InventorySlot(ItemType.GRASS, 64)
                    allSlots[2] = InventorySlot(ItemType.PLANKS, 64)
                    allSlots[3] = InventorySlot(ItemType.BRICKS, 64)
                    allSlots[4] = InventorySlot(ItemType.CHEST, 16)
                    allSlots[5] = InventorySlot(ItemType.ENCHANT_TABLE, 8)
                    allSlots[6] = InventorySlot(ItemType.BOSS_ALTAR, 4)
                    allSlots[7] = InventorySlot(ItemType.OBSIDIAN_BLADE, 1)
                    allSlots[8] = InventorySlot(ItemType.HOE, 1)
                } else {
                    allSlots[0] = InventorySlot(ItemType.WOODEN_PICKAXE, 1)
                    allSlots[1] = InventorySlot(ItemType.AXE, 1)
                    allSlots[2] = InventorySlot(ItemType.SHOVEL, 1)
                    allSlots[3] = InventorySlot(ItemType.HOE, 1)
                    allSlots[4] = InventorySlot(ItemType.SWORD, 1)
                    allSlots[5] = InventorySlot(ItemType.TORCH, 12)
                    allSlots[6] = InventorySlot(ItemType.PLANKS, 16)
                    allSlots[7] = InventorySlot(ItemType.APPLE, 5)
                    allSlots[8] = InventorySlot(ItemType.FISHING_ROD, 1)
                    allSlots[9] = InventorySlot(ItemType.SEEDS, 6)
                    allSlots[10] = InventorySlot(ItemType.EMERALD, 3)
                    allSlots[11] = InventorySlot(ItemType.BOW, 1)
                    allSlots[12] = InventorySlot(ItemType.ARROW, 12)
                }
            }
            selectedSlot = 0
        }

        // Seed starting area on Exploration Map without spamming biome banner on frame 0
        val scx = world.chunkCoord(floor(player.x).toInt())
        val scz = world.chunkCoord(floor(player.z).toInt())
        explorationTracker.updatePlayerPosition(
            scx, scz,
            world.getBiome(floor(player.x).toInt(), floor(player.z).toInt()),
            world.generator.rareZoneInChunk(scx, scz),
            emitBiomeChange = false,
        )

        breakProgress = 0f; hurtFlash = 0f; fishingCast = false
        isInventoryOpen = false; isDiscoveryOpen = false
        lightScanTimer = 0f; discoveryCheckTimer = 0.8f
        currentExposure = 1.0f
        scanNearbyWorldLights()
        startWorldIntroIfEnabled()

        screenRoute = ScreenRoute.PLAYING
        audioEngine.startMusic()
        pushHudSnapshot(60)
    }

    private fun startWorldIntroIfEnabled() {
        if (settings.worldIntroCinematic) {
            worldIntroTimer = worldIntroDuration
            worldIntroActive = true
        } else {
            worldIntroTimer = 0f
            worldIntroActive = false
        }
    }

    fun skipWorldIntro() {
        worldIntroTimer = 0f
        worldIntroActive = false
    }

    fun scanNearbyWorldLights() {
        val px = floor(player.x).toInt()
        val py = floor(player.y).toInt()
        val pz = floor(player.z).toInt()
        var found = 0
        val bestDist = FloatArray(4) { Float.MAX_VALUE }
        val rXZ = 10
        val rY = 5
        for (dy in -rY..rY) {
            val wy = py + dy
            if (wy < 1 || wy >= com.example.minicraft.world.Chunk.SIZE_Y - 1) continue
            for (dz in -rXZ..rXZ) {
                val wz = pz + dz
                for (dx in -rXZ..rXZ) {
                    val wx = px + dx
                    val b = world.getBlock(wx, wy, wz)
                    val radius = when (b) {
                        BlockType.PORTAL_BLOCK -> 14.5f
                        BlockType.LAVA -> 13.5f
                        BlockType.TORCH -> 11.5f
                        BlockType.BOSS_ALTAR -> 11.0f
                        BlockType.ENCHANT_TABLE -> 8.5f
                        BlockType.MUSHROOM -> 6.0f
                        else -> continue
                    }
                    val d2 = (dx * dx + dy * dy + dz * dz).toFloat()
                    var worstIdx = -1
                    var worstD = -1f
                    if (found < 4) {
                        worstIdx = found
                        found++
                    } else {
                        for (i in 0 until 4) {
                            if (bestDist[i] > worstD) {
                                worstD = bestDist[i]
                                worstIdx = i
                            }
                        }
                        if (d2 >= worstD) continue
                    }
                    bestDist[worstIdx] = d2
                    worldLightPos[worstIdx * 3] = wx + 0.5f
                    worldLightPos[worstIdx * 3 + 1] = wy + 0.65f
                    worldLightPos[worstIdx * 3 + 2] = wz + 0.5f
                    worldLightRad[worstIdx] = radius
                    when (b) {
                        BlockType.PORTAL_BLOCK -> { worldLightCol[worstIdx * 3] = 0.88f; worldLightCol[worstIdx * 3 + 1] = 0.24f; worldLightCol[worstIdx * 3 + 2] = 1.0f }
                        BlockType.LAVA -> { worldLightCol[worstIdx * 3] = 1.0f; worldLightCol[worstIdx * 3 + 1] = 0.42f; worldLightCol[worstIdx * 3 + 2] = 0.12f }
                        BlockType.TORCH -> { worldLightCol[worstIdx * 3] = 1.0f; worldLightCol[worstIdx * 3 + 1] = 0.72f; worldLightCol[worstIdx * 3 + 2] = 0.30f }
                        BlockType.BOSS_ALTAR -> { worldLightCol[worstIdx * 3] = 0.96f; worldLightCol[worstIdx * 3 + 1] = 0.24f; worldLightCol[worstIdx * 3 + 2] = 0.52f }
                        BlockType.ENCHANT_TABLE -> { worldLightCol[worstIdx * 3] = 0.32f; worldLightCol[worstIdx * 3 + 1] = 0.78f; worldLightCol[worstIdx * 3 + 2] = 1.0f }
                        else -> { worldLightCol[worstIdx * 3] = 0.35f; worldLightCol[worstIdx * 3 + 1] = 0.92f; worldLightCol[worstIdx * 3 + 2] = 0.66f }
                    }
                }
            }
        }
        for (i in found until 4) {
            worldLightRad[i] = 0f
            worldLightCol[i * 3] = 0f
            worldLightCol[i * 3 + 1] = 0f
            worldLightCol[i * 3 + 2] = 0f
        }
        worldLightCount = found
    }

    fun snapshotSlots(): List<InventorySlot?> = synchronized(slotLock) { allSlots.toList() }

    fun buildSaveSnapshot(): WorldSummary? {
        val meta = activeWorldMeta ?: return null
        return meta.copy(
            timeOfDay = timeOfDay,
            weather = weather,
            playerX = player.x,
            playerY = player.y,
            playerZ = player.z,
            yaw = player.yaw,
            pitch = player.pitch,
            health = health,
            hunger = hunger,
            armor = armor,
            xp = xp,
            level = level,
            lastPlayed = System.currentTimeMillis(),
            selectedHotbar = selectedSlot,
            isFlying = player.isFlying,
            armorItemName = equippedArmor?.name.orEmpty(),
        )
    }

    fun getSelectedSlot(): InventorySlot? = synchronized(slotLock) { allSlots.getOrNull(selectedSlot) }

    fun selectHotbar(index: Int) {
        selectedSlot = index.coerceIn(0, 8)
        audioEngine.playUiClick()
        pushHudSnapshot(60)
    }

    fun toggleFly() {
        if (activeWorldMeta?.mode == GameMode.CREATIVE) {
            player.isFlying = !player.isFlying
            player.vy = 0f
            audioEngine.playUiClick()
        }
    }

    fun toggleCameraMode() {
        val next = if (settings.cameraMode == CameraMode.FIRST_PERSON) CameraMode.THIRD_PERSON else CameraMode.FIRST_PERSON
        settings = settings.copy(cameraMode = next)
        audioEngine.playUiClick()
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        audioEngine.soundEnabled = newSettings.soundEnabled
        audioEngine.musicEnabled = newSettings.musicEnabled
        audioEngine.soundVolume = newSettings.soundVolume
        audioEngine.musicVolume = newSettings.musicVolume
        multiplayer.localPlayerName = newSettings.playerName
        refreshEffectiveGraphics()
    }

    fun showToast(msg: String) {
        toastText = msg
        toastTimer = 2.8f
    }

    fun tick(dt: Float, fps: Int, frameTimeMs: Float = 16.6f) {
        lastFrameMs = frameTimeMs
        smartGraphics.recordFrame(frameTimeMs, dt, settings.autoGraphics, settings.graphicsQuality, settings.renderDistance)
        refreshEffectiveGraphics()

        // Gentle live world showcase on menu screens
        if (screenRoute != ScreenRoute.PLAYING) {
            val isShowcase = screenRoute != ScreenRoute.PAUSED && screenRoute != ScreenRoute.DEAD
            if (isShowcase) {
                timeOfDay = (timeOfDay + dt * 0.008f) % 1f
                world.ensureChunksAround(player.x, player.z, radius = 2, maxGeneratePerTick = 1)
                synchronized(entityLock) {
                    entityManager.update(dt, world, player, isNight(), GameMode.CREATIVE)
                }
            }
            return
        }

        if (isInventoryOpen) return

        val mode = activeWorldMeta?.mode ?: GameMode.SURVIVAL
        val lang = settings.language

        // Play time statistic
        playTimeAccum += dt
        if (playTimeAccum >= 1f) {
            val secs = playTimeAccum.toLong()
            playTimeAccum -= secs.toFloat()
            playerStats = playerStats.copy(playTimeSeconds = playerStats.playTimeSeconds + secs)
        }

        // Day/night cycle
        timeOfDay = (timeOfDay + dt / 360f) % 1f

        // Tick cinematic world entry flyover; auto-skip if player starts moving/acting
        if (worldIntroActive) {
            if (kotlin.math.abs(moveForward) > 0.1f || kotlin.math.abs(moveRight) > 0.1f || jumpHeld || mineHeld) {
                skipWorldIntro()
            } else {
                worldIntroTimer -= dt
                if (worldIntroTimer <= 0f) {
                    skipWorldIntro()
                }
            }
        }

        // Periodically scan nearest glowing world blocks for multi-source shader lighting
        lightScanTimer -= dt
        if (lightScanTimer <= 0f) {
            lightScanTimer = 0.35f
            scanNearbyWorldLights()
        }

        // Smooth dynamic exposure adaptation between open daylight and dark caves
        val pxInt = floor(player.x).toInt()
        val pzInt = floor(player.z).toInt()
        val surfaceY = world.getHighestSolidY(pxInt, pzInt)
        val inCave = player.y < surfaceY - 2f
        val targetExposure = when {
            player.isEyeUnderwater -> 1.12f
            inCave -> 1.24f
            isNight() -> 1.14f
            else -> 0.96f
        }
        currentExposure += (targetExposure - currentExposure) * (dt * 2.2f).coerceIn(0f, 1f)

        // Dynamic Weather System
        weatherTimer -= dt
        if (weatherTimer <= 0f) {
            weatherTimer = 45f + rng.nextFloat() * 55f
            val biome = world.getBiome(floor(player.x).toInt(), floor(player.z).toInt())
            val roll = rng.nextFloat()
            weather = when {
                roll < 0.62f -> WeatherType.CLEAR
                biome == Biome.SNOWY -> WeatherType.SNOW
                roll < 0.88f -> WeatherType.RAIN
                else -> WeatherType.STORM
            }
        }

        if (lightningFlash > 0f) lightningFlash = (lightningFlash - dt * 2.8f).coerceAtLeast(0f)
        if (weather == WeatherType.STORM && rng.nextFloat() < dt * 0.14f) {
            lightningFlash = 1f
            audioEngine.playThunder()
        }

        // Stream chunks smoothly around player
        val targetRadius = effectiveRenderDistance.coerceIn(2, 5)
        world.ensureChunksAround(player.x, player.z, targetRadius, maxGeneratePerTick = 2)

        // v6.0.0 Region Banner & Exploration Fog-of-War tracking
        if (regionBannerTimer > 0f) {
            regionBannerTimer -= dt
            if (regionBannerTimer <= 0f) {
                regionBannerTitle = null
                regionBannerSubtitle = null
            }
        }
        discoveryCheckTimer -= dt
        if (discoveryCheckTimer <= 0f) {
            discoveryCheckTimer = 0.65f
            val pcx = world.chunkCoord(pxInt)
            val pcz = world.chunkCoord(pzInt)
            val curBiome = world.getBiome(pxInt, pzInt)
            val curRare = world.generator.rareZoneInChunk(pcx, pcz)
            explorationTracker.updatePlayerPosition(pcx, pcz, curBiome, curRare)?.let { ev ->
                val lang = settings.language
                regionBannerTitle = if (lang == AppLanguage.AR) ev.arTitle else ev.enTitle
                regionBannerSubtitle = if (lang == AppLanguage.AR) ev.arSubtitle else ev.enSubtitle
                regionBannerColor = ev.colorHex
                regionBannerTimer = 3.2f
            }
        }

        // Bonus #3: Smart Chunk Memory Guard — auto-prunes far chunks under RAM pressure
        memoryGuardTimer -= dt
        if (memoryGuardTimer <= 0f) {
            memoryGuardTimer = 4.0f
            if (smartGraphics.profile.memoryPressurePercent >= 78) {
                val maxAllowed = (targetRadius * 2 + 1) * (targetRadius * 2 + 1) + 4
                world.pruneDistantChunks(player.x, player.z, keepRadius = targetRadius, maxChunks = maxAllowed)
            }
        }

        // Player Physics Update
        player.update(
            dt = dt,
            world = world,
            moveForward = moveForward,
            moveRight = moveRight,
            jumpHeld = jumpHeld,
            crouchHeld = crouchHeld,
            allowFlying = mode == GameMode.CREATIVE,
        )

        // Sync movement to LAN peers if connected
        if (multiplayer.isConnected) {
            multiplayer.sendPlayerMove(player.x, player.y, player.z, player.yaw)
        }

        // Splash particles & sound when plunging into water
        if (player.justEnteredWater) {
            particleSystem.spawnWaterSplash(player.x, player.y + 0.5f, player.z, count = 12)
            audioEngine.playFootstep(SoundGroup.WATER)
        }

        if (player.lastFootstepTriggered) {
            val below = world.getBlock(floor(player.x).toInt(), floor(player.y - 0.25f).toInt(), floor(player.z).toInt())
            if (below != BlockType.AIR) {
                audioEngine.playFootstep(below.soundGroup)
                particleSystem.spawnFootstep(player.x, player.y, player.z, below.previewColor)
            }
        }

        if (player.lastFallDamage > 0f && mode != GameMode.CREATIVE) {
            applyPlayerDamage(player.lastFallDamage)
        }

        if (player.isInLava && mode != GameMode.CREATIVE) {
            lavaDamageTimer += dt
            if (lavaDamageTimer >= 0.6f) {
                lavaDamageTimer = 0f
                applyPlayerDamage(3.5f)
            }
        } else {
            lavaDamageTimer = 0f
        }

        // Survival Hunger & Healing
        if (mode != GameMode.CREATIVE) {
            val drainRate = if (player.isSprinting) 0.24f else 0.06f
            hungerDrainTimer += dt * drainRate
            if (hungerDrainTimer >= 1f) {
                hungerDrainTimer = 0f
                hunger = (hunger - 0.35f).coerceAtLeast(0f)
            }
            if (hunger >= 15f && health < 20f) {
                healTimer += dt
                if (healTimer >= 3.2f) {
                    healTimer = 0f
                    health = (health + 1f).coerceAtMost(20f)
                }
            } else if (hunger <= 0f) {
                healTimer += dt
                if (healTimer >= 2.8f) {
                    healTimer = 0f
                    applyPlayerDamage(if (mode == GameMode.HARDCORE) 2f else 1f)
                }
            }
        } else {
            health = 20f
            hunger = 20f
        }

        // Fishing timer
        if (fishingCast) {
            fishingTimer -= dt
            if (fishingTimer <= 0f) {
                fishingCast = false
                synchronized(slotLock) {
                    CraftingSystem.addItem(allSlots, ItemType.FISH, 1)
                }
                playerStats = playerStats.copy(fishCaught = playerStats.fishCaught + 1)
                checkAndRecordAchievements()
                addXp(10)
                audioEngine.playPickup()
                showToast(Strings.fishCaught(lang))
            }
        }

        // Raycast targeting (block & entity)
        currentHit = world.raycast(
            player.eyeX(), player.eyeY(), player.eyeZ(),
            player.lookDirX(), player.lookDirY(), player.lookDirZ(),
            maxDist = 5.8f,
        )
        currentEntityTarget = synchronized(entityLock) {
            entityManager.findTargetedEntity(
                player.eyeX(), player.eyeY(), player.eyeZ(),
                player.lookDirX(), player.lookDirY(), player.lookDirZ(),
                maxDist = 4.8f,
            )
        }

        // Hold-to-mine logic
        if (mineHeld) {
            handleMiningTick(dt, mode, lang)
        } else {
            breakProgress = 0f
            lastBreakBlockKey = ""
        }

        // Update Entities & Combat
        val combat = synchronized(entityLock) {
            entityManager.update(dt, world, player, isNight(), mode)
        }
        if (combat.playerDamage > 0f && mode != GameMode.CREATIVE) {
            applyPlayerDamage(combat.playerDamage)
        }
        if (combat.xpGained > 0) addXp(combat.xpGained)
        if (combat.killedEntityKind != null) {
            val isBoss = combat.killedEntityKind.isBoss
            playerStats = playerStats.copy(
                creaturesDefeated = playerStats.creaturesDefeated + 1,
                bossesDefeated = playerStats.bossesDefeated + (if (isBoss) 1 else 0),
            )
            if (isBoss) {
                showToast(Strings.bossDefeated(lang))
                audioEngine.playCraft()
            }
            checkAndRecordAchievements()
        }
        for ((item, count) in combat.pickedUpItems) {
            synchronized(slotLock) {
                CraftingSystem.addItem(allSlots, item, count)
            }
            audioEngine.playPickup()
            showToast("+${count} ${item.localizedName(lang)}")
        }

        // Ensure a villager spawns near discovered village structures
        villageTraderCheckTimer += dt
        if (villageTraderCheckTimer > 6f) {
            villageTraderCheckTimer = 0f
            synchronized(entityLock) {
                val hasTrader = entityManager.entities.any { it.kind == EntityKind.VILLAGER }
                if (!hasTrader) {
                    val nearbyVillage = world.getNearbyStructures(floor(player.x).toInt(), floor(player.z).toInt(), 3)
                        .firstOrNull { it.type == com.example.minicraft.world.StructureType.VILLAGE }
                    if (nearbyVillage != null) {
                        val vy = world.getHighestSolidY(nearbyVillage.wx, nearbyVillage.wz)
                        entityManager.spawnEntity(EntityKind.VILLAGER, nearbyVillage.wx + 0.5f, vy + 1.1f, nearbyVillage.wz + 0.5f)
                    }
                }
            }
        }

        ambientCreatureTimer -= dt
        if (ambientCreatureTimer <= 0f) {
            ambientCreatureTimer = 12f + rng.nextFloat() * 14f
            val anyMob = synchronized(entityLock) { entityManager.entities.firstOrNull() }
            if (anyMob != null) audioEngine.playCreature(anyMob.kind.isHostile)
        }

        val curBiome = world.getBiome(floor(player.x).toInt(), floor(player.z).toInt())
        audioEngine.updateAmbienceContext(curBiome, weather, player.y, player.isEyeUnderwater)

        val bossActive = synchronized(entityLock) { entityManager.findActiveBoss() != null }
        player.updateCameraEffects(dt, settings.cinematicCamera, bossActive)

        // Living world ambient particles (leaves, butterflies/fireflies, cave spores, mountain wind)
        val vegLevel = effectiveCustomGraphics().vegetationDensity
        livingParticleTimer += dt
        val livingInterval = when (vegLevel) { 0 -> 1.1f; 1 -> 0.55f; 2 -> 0.30f; else -> 0.18f }
        if (livingParticleTimer >= livingInterval) {
            livingParticleTimer = 0f
            when {
                player.y < 19f -> particleSystem.spawnCaveSpore(player.x, player.y + 1f, player.z)
                weather == WeatherType.STORM || curBiome == Biome.MOUNTAINS -> particleSystem.spawnWindStreak(player.x, player.y + 1f, player.z)
                curBiome == Biome.CHERRY_GROVE -> {
                    particleSystem.spawnCherryPetal(player.x, player.y, player.z)
                    if (rng.nextFloat() < 0.65f) particleSystem.spawnCherryPetal(player.x, player.y + 1.2f, player.z)
                    if (rng.nextFloat() < 0.45f) particleSystem.spawnFireflyOrButterfly(player.x, player.y, player.z, isNight())
                }
                curBiome == Biome.FOREST || curBiome == Biome.SWAMP -> {
                    particleSystem.spawnFallingLeaf(player.x, player.y, player.z)
                    if (rng.nextFloat() < 0.55f) particleSystem.spawnFireflyOrButterfly(player.x, player.y, player.z, isNight())
                }
                curBiome == Biome.PLAINS || curBiome == Biome.SAVANNA || curBiome == Biome.ISLAND -> {
                    if (rng.nextFloat() < 0.72f) particleSystem.spawnFireflyOrButterfly(player.x, player.y, player.z, isNight())
                }
            }
        }

        particleSystem.spawnWeatherAround(player.x, player.y, player.z, weather, effectiveQuality.weatherParticles)
        particleSystem.update(dt)

        if (hurtFlash > 0f) hurtFlash = (hurtFlash - dt * 3f).coerceAtLeast(0f)
        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastText = null
        }

        autoSaveTimer += dt
        if (autoSaveTimer >= 30f) {
            autoSaveTimer = 0f
            onAutoSaveRequested?.invoke()
            onProgressDirty?.invoke(exportProgress())
        }

        uiPushTimer += dt
        if (uiPushTimer >= 0.06f) {
            uiPushTimer = 0f
            pushHudSnapshot(fps)
        }
    }

    private fun handleMiningTick(dt: Float, mode: GameMode, lang: AppLanguage) {
        val hit = currentHit ?: run {
            breakProgress = 0f
            return
        }
        val b = hit.blockType
        if (b == BlockType.BEDROCK && mode != GameMode.CREATIVE) {
            breakProgress = 0f
            showToast(Strings.cannotBreakBedrock(lang))
            return
        }

        val key = "${hit.blockX},${hit.blockY},${hit.blockZ}"
        if (key != lastBreakBlockKey) {
            lastBreakBlockKey = key
            breakProgress = 0f
        }

        player.triggerSwing()
        val heldSlot = getSelectedSlot()
        val heldItem = heldSlot?.item
        val enchantBonus = 1f + (heldSlot?.enchantLevel ?: 0) * 0.35f
        val toolSpeed = when {
            mode == GameMode.CREATIVE -> 12f
            heldItem != null && heldItem.toolKind == b.preferredTool -> heldItem.miningSpeed * enchantBonus
            else -> 1.0f
        }
        val effectiveTime = (if (b.breakTime < 0f) 0.2f else b.breakTime) / toolSpeed
        breakProgress += dt / effectiveTime.coerceAtLeast(0.08f)

        if (breakProgress >= 1f) {
            breakProgress = 0f
            lastBreakBlockKey = ""
            if (world.setBlock(hit.blockX, hit.blockY, hit.blockZ, BlockType.AIR)) {
                multiplayer.sendBlockEdit(hit.blockX, hit.blockY, hit.blockZ, BlockType.AIR)
                particleSystem.spawnBlockBreak(hit.blockX, hit.blockY, hit.blockZ, b.previewColor)
                audioEngine.playBlockBreak(b.soundGroup)
                player.addCameraShake(0.14f)
                vibrateLight()

                playerStats = playerStats.copy(blocksMined = playerStats.blocksMined + 1)

                if (b == BlockType.CHEST) {
                    val loot = ProgressionSystem.rollTreasureLoot(rng)
                    synchronized(entityLock) {
                        for ((item, count) in loot) {
                            entityManager.spawnDrop(item, count, hit.blockX + 0.5f, hit.blockY + 0.6f, hit.blockZ + 0.5f)
                        }
                    }
                    playerStats = playerStats.copy(treasuresFound = playerStats.treasuresFound + 1)
                    addXp(22)
                    audioEngine.playCraft()
                    showToast(Strings.treasureOpened(lang))
                } else if (b == BlockType.WHEAT) {
                    synchronized(entityLock) {
                        entityManager.spawnDrop(ItemType.SEEDS, 2, hit.blockX + 0.5f, hit.blockY + 0.5f, hit.blockZ + 0.5f)
                        entityManager.spawnDrop(ItemType.BREAD, 1, hit.blockX + 0.5f, hit.blockY + 0.5f, hit.blockZ + 0.5f)
                    }
                    playerStats = playerStats.copy(cropsHarvested = playerStats.cropsHarvested + 1)
                    addXp(8)
                } else if (mode != GameMode.CREATIVE) {
                    val drop = when {
                        b == BlockType.LEAVES -> if (rng.nextFloat() < 0.24f) ItemType.APPLE else if (rng.nextFloat() < 0.22f) ItemType.SEEDS else null
                        heldItem != null && heldItem.toolTier < b.requiredTier && b.requiredTier >= 2 -> null
                        else -> ItemType.fromBlock(b)
                    }
                    if (drop != null) {
                        synchronized(entityLock) {
                            entityManager.spawnDrop(drop, 1, hit.blockX + 0.5f, hit.blockY + 0.5f, hit.blockZ + 0.5f)
                        }
                    }
                    damageHeldTool()
                    if (b == BlockType.DIAMOND_ORE || b == BlockType.EMERALD_ORE) addXp(15)
                    else if (b == BlockType.COAL_ORE || b == BlockType.IRON_ORE || b == BlockType.GOLD_ORE) addXp(6)
                }
                checkAndRecordAchievements()
                explorationTracker.recordBlockMined(b)?.let { ev ->
                    showToast(ev.toastText(lang))
                    regionBannerTitle = if (lang == AppLanguage.AR) ev.arTitle else ev.enTitle
                    regionBannerSubtitle = if (lang == AppLanguage.AR) ev.arSubtitle else ev.enSubtitle
                    regionBannerColor = ev.colorHex
                    regionBannerTimer = 2.8f
                }
            }
        }
    }

    fun performPrimaryUseOrPlace() {
        if (screenRoute != ScreenRoute.PLAYING) return
        val mode = activeWorldMeta?.mode ?: GameMode.SURVIVAL
        val lang = settings.language
        val slot = getSelectedSlot()
        val item = slot?.item

        // 1. Interact with targeted entity (Villager opens Trade, others get attacked)
        val entityHit = currentEntityTarget
        if (entityHit != null) {
            if (entityHit.kind == EntityKind.VILLAGER) {
                audioEngine.playUiClick()
                isInventoryOpen = true
                onOpenSpecialTab?.invoke(3) // Trading tab
                pushHudSnapshot(60)
                return
            }
            if (item == null || !item.isBlock) {
                attackTargetEntity(entityHit, slot, mode)
                return
            }
        }

        // 2. Interact with special blocks (Enchant Table, Boss Altar, Chest)
        val hit = currentHit
        if (hit != null) {
            when (hit.blockType) {
                BlockType.ENCHANT_TABLE -> {
                    audioEngine.playUiClick()
                    isInventoryOpen = true
                    onOpenSpecialTab?.invoke(4) // Enchanting tab
                    pushHudSnapshot(60)
                    return
                }
                BlockType.BOSS_ALTAR -> {
                    summonBossAt(hit.blockX + 0.5f, hit.blockY + 1.2f, hit.blockZ + 0.5f)
                    return
                }
                BlockType.CHEST -> {
                    if (world.setBlock(hit.blockX, hit.blockY, hit.blockZ, BlockType.AIR)) {
                        multiplayer.sendBlockEdit(hit.blockX, hit.blockY, hit.blockZ, BlockType.AIR)
                        val loot = ProgressionSystem.rollTreasureLoot(rng)
                        synchronized(slotLock) {
                            for ((li, lc) in loot) CraftingSystem.addItem(allSlots, li, lc)
                        }
                        playerStats = playerStats.copy(treasuresFound = playerStats.treasuresFound + 1)
                        addXp(25)
                        audioEngine.playCraft()
                        showToast(Strings.treasureOpened(lang))
                        checkAndRecordAchievements()
                        pushHudSnapshot(60)
                    }
                    return
                }
                else -> Unit
            }
        }

        // 3. Special item actions (Hoe, Seeds, Bow, Fishing, Food, Armor)
        if (item != null) {
            when {
                item.toolKind == ToolKind.HOE && hit != null && (hit.blockType == BlockType.GRASS || hit.blockType == BlockType.DIRT) -> {
                    if (world.setBlock(hit.blockX, hit.blockY, hit.blockZ, BlockType.FARMLAND)) {
                        multiplayer.sendBlockEdit(hit.blockX, hit.blockY, hit.blockZ, BlockType.FARMLAND)
                        player.triggerSwing()
                        audioEngine.playBlockPlace(SoundGroup.DIRT)
                        showToast(Strings.farmingTilled(lang))
                        if (mode != GameMode.CREATIVE) damageHeldTool()
                    }
                    return
                }
                item == ItemType.SEEDS && hit != null && hit.blockType == BlockType.FARMLAND -> {
                    val wy = hit.blockY + 1
                    if (world.getBlock(hit.blockX, wy, hit.blockZ) == BlockType.AIR) {
                        world.setBlock(hit.blockX, wy, hit.blockZ, BlockType.WHEAT)
                        multiplayer.sendBlockEdit(hit.blockX, wy, hit.blockZ, BlockType.WHEAT)
                        player.triggerSwing()
                        audioEngine.playBlockPlace(SoundGroup.GRASS)
                        if (mode != GameMode.CREATIVE) consumeSelectedOne()
                    }
                    return
                }
                item.toolKind == ToolKind.BOW -> {
                    val hasArrow = mode == GameMode.CREATIVE || synchronized(slotLock) {
                        CraftingSystem.removeItems(allSlots, ItemType.ARROW, 1)
                    }
                    if (hasArrow) {
                        player.triggerSwing()
                        audioEngine.playSwing()
                        synchronized(entityLock) {
                            entityManager.shootArrow(
                                player.eyeX(), player.eyeY(), player.eyeZ(),
                                player.lookDirX(), player.lookDirY(), player.lookDirZ(),
                            )
                        }
                        if (mode != GameMode.CREATIVE) damageHeldTool()
                    }
                    return
                }
                item.toolKind == ToolKind.FISHING_ROD -> {
                    player.triggerSwing()
                    audioEngine.playSwing()
                    fishingCast = true
                    fishingTimer = 2.4f
                    showToast(Strings.fishingCast(lang))
                    if (mode != GameMode.CREATIVE) damageHeldTool()
                    return
                }
                item.isFood -> {
                    health = (health + item.foodRestore * 0.65f).coerceAtMost(20f)
                    hunger = (hunger + item.foodRestore).coerceAtMost(20f)
                    if (mode != GameMode.CREATIVE) consumeSelectedOne()
                    audioEngine.playPickup()
                    particleSystem.spawnBurst(player.x, player.y + 1.2f, player.z, 0.3f, 1f, 0.4f, 6)
                    pushHudSnapshot(60)
                    return
                }
                item.isArmor -> {
                    equippedArmor = item
                    val bonus = (slot.enchantLevel * 2f)
                    armor = (item.armorValue + bonus).coerceAtMost(20f)
                    if (mode != GameMode.CREATIVE) consumeSelectedOne()
                    audioEngine.playCraft()
                    showToast("${Strings.equip(lang)}: ${item.localizedName(lang)}")
                    pushHudSnapshot(60)
                    return
                }
            }
        }

        // 4. Place block
        val blockToPlace = item?.blockType ?: return
        val placeHit = currentHit ?: return
        val px = placeHit.placeX
        val py = placeHit.placeY
        val pz = placeHit.placeZ

        if (blockToPlace.isSolid && player.intersectsBlock(px, py, pz)) {
            showToast(Strings.cannotPlaceInside(lang))
            return
        }

        if (world.setBlock(px, py, pz, blockToPlace)) {
            multiplayer.sendBlockEdit(px, py, pz, blockToPlace)
            player.triggerSwing()
            audioEngine.playBlockPlace(blockToPlace.soundGroup)
            vibrateLight()
            playerStats = playerStats.copy(blocksPlaced = playerStats.blocksPlaced + 1)
            checkAndRecordAchievements()
            if (mode != GameMode.CREATIVE) {
                consumeSelectedOne()
            }
        }
    }

    fun summonBossAt(x: Float, y: Float, z: Float) {
        val already = synchronized(entityLock) { entityManager.findActiveBoss() }
        if (already != null) return
        synchronized(entityLock) {
            entityManager.spawnEntity(EntityKind.OBSIDIAN_WARDEN, x, y, z)
        }
        particleSystem.spawnBurst(x, y + 1f, z, 1f, 0.18f, 0.42f, 22)
        player.addCameraShake(0.75f)
        audioEngine.playThunder()
        vibrateLight()
        showToast(Strings.bossSummoned(settings.language))
        pushHudSnapshot(60)
    }

    fun performAttackTap() {
        if (screenRoute != ScreenRoute.PLAYING) return
        val mode = activeWorldMeta?.mode ?: GameMode.SURVIVAL
        val target = currentEntityTarget
        if (target != null) {
            if (target.kind == EntityKind.VILLAGER) {
                isInventoryOpen = true
                onOpenSpecialTab?.invoke(3)
                pushHudSnapshot(60)
                return
            }
            attackTargetEntity(target, getSelectedSlot(), mode)
        } else {
            player.triggerSwing()
            audioEngine.playSwing()
        }
    }

    private fun attackTargetEntity(target: WorldEntity, slot: InventorySlot?, mode: GameMode) {
        player.triggerSwing()
        audioEngine.playHit()
        vibrateLight()
        val baseDmg = slot?.item?.attackDamage ?: 2f
        val enchantBonus = (slot?.enchantLevel ?: 0) * 2.5f
        val dmg = baseDmg + enchantBonus
        val gained = synchronized(entityLock) {
            entityManager.damageEntity(target, dmg, player.x, player.z)
        }
        particleSystem.spawnBurst(target.x, target.y + 0.8f, target.z, 1f, 0.35f, 0.28f, 10)
        if (gained > 0) addXp(gained)
        if (mode != GameMode.CREATIVE) damageHeldTool()
    }

    fun applyPlayerDamage(rawAmount: Float) {
        val reduction = (armor / 28f).coerceIn(0f, 0.72f)
        val dmg = (rawAmount * (1f - reduction)).coerceAtLeast(0.5f)
        health = (health - dmg).coerceAtLeast(0f)
        hurtFlash = 0.85f
        player.addCameraShake(0.45f)
        audioEngine.playHit()
        vibrateLight()
        if (health <= 0f) {
            screenRoute = ScreenRoute.DEAD
            mineHeld = false
            moveForward = 0f; moveRight = 0f
            pushHudSnapshot(60)
        }
    }

    fun respawnPlayer() {
        val (sx, sy, sz) = world.findSpawnPoint()
        player.x = sx; player.y = sy; player.z = sz
        player.vx = 0f; player.vy = 0f; player.vz = 0f
        health = 20f; hunger = 20f
        hurtFlash = 0f
        screenRoute = ScreenRoute.PLAYING
        pushHudSnapshot(60)
    }

    fun craftRecipe(recipe: CraftingRecipe): Boolean {
        val ok = synchronized(slotLock) { CraftingSystem.craft(allSlots, recipe) }
        if (ok) {
            playerStats = playerStats.copy(itemsCrafted = playerStats.itemsCrafted + 1)
            checkAndRecordAchievements()
            audioEngine.playCraft()
            addXp(5)
            showToast(Strings.craftedMsg(settings.language, recipe.result.localizedName(settings.language)))
            pushHudSnapshot(60)
        }
        return ok
    }

    fun executeTrade(trade: VillagerTrade): Boolean {
        val ok = synchronized(slotLock) { ProgressionSystem.executeTrade(allSlots, trade) }
        if (ok) {
            playerStats = playerStats.copy(tradesCompleted = playerStats.tradesCompleted + 1)
            checkAndRecordAchievements()
            addXp(trade.xpReward)
            audioEngine.playCraft()
            showToast(Strings.tradeDone(settings.language))
            pushHudSnapshot(60)
        } else {
            showToast(Strings.tradeMissing(settings.language))
        }
        return ok
    }

    fun enchantSlot(slotIndex: Int): Boolean {
        val lang = settings.language
        val resultLevel: Int? = synchronized(slotLock) {
            val s = allSlots.getOrNull(slotIndex) ?: return@synchronized null
            if (!ProgressionSystem.canEnchant(s, level)) return@synchronized null
            val cost = ProgressionSystem.enchantCost(s)
            level = (level - cost).coerceAtLeast(1)
            val next = s.enchantLevel + 1
            allSlots[slotIndex] = s.copy(enchantLevel = next)
            next
        }
        if (resultLevel != null) {
            playerStats = playerStats.copy(enchantmentsApplied = playerStats.enchantmentsApplied + 1)
            checkAndRecordAchievements()
            audioEngine.playCraft()
            showToast(Strings.enchantedMsg(lang, resultLevel))
            pushHudSnapshot(60)
            return true
        }
        showToast(Strings.enchantNeedXp(lang))
        return false
    }

    fun claimQuest(questId: String): Boolean {
        if (claimedQuests.contains(questId)) return false
        val def = ProgressionSystem.quests.firstOrNull { it.id == questId } ?: return false
        if (def.progressSelector(playerStats) < def.target) return false
        claimedQuests.add(questId)
        synchronized(slotLock) {
            CraftingSystem.addItem(allSlots, def.rewardItem, def.rewardCount)
        }
        addXp(def.rewardXp)
        audioEngine.playCraft()
        showToast(Strings.questRewarded(settings.language))
        onProgressDirty?.invoke(exportProgress())
        pushHudSnapshot(60)
        return true
    }

    private fun checkAndRecordAchievements() {
        var changed = false
        for (def in ProgressionSystem.achievements) {
            if (!unlockedAchievements.contains(def.id) && def.condition(playerStats)) {
                unlockedAchievements.add(def.id)
                changed = true
            }
        }
        if (changed) onProgressDirty?.invoke(exportProgress())
    }

    fun giveCreativeItem(item: ItemType) {
        val count = if (item.maxStack == 1) 1 else 64
        synchronized(slotLock) {
            allSlots[selectedSlot] = InventorySlot(item, count, item.maxDurability)
        }
        audioEngine.playUiClick()
        pushHudSnapshot(60)
    }

    fun equipArmorFromSlot(index: Int) {
        synchronized(slotLock) {
            val slot = allSlots.getOrNull(index) ?: return
            if (!slot.item.isArmor) return
            equippedArmor = slot.item
            armor = (slot.item.armorValue + slot.enchantLevel * 2f).coerceAtMost(20f)
        }
        audioEngine.playCraft()
        pushHudSnapshot(60)
    }

    fun swapSlotWithHotbar(bagIndex: Int) {
        synchronized(slotLock) {
            if (bagIndex !in allSlots.indices) return
            val temp = allSlots[selectedSlot]
            allSlots[selectedSlot] = allSlots[bagIndex]
            allSlots[bagIndex] = temp
        }
        audioEngine.playUiClick()
        pushHudSnapshot(60)
    }

    private fun consumeSelectedOne() {
        synchronized(slotLock) {
            val s = allSlots[selectedSlot] ?: return
            allSlots[selectedSlot] = if (s.count <= 1) null else s.copy(count = s.count - 1)
        }
    }

    private fun damageHeldTool() {
        synchronized(slotLock) {
            val s = allSlots[selectedSlot] ?: return
            if (!s.isTool) return
            val next = s.durability - 1
            allSlots[selectedSlot] = if (next <= 0) {
                audioEngine.playBlockBreak(SoundGroup.WOOD)
                null
            } else {
                s.copy(durability = next)
            }
        }
    }

    private fun addXp(amount: Int) {
        xp += amount
        var needed = level * 25
        while (xp >= needed) {
            xp -= needed
            level++
            needed = level * 25
            audioEngine.playPickup()
        }
    }

    fun isNight(): Boolean = timeOfDay < 0.22f || timeOfDay > 0.78f

    private fun vibrateLight() {
        if (!settings.vibrationEnabled) return
        val ctx = context ?: return
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(16L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun buildMinimapBlips(): List<MinimapBlip> {
        val list = mutableListOf<MinimapBlip>()
        val range = 52f
        val px = player.x
        val pz = player.z
        // Nearby structures
        for (st in world.getNearbyStructures(floor(px).toInt(), floor(pz).toInt(), chunkRadius = 3)) {
            val rx = ((st.wx - px) / range).coerceIn(-1f, 1f)
            val rz = ((st.wz - pz) / range).coerceIn(-1f, 1f)
            list.add(MinimapBlip(rx, rz, st.type.blipColor, st.type.enName))
        }
        // Remote players (cyan)
        for (rp in multiplayer.remotePlayers.values) {
            val rx = ((rp.x - px) / range).coerceIn(-1f, 1f)
            val rz = ((rp.z - pz) / range).coerceIn(-1f, 1f)
            list.add(MinimapBlip(rx, rz, 0xFF00E5FF, rp.name))
        }
        // Active boss / hostile mobs
        synchronized(entityLock) {
            for (e in entityManager.entities) {
                if (e.kind.isBoss || e.kind.isHostile || e.kind == EntityKind.VILLAGER) {
                    val rx = ((e.x - px) / range)
                    val rz = ((e.z - pz) / range)
                    if (rx in -1f..1f && rz in -1f..1f) {
                        val col = when {
                            e.kind.isBoss -> 0xFFFF2E63
                            e.kind == EntityKind.VILLAGER -> 0xFF81C784
                            else -> 0xFFFF6E40
                        }
                        list.add(MinimapBlip(rx, rz, col))
                    }
                }
            }
        }
        return list.take(24)
    }

    fun pushHudSnapshot(fps: Int) {
        val biome = world.getBiome(floor(player.x).toInt(), floor(player.z).toInt())
        val neededXp = (level * 25).coerceAtLeast(1)
        val entCount = synchronized(entityLock) { entityManager.entities.size }
        val activeBoss = synchronized(entityLock) { entityManager.findActiveBoss() }
        val entTarget = currentEntityTarget
        val slotsCopy = snapshotSlots()
        val lang = settings.language

        onHudSnapshot?.invoke(
            GameHudState(
                screen = screenRoute,
                settings = settings,
                activeWorld = activeWorldMeta,
                health = health,
                hunger = hunger,
                armor = armor,
                xp = xp,
                level = level,
                xpProgress = (xp.toFloat() / neededXp).coerceIn(0f, 1f),
                hotbar = slotsCopy.subList(0, 9),
                inventory = slotsCopy.subList(9, 36),
                selectedSlot = selectedSlot,
                equippedArmor = equippedArmor,
                breakProgress = breakProgress,
                targetedBlock = currentHit?.blockType,
                targetedEntityName = entTarget?.kind?.let { if (lang == AppLanguage.AR) it.arName else it.enName },
                targetedEntityHealthRatio = if (entTarget != null) (entTarget.health / entTarget.kind.maxHealth).coerceIn(0f, 1f) else 0f,
                isTargetingVillager = entTarget?.kind == EntityKind.VILLAGER,
                activeBossName = activeBoss?.kind?.let { if (lang == AppLanguage.AR) it.arName else it.enName },
                activeBossHealthRatio = if (activeBoss != null) (activeBoss.health / activeBoss.kind.maxHealth).coerceIn(0f, 1f) else 0f,
                posX = floor(player.x).toInt(),
                posY = floor(player.y).toInt(),
                posZ = floor(player.z).toInt(),
                playerYaw = player.yaw,
                biomeAr = biome.localizedName(AppLanguage.AR),
                biomeEn = biome.localizedName(AppLanguage.EN),
                timeOfDay = timeOfDay,
                weather = weather,
                fps = fps,
                frameTimeMs = lastFrameMs,
                effectiveQuality = effectiveQuality,
                loadedChunks = world.chunks.size,
                entityCount = entCount,
                isUnderwater = player.isEyeUnderwater,
                isFlying = player.isFlying,
                isCrouching = player.isCrouching,
                isSprinting = player.isSprinting,
                cameraMode = settings.cameraMode,
                hurtFlash = hurtFlash,
                lightningFlash = lightningFlash,
                toastMessage = toastText,
                isInventoryOpen = isInventoryOpen,
                isFishingCast = fishingCast,
                worldIntroActive = worldIntroActive,
                isDiscoveryOpen = isDiscoveryOpen,
                regionBannerTitle = regionBannerTitle,
                regionBannerSubtitle = regionBannerSubtitle,
                regionBannerColor = regionBannerColor,
                exploredChunksCount = explorationTracker.exploredChunkCount(),
                discoveredResourcesCount = explorationTracker.discoveredResourceCount(),
                discoveredRareZonesCount = explorationTracker.discoveredRareZoneCount(),
                minimapBlips = if (settings.showMinimap) buildMinimapBlips() else emptyList(),
                stats = playerStats,
                quests = ProgressionSystem.buildQuestStates(playerStats, claimedQuests),
                achievements = ProgressionSystem.buildAchievementStates(playerStats, unlockedAchievements),
                multiplayer = multiplayer.currentUiState(),
                hardwareProfile = smartGraphics.profile,
            )
        )
    }
}
