package com.example.minicraft.core

enum class GameMode {
    SURVIVAL, CREATIVE, HARDCORE
}

enum class GraphicsQuality(
    val renderRadius: Int,
    val enableAo: Boolean,
    val enableClouds: Boolean,
    val weatherParticles: Int,
    val shadowLevel: Int,      // 0=off, 1=basic, 2=soft, 3=ultra
    val waterQuality: Int,     // 0=flat, 1=wave, 2=reflective, 3=ultra
    val antiAliasing: Boolean,
    val lightingLevel: Int,    // 0=basic, 1=dynamic, 2=enhanced, 3=ultra
) {
    LOW(
        renderRadius = 2, enableAo = false, enableClouds = false, weatherParticles = 70,
        shadowLevel = 0, waterQuality = 0, antiAliasing = false, lightingLevel = 0,
    ),
    MEDIUM(
        renderRadius = 3, enableAo = true, enableClouds = true, weatherParticles = 160,
        shadowLevel = 1, waterQuality = 1, antiAliasing = false, lightingLevel = 1,
    ),
    HIGH(
        renderRadius = 4, enableAo = true, enableClouds = true, weatherParticles = 280,
        shadowLevel = 2, waterQuality = 2, antiAliasing = true, lightingLevel = 2,
    ),
    ULTRA(
        renderRadius = 5, enableAo = true, enableClouds = true, weatherParticles = 380,
        shadowLevel = 3, waterQuality = 3, antiAliasing = true, lightingLevel = 3,
    ),
    CUSTOM(
        renderRadius = 4, enableAo = true, enableClouds = true, weatherParticles = 280,
        shadowLevel = 2, waterQuality = 2, antiAliasing = true, lightingLevel = 2,
    ),
    ;

    companion object {
        val HARDWARE_PRESETS = listOf(LOW, MEDIUM, HIGH, ULTRA)
    }
}

data class CustomGraphicsConfig(
    val shadowLevel: Int = 2,           // 0=off, 1=basic, 2=soft, 3=ultra
    val textureDetail: Int = 2,         // 0=classic, 1=smooth, 2=normal-mapped
    val renderDistance: Int = 3,        // 2..5
    val enableBloom: Boolean = true,
    val enableDof: Boolean = false,
    val enableMotionEffects: Boolean = true,
    val lightingLevel: Int = 2,         // 0=basic, 1=dynamic, 2=enhanced, 3=ultra
    val waterQuality: Int = 2,          // 0=flat, 1=wave, 2=reflective, 3=ultra
    val antiAliasing: Boolean = true,
    val vegetationDensity: Int = 2,     // 0=low, 1=med, 2=high, 3=lush
    val entityDensity: Int = 2,         // 0=low, 1=med, 2=high
    val dynamicResolution: Boolean = false,
) {
    fun serialize(): String = listOf(
        shadowLevel, textureDetail, renderDistance,
        if (enableBloom) 1 else 0,
        if (enableDof) 1 else 0,
        if (enableMotionEffects) 1 else 0,
        lightingLevel, waterQuality,
        if (antiAliasing) 1 else 0,
        vegetationDensity, entityDensity,
        if (dynamicResolution) 1 else 0,
    ).joinToString(",")

    companion object {
        fun fromPreset(q: GraphicsQuality): CustomGraphicsConfig = CustomGraphicsConfig(
            shadowLevel = q.shadowLevel,
            textureDetail = when (q) {
                GraphicsQuality.LOW -> 0
                GraphicsQuality.MEDIUM -> 1
                else -> 2
            },
            renderDistance = q.renderRadius,
            enableBloom = q == GraphicsQuality.HIGH || q == GraphicsQuality.ULTRA || q == GraphicsQuality.CUSTOM,
            enableDof = false,
            enableMotionEffects = q != GraphicsQuality.LOW,
            lightingLevel = q.lightingLevel,
            waterQuality = q.waterQuality,
            antiAliasing = q.antiAliasing,
            vegetationDensity = when (q) {
                GraphicsQuality.LOW -> 0
                GraphicsQuality.MEDIUM -> 1
                GraphicsQuality.HIGH -> 2
                else -> 3
            },
            entityDensity = when (q) {
                GraphicsQuality.LOW -> 0
                GraphicsQuality.MEDIUM -> 1
                else -> 2
            },
            dynamicResolution = false,
        )

        fun deserialize(raw: String): CustomGraphicsConfig {
            if (raw.isBlank()) return CustomGraphicsConfig()
            val t = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
            if (t.size < 12) return CustomGraphicsConfig()
            return CustomGraphicsConfig(
                shadowLevel = t[0].coerceIn(0, 3),
                textureDetail = t[1].coerceIn(0, 2),
                renderDistance = t[2].coerceIn(2, 5),
                enableBloom = t[3] != 0,
                enableDof = t[4] != 0,
                enableMotionEffects = t[5] != 0,
                lightingLevel = t[6].coerceIn(0, 3),
                waterQuality = t[7].coerceIn(0, 3),
                antiAliasing = t[8] != 0,
                vegetationDensity = t[9].coerceIn(0, 3),
                entityDensity = t[10].coerceIn(0, 2),
                dynamicResolution = t[11] != 0,
            )
        }
    }
}

enum class CameraMode {
    FIRST_PERSON, THIRD_PERSON
}

enum class WeatherType {
    CLEAR, RAIN, SNOW, STORM
}

enum class ScreenRoute {
    TITLE,
    WORLDS,
    CREATE_WORLD,
    LOADING,
    MULTIPLAYER,
    CLOUD_GAMING,
    UPDATES,
    ACHIEVEMENTS,
    SETTINGS,
    CONTROLS_EDITOR,
    ABOUT,
    PLAYING,
    PAUSED,
    DEAD,
}

enum class SoundGroup {
    GRASS, DIRT, STONE, WOOD, SAND, GLASS, SNOW, WATER, LAVA
}

enum class ToolKind {
    NONE, PICKAXE, AXE, SHOVEL, SWORD, BOW, FISHING_ROD, HOE
}

enum class EntityKind(val maxHealth: Float, val isHostile: Boolean, val arName: String, val enName: String, val isBoss: Boolean = false) {
    COW(10f, false, "بقرة", "Cow"),
    SHEEP(8f, false, "خروف", "Sheep"),
    PIG(10f, false, "خنزير", "Pig"),
    CHICKEN(5f, false, "دجاجة", "Chicken"),
    WOLF(12f, false, "ذئب", "Wolf"),
    HORSE(16f, false, "حصان", "Horse"),
    VILLAGER(16f, false, "قروي تاجر", "Villager Trader"),
    NIGHT_CRAWLER(18f, true, "زاحف الليل", "Night Crawler"),
    SHADOW_MONSTER(24f, true, "وحش الظل", "Shadow Monster"),
    SKELETON(16f, true, "هيكل عظمي", "Skeleton"),
    CAVE_CREATURE(20f, true, "كائن الكهف", "Cave Creature"),
    OBSIDIAN_WARDEN(120f, true, "حارس الأوبسيديان", "Obsidian Warden", isBoss = true),
}

data class HudControlOffsets(
    val buttonScale: Float = 1.0f,
    val joystickOffsetX: Float = 0f,
    val joystickOffsetY: Float = 0f,
    val actionOffsetX: Float = 0f,
    val actionOffsetY: Float = 0f,
)

data class GameSettings(
    val language: AppLanguage = AppLanguage.AR,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val autoGraphics: Boolean = true,
    val renderDistance: Int = 3,
    val sensitivity: Float = 0.22f,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val vibrationEnabled: Boolean = true,
    val showFps: Boolean = true,
    val showMinimap: Boolean = true,
    val invertY: Boolean = false,
    val hudScale: Float = 1.0f,
    val cameraMode: CameraMode = CameraMode.FIRST_PERSON,
    val buttonScale: Float = 1.0f,
    val joystickOffsetX: Float = 0f,
    val joystickOffsetY: Float = 0f,
    val actionOffsetX: Float = 0f,
    val actionOffsetY: Float = 0f,
    val playerName: String = "Player",
    val cinematicCamera: Boolean = true,
    val worldIntroCinematic: Boolean = true,
    val customGraphics: CustomGraphicsConfig = CustomGraphicsConfig(),
)

data class InventorySlot(
    val item: ItemType,
    val count: Int,
    val durability: Int = item.maxDurability,
    val enchantLevel: Int = 0, // 0 = normal, 1..3 = Sharpness/Efficiency/Protection
) {
    val isTool: Boolean get() = item.maxDurability > 0
}

data class WorldSummary(
    val id: String,
    val name: String,
    val seed: Long,
    val mode: GameMode,
    val timeOfDay: Float,
    val weather: WeatherType,
    val playerX: Float,
    val playerY: Float,
    val playerZ: Float,
    val yaw: Float,
    val pitch: Float,
    val health: Float,
    val hunger: Float,
    val armor: Float,
    val xp: Int,
    val level: Int,
    val lastPlayed: Long,
    val selectedHotbar: Int,
    val isFlying: Boolean = false,
    val armorItemName: String = "",
)

data class WorldBackupInfo(
    val id: String,
    val worldId: String,
    val worldName: String,
    val timestamp: Long,
    val checksum: String,
    val sizeBytes: Long,
    val label: String,
)

data class RemotePlayerInfo(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val isHost: Boolean = false,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

data class MultiplayerUiState(
    val isHosting: Boolean = false,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val hostAddress: String = "",
    val localIp: String = "",
    val port: Int = 27845,
    val sessionToken: String = "",
    val discoveredHosts: List<DiscoveredHostUi> = emptyList(),
    val connectedPlayers: List<RemotePlayerInfo> = emptyList(),
    val statusMessage: String = "",
    val lastError: String? = null,
    val bytesSent: Long = 0L,
    val bytesReceived: Long = 0L,
)

data class DiscoveredHostUi(
    val name: String,
    val hostIp: String,
    val port: Int,
    val worldName: String,
    val playerCount: Int,
)

data class HardwareProfileUi(
    val cpuCores: Int = 4,
    val totalRamMb: Long = 4096L,
    val availRamMb: Long = 2048L,
    val screenWidth: Int = 1280,
    val screenHeight: Int = 720,
    val refreshRateHz: Float = 60f,
    val glRenderer: String = "OpenGL ES 2.0",
    val recommendedQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val memoryPressurePercent: Int = 45,
    val avgFrameTimeMs: Float = 16.6f,
    val drawCalls: Int = 0,
    val visibleChunks: Int = 0,
    val totalTriangles: Int = 0,
    val worldLightsCount: Int = 0,
    val graphicsBackend: String = "GLES 2.0 Fallback",
    val shadowMapSize: Int = 0,
    val vboChunks: Int = 0,
)

data class PlayerStatsUi(
    val blocksMined: Int = 0,
    val blocksPlaced: Int = 0,
    val creaturesDefeated: Int = 0,
    val bossesDefeated: Int = 0,
    val itemsCrafted: Int = 0,
    val fishCaught: Int = 0,
    val cropsHarvested: Int = 0,
    val treasuresFound: Int = 0,
    val tradesCompleted: Int = 0,
    val enchantmentsApplied: Int = 0,
    val playTimeSeconds: Long = 0L,
)

data class QuestProgressUi(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val progress: Int,
    val target: Int,
    val rewardItem: ItemType,
    val rewardCount: Int,
    val rewardXp: Int,
    val completed: Boolean,
    val claimed: Boolean,
)

data class AchievementUi(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val unlocked: Boolean,
)

data class MinimapBlip(
    val relX: Float,
    val relZ: Float,
    val colorHex: Long,
    val label: String = "",
)

data class GameHudState(
    val screen: ScreenRoute = ScreenRoute.TITLE,
    val settings: GameSettings = GameSettings(),
    val worlds: List<WorldSummary> = emptyList(),
    val backups: List<WorldBackupInfo> = emptyList(),
    val activeWorld: WorldSummary? = null,
    val health: Float = 20f,
    val maxHealth: Float = 20f,
    val hunger: Float = 20f,
    val maxHunger: Float = 20f,
    val armor: Float = 0f,
    val maxArmor: Float = 20f,
    val xp: Int = 0,
    val level: Int = 1,
    val xpProgress: Float = 0f,
    val hotbar: List<InventorySlot?> = List(9) { null },
    val inventory: List<InventorySlot?> = List(27) { null },
    val selectedSlot: Int = 0,
    val equippedArmor: ItemType? = null,
    val breakProgress: Float = 0f,
    val targetedBlock: BlockType? = null,
    val targetedEntityName: String? = null,
    val targetedEntityHealthRatio: Float = 0f,
    val isTargetingVillager: Boolean = false,
    val activeBossName: String? = null,
    val activeBossHealthRatio: Float = 0f,
    val posX: Int = 0,
    val posY: Int = 30,
    val posZ: Int = 0,
    val playerYaw: Float = 0f,
    val biomeAr: String = "سهول",
    val biomeEn: String = "Plains",
    val timeOfDay: Float = 0.25f,
    val weather: WeatherType = WeatherType.CLEAR,
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val effectiveQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val loadedChunks: Int = 0,
    val entityCount: Int = 0,
    val isUnderwater: Boolean = false,
    val isFlying: Boolean = false,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val cameraMode: CameraMode = CameraMode.FIRST_PERSON,
    val hurtFlash: Float = 0f,
    val lightningFlash: Float = 0f,
    val toastMessage: String? = null,
    val isInventoryOpen: Boolean = false,
    val isFishingCast: Boolean = false,
    val worldIntroActive: Boolean = false,
    val isDiscoveryOpen: Boolean = false,
    val regionBannerTitle: String? = null,
    val regionBannerSubtitle: String? = null,
    val regionBannerColor: Long = 0xFF2FE4FF,
    val exploredChunksCount: Int = 0,
    val discoveredResourcesCount: Int = 0,
    val discoveredRareZonesCount: Int = 0,
    val loadingProgress: WorldLoadProgress? = null,
    val minimapBlips: List<MinimapBlip> = emptyList(),
    val stats: PlayerStatsUi = PlayerStatsUi(),
    val quests: List<QuestProgressUi> = emptyList(),
    val achievements: List<AchievementUi> = emptyList(),
    val multiplayer: MultiplayerUiState = MultiplayerUiState(),
    val hardwareProfile: HardwareProfileUi = HardwareProfileUi(),
)

data class WorldLoadProgress(
    val worldName: String,
    val seed: Long,
    val stageIndex: Int,
    val totalStages: Int,
    val stageTitleAr: String,
    val stageTitleEn: String,
    val detailAr: String,
    val detailEn: String,
    val progress: Float,
    val chunksDone: Int,
    val chunksTotal: Int,
    val elapsedMs: Long,
    val etaSeconds: Int,
    val tipAr: String,
    val tipEn: String,
)
