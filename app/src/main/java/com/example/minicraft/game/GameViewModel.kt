package com.example.minicraft.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ScreenRoute
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.GameDatabase
import com.example.minicraft.data.WorldRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GameDatabase.getInstance(application)
    val repository = WorldRepository(application, db.gameDao())
    val engine = GameEngine(application)

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    private val _requestedInventoryTab = MutableStateFlow(0)
    val requestedInventoryTab: StateFlow<Int> = _requestedInventoryTab.asStateFlow()

    init {
        engine.onHudSnapshot = { snap ->
            _hudState.update { curr ->
                snap.copy(
                    worlds = curr.worlds,
                    backups = curr.backups,
                )
            }
        }
        engine.onAutoSaveRequested = { saveCurrentWorld(showFeedback = false) }
        engine.onProgressDirty = { progress ->
            viewModelScope.launch { repository.saveProgress(progress) }
        }
        engine.onOpenSpecialTab = { tab ->
            _requestedInventoryTab.value = tab
            _hudState.update { it.copy(isInventoryOpen = true) }
        }
        engine.multiplayer.onStateChanged = { mpState ->
            _hudState.update { it.copy(multiplayer = mpState) }
        }

        viewModelScope.launch {
            val loadedSettings = repository.loadSettings()
            engine.updateSettings(loadedSettings)
            val progress = repository.loadProgress()
            engine.applyLoadedProgress(progress)
            _hudState.update {
                it.copy(
                    settings = loadedSettings,
                    stats = progress.stats,
                    quests = ProgressionSystem.buildQuestStates(progress.stats, progress.claimedQuests),
                    achievements = ProgressionSystem.buildAchievementStates(progress.stats, progress.unlockedAchievements),
                    hardwareProfile = engine.smartGraphics.profile,
                    multiplayer = engine.multiplayer.currentUiState(),
                )
            }
        }

        viewModelScope.launch {
            repository.worldsFlow.collect { list ->
                _hudState.update { it.copy(worlds = list) }
            }
        }

        viewModelScope.launch {
            repository.backupsFlow.collect { list ->
                _hudState.update { it.copy(backups = list) }
            }
        }
    }

    fun navigateTo(route: ScreenRoute) {
        engine.audioEngine.playUiClick()
        engine.screenRoute = route
        if (route == ScreenRoute.PAUSED || route == ScreenRoute.TITLE) {
            engine.mineHeld = false
            engine.moveForward = 0f
            engine.moveRight = 0f
        }
        if (route == ScreenRoute.MULTIPLAYER) {
            engine.multiplayer.startDiscovery()
        } else {
            engine.multiplayer.stopDiscovery()
        }
        if (route == ScreenRoute.TITLE) {
            engine.audioEngine.stopMusic()
        }
        engine.pushHudSnapshot(_hudState.value.fps)
        _hudState.update {
            it.copy(
                screen = route,
                isInventoryOpen = false,
                hardwareProfile = engine.smartGraphics.profile,
                multiplayer = engine.multiplayer.currentUiState(),
            )
        }
    }

    fun quickPlay() {
        val latest = _hudState.value.worlds.firstOrNull()
        if (latest != null) {
            loadWorld(latest.id)
        } else {
            navigateTo(ScreenRoute.CREATE_WORLD)
        }
    }

    fun createAndStartWorld(name: String, seed: Long, mode: GameMode) {
        val cleanName = name.trim().ifBlank { "عالم جديد" }
        val meta = WorldSummary(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            seed = seed,
            mode = mode,
            timeOfDay = 0.36f,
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
            isFlying = mode == GameMode.CREATIVE,
        )
        launchWorldWithPreloader(meta = meta, savedData = null, saveAfterLoad = true)
    }

    fun loadWorld(worldId: String) {
        viewModelScope.launch {
            val data = repository.loadWorld(worldId) ?: return@launch
            launchWorldWithPreloader(meta = data.summary, savedData = data, saveAfterLoad = false)
        }
    }

    private fun launchWorldWithPreloader(
        meta: WorldSummary,
        savedData: com.example.minicraft.data.LoadedWorldData?,
        saveAfterLoad: Boolean,
    ) {
        engine.audioEngine.playUiClick()
        engine.screenRoute = ScreenRoute.LOADING
        _hudState.update {
            it.copy(
                screen = ScreenRoute.LOADING,
                activeWorld = meta,
                isInventoryOpen = false,
                isDiscoveryOpen = false,
                loadingProgress = null,
            )
        }
        viewModelScope.launch {
            val maxMemChunks = if (engine.smartGraphics.profile.totalRamMb <= 3200L) 36 else 64
            val bundle = WorldPreloader.preload(
                meta = meta,
                savedData = savedData,
                renderRadius = engine.effectiveRenderDistance,
                maxMemoryChunks = maxMemChunks,
                onProgress = { prog ->
                    _hudState.update { curr -> curr.copy(loadingProgress = prog) }
                },
            )
            engine.applyPreloadedWorld(bundle)
            _hudState.update {
                it.copy(
                    screen = ScreenRoute.PLAYING,
                    activeWorld = meta,
                    loadingProgress = null,
                )
            }
            if (saveAfterLoad) {
                saveCurrentWorld(showFeedback = false)
            }
        }
    }

    fun saveCurrentWorld(showFeedback: Boolean = true) {
        val snap = engine.buildSaveSnapshot() ?: return
        val slotsCopy = engine.snapshotSlots()
        val entCopy = synchronized(engine.entityLock) { engine.entityManager.entities.toList() }
        val deltas = engine.world.exportDeltas()
        val progress = engine.exportProgress()
        viewModelScope.launch {
            repository.saveWorld(snap, slotsCopy, entCopy, deltas)
            repository.saveProgress(progress)
            if (showFeedback) {
                engine.showToast(Strings.savedSuccess(engine.settings.language))
                engine.pushHudSnapshot(_hudState.value.fps)
            }
        }
    }

    fun deleteWorld(worldId: String) {
        viewModelScope.launch {
            repository.deleteWorld(worldId)
            engine.audioEngine.playUiClick()
        }
    }

    fun createWorldBackup(worldId: String, label: String = "Manual") {
        viewModelScope.launch {
            val res = repository.createBackup(worldId, label)
            val lang = engine.settings.language
            val msg = if (res.isSuccess) Strings.backupCreated(lang) else Strings.backupFailed(lang)
            engine.showToast(msg)
            engine.pushHudSnapshot(_hudState.value.fps)
        }
    }

    fun restoreWorldBackup(backupId: String) {
        viewModelScope.launch {
            val res = repository.restoreBackup(backupId)
            val lang = engine.settings.language
            if (res.isSuccess) {
                engine.showToast(Strings.backupRestored(lang))
            } else {
                engine.showToast(Strings.backupFailed(lang))
            }
            engine.pushHudSnapshot(_hudState.value.fps)
        }
    }

    fun deleteWorldBackup(backupId: String) {
        viewModelScope.launch {
            repository.deleteBackup(backupId)
            engine.audioEngine.playUiClick()
        }
    }

    // Multiplayer LAN / Hotspot Controls
    fun hostLanRoom(playerName: String) {
        val cleanName = playerName.trim().ifBlank { "Host" }
        updateSettings(engine.settings.copy(playerName = cleanName))
        val targetWorld = _hudState.value.activeWorld ?: _hudState.value.worlds.firstOrNull()
        val seed = targetWorld?.seed ?: 202607L
        val worldName = targetWorld?.name ?: "ROYO CRAFT ™ LAN"
        viewModelScope.launch {
            val boundPort = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                engine.multiplayer.startHosting(cleanName, worldName, seed)
            }
            if (boundPort > 0) {
                if (_hudState.value.activeWorld == null) {
                    createAndStartWorld(worldName, seed, GameMode.SURVIVAL)
                } else {
                    navigateTo(ScreenRoute.PLAYING)
                }
            }
        }
    }

    fun joinLanRoom(hostAddress: String, playerName: String) {
        val cleanName = playerName.trim().ifBlank { "Guest" }
        updateSettings(engine.settings.copy(playerName = cleanName))
        engine.multiplayer.joinHost(hostAddress, cleanName)
    }

    fun disconnectLan() {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                engine.multiplayer.disconnect()
            }
            _hudState.update { it.copy(multiplayer = engine.multiplayer.currentUiState()) }
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        engine.updateSettings(newSettings)
        _hudState.update {
            it.copy(
                settings = newSettings,
                effectiveQuality = engine.effectiveQuality,
                hardwareProfile = engine.smartGraphics.profile,
            )
        }
        viewModelScope.launch {
            repository.saveSettings(newSettings)
        }
    }

    fun setInventoryOpen(open: Boolean, initialTab: Int = 0) {
        _requestedInventoryTab.value = initialTab
        engine.isInventoryOpen = open
        if (open) engine.isDiscoveryOpen = false
        engine.mineHeld = false
        engine.moveForward = 0f; engine.moveRight = 0f
        engine.audioEngine.playUiClick()
        _hudState.update { it.copy(isInventoryOpen = open, isDiscoveryOpen = if (open) false else it.isDiscoveryOpen) }
        if (open) engine.pushHudSnapshot(_hudState.value.fps)
    }

    fun setDiscoveryOpen(open: Boolean) {
        engine.isDiscoveryOpen = open
        if (open) engine.isInventoryOpen = false
        engine.mineHeld = false
        engine.moveForward = 0f; engine.moveRight = 0f
        engine.audioEngine.playUiClick()
        _hudState.update { it.copy(isDiscoveryOpen = open, isInventoryOpen = if (open) false else it.isInventoryOpen) }
        if (open) engine.pushHudSnapshot(_hudState.value.fps)
    }

    fun selectHotbar(idx: Int) = engine.selectHotbar(idx)
    fun craft(recipe: CraftingRecipe) = engine.craftRecipe(recipe)
    fun trade(trade: VillagerTrade) = engine.executeTrade(trade)
    fun enchant(slotIdx: Int) = engine.enchantSlot(slotIdx)
    fun claimQuest(questId: String) = engine.claimQuest(questId)
    fun giveCreativeItem(item: ItemType) = engine.giveCreativeItem(item)
    fun equipArmorFromBag(bagIdx: Int) = engine.equipArmorFromSlot(9 + bagIdx)
    fun swapBagWithHotbar(bagIdx: Int) = engine.swapSlotWithHotbar(9 + bagIdx)
    fun toggleCamera() {
        engine.toggleCameraMode()
        _hudState.update { it.copy(cameraMode = engine.settings.cameraMode, settings = engine.settings) }
    }

    fun toggleFly() = engine.toggleFly()
    fun respawn() = engine.respawnPlayer()
    fun skipWorldIntro() {
        engine.skipWorldIntro()
        _hudState.update { it.copy(worldIntroActive = false) }
    }

    fun saveAndReturnToTitle() {
        saveCurrentWorld(showFeedback = false)
        engine.prepareTitleShowcaseWorld()
        engine.audioEngine.stopMusic()
        _hudState.update { it.copy(screen = ScreenRoute.TITLE, isInventoryOpen = false) }
    }

    override fun onCleared() {
        saveCurrentWorld(showFeedback = false)
        engine.multiplayer.release()
        engine.audioEngine.release()
        super.onCleared()
    }
}
