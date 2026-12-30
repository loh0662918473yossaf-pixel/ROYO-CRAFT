package com.example

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.ScreenRoute
import com.example.minicraft.game.GameViewModel
import com.example.minicraft.graphics.MiniCraftRenderer
import com.example.minicraft.ui.screens.AboutScreen
import com.example.minicraft.ui.screens.AchievementsStatsScreen
import com.example.minicraft.ui.screens.CloudGamingScreen
import com.example.minicraft.ui.screens.ControlsEditorScreen
import com.example.minicraft.ui.screens.CreateWorldScreen
import com.example.minicraft.ui.screens.DeathOverlay
import com.example.minicraft.ui.screens.DiscoveryDialog
import com.example.minicraft.ui.screens.GameHudScreen
import com.example.minicraft.ui.screens.InventoryCraftingDialog
import com.example.minicraft.ui.screens.LoadingScreen
import com.example.minicraft.ui.screens.MultiplayerScreen
import com.example.minicraft.ui.screens.PauseOverlay
import com.example.minicraft.ui.screens.SettingsScreen
import com.example.minicraft.ui.screens.TitleScreen
import com.example.minicraft.ui.screens.UpdatesScreen
import com.example.minicraft.ui.screens.WorldSelectScreen
import com.example.ui.theme.MiniCraftTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            val state by viewModel.hudState.collectAsStateWithLifecycle()
            val requestedTab by viewModel.requestedInventoryTab.collectAsStateWithLifecycle()
            val layoutDir = if (state.settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            var settingsReturnRoute by remember { mutableStateOf(ScreenRoute.TITLE) }

            val supportsEs30 = remember {
                runCatching {
                    val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0x20000) >= 0x30000
                }.getOrDefault(false)
            }

            val glView = remember {
                GLSurfaceView(this).apply {
                    setEGLContextClientVersion(if (supportsEs30) 3 else 2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(MiniCraftRenderer(viewModel.engine, preferEs30 = supportsEs30))
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, glView) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> glView.onResume()
                        Lifecycle.Event.ON_PAUSE -> {
                            viewModel.saveCurrentWorld(showFeedback = false)
                            glView.onPause()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            MiniCraftTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { glView },
                            modifier = Modifier.fillMaxSize(),
                        )

                        AnimatedContent(
                            targetState = state.screen,
                            transitionSpec = {
                                val fadeMs = 220
                                (fadeIn(tween(fadeMs, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.965f, animationSpec = tween(fadeMs, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(fadeMs, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                                    (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -it / 36 })
                            },
                            label = "royoScreenTransition",
                        ) { route ->
                            when (route) {
                                ScreenRoute.TITLE -> TitleScreen(
                                language = state.settings.language,
                                onSinglePlayer = { viewModel.quickPlay() },
                                onMultiplayer = { viewModel.navigateTo(ScreenRoute.MULTIPLAYER) },
                                onWorlds = { viewModel.navigateTo(ScreenRoute.WORLDS) },
                                onAchievements = { viewModel.navigateTo(ScreenRoute.ACHIEVEMENTS) },
                                onCloudGaming = { viewModel.navigateTo(ScreenRoute.CLOUD_GAMING) },
                                onUpdates = { viewModel.navigateTo(ScreenRoute.UPDATES) },
                                onSettings = {
                                    settingsReturnRoute = ScreenRoute.TITLE
                                    viewModel.navigateTo(ScreenRoute.SETTINGS)
                                },
                                onAbout = { viewModel.navigateTo(ScreenRoute.ABOUT) },
                                onToggleLanguage = {
                                    val next = if (state.settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                                    viewModel.updateSettings(state.settings.copy(language = next))
                                },
                            )

                            ScreenRoute.WORLDS -> WorldSelectScreen(
                                language = state.settings.language,
                                worlds = state.worlds,
                                backups = state.backups,
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                                onCreateNew = { viewModel.navigateTo(ScreenRoute.CREATE_WORLD) },
                                onPlayWorld = { viewModel.loadWorld(it) },
                                onDeleteWorld = { viewModel.deleteWorld(it) },
                                onCreateBackup = { viewModel.createWorldBackup(it) },
                                onRestoreBackup = { viewModel.restoreWorldBackup(it) },
                                onDeleteBackup = { viewModel.deleteWorldBackup(it) },
                            )

                            ScreenRoute.CREATE_WORLD -> CreateWorldScreen(
                                language = state.settings.language,
                                onBack = { viewModel.navigateTo(ScreenRoute.WORLDS) },
                                onCreate = { name, seed, mode -> viewModel.createAndStartWorld(name, seed, mode) },
                            )

                            ScreenRoute.LOADING -> LoadingScreen(
                                language = state.settings.language,
                                progress = state.loadingProgress,
                            )

                            ScreenRoute.MULTIPLAYER -> MultiplayerScreen(
                                language = state.settings.language,
                                initialPlayerName = state.settings.playerName,
                                mpState = state.multiplayer,
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                                onPlayLocal = { viewModel.quickPlay() },
                                onCreateRoom = { viewModel.hostLanRoom(it) },
                                onJoinRoom = { host, name -> viewModel.joinLanRoom(host, name) },
                                onDisconnect = { viewModel.disconnectLan() },
                            )

                            ScreenRoute.CLOUD_GAMING -> CloudGamingScreen(
                                language = state.settings.language,
                                gateway = viewModel.engine.cloudGateway,
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                            )

                            ScreenRoute.UPDATES -> UpdatesScreen(
                                language = state.settings.language,
                                updateManager = viewModel.engine.updateManager,
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                            )

                            ScreenRoute.ACHIEVEMENTS -> AchievementsStatsScreen(
                                language = state.settings.language,
                                stats = state.stats,
                                quests = state.quests,
                                achievements = state.achievements,
                                onClaimQuest = { viewModel.claimQuest(it) },
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                            )

                            ScreenRoute.SETTINGS -> SettingsScreen(
                                settings = state.settings,
                                hardwareProfile = state.hardwareProfile,
                                effectiveQuality = state.effectiveQuality,
                                onUpdate = { viewModel.updateSettings(it) },
                                onOpenControlsEditor = { viewModel.navigateTo(ScreenRoute.CONTROLS_EDITOR) },
                                onBack = { viewModel.navigateTo(settingsReturnRoute) },
                            )

                            ScreenRoute.CONTROLS_EDITOR -> ControlsEditorScreen(
                                settings = state.settings,
                                onSave = { viewModel.updateSettings(it) },
                                onBack = { viewModel.navigateTo(ScreenRoute.SETTINGS) },
                            )

                            ScreenRoute.ABOUT -> AboutScreen(
                                language = state.settings.language,
                                onBack = { viewModel.navigateTo(ScreenRoute.TITLE) },
                            )

                            ScreenRoute.PLAYING -> {
                                GameHudScreen(
                                    state = state,
                                    engine = viewModel.engine,
                                    onPause = { viewModel.navigateTo(ScreenRoute.PAUSED) },
                                    onOpenInventory = { viewModel.setInventoryOpen(true, 0) },
                                    onSelectSlot = { viewModel.selectHotbar(it) },
                                    onToggleCamera = { viewModel.toggleCamera() },
                                    onToggleFly = { viewModel.toggleFly() },
                                    onOpenDiscovery = { viewModel.setDiscoveryOpen(true) },
                                    onSkipIntro = { viewModel.skipWorldIntro() },
                                )
                                if (state.isInventoryOpen) {
                                    InventoryCraftingDialog(
                                        state = state,
                                        initialTab = requestedTab,
                                        onClose = { viewModel.setInventoryOpen(false) },
                                        onCraft = { viewModel.craft(it) },
                                        onTrade = { viewModel.trade(it) },
                                        onEnchant = { viewModel.enchant(it) },
                                        onClaimQuest = { viewModel.claimQuest(it) },
                                        onSwapBagSlot = { viewModel.swapBagWithHotbar(it) },
                                        onEquipArmor = { viewModel.equipArmorFromBag(it) },
                                        onGiveCreativeItem = { viewModel.giveCreativeItem(it) },
                                    )
                                }
                                if (state.isDiscoveryOpen) {
                                    DiscoveryDialog(
                                        state = state,
                                        engine = viewModel.engine,
                                        onClose = { viewModel.setDiscoveryOpen(false) },
                                    )
                                }
                            }

                            ScreenRoute.PAUSED -> PauseOverlay(
                                language = state.settings.language,
                                onResume = { viewModel.navigateTo(ScreenRoute.PLAYING) },
                                onSave = { viewModel.saveCurrentWorld(showFeedback = true) },
                                onReloadSave = {
                                    val id = state.activeWorld?.id
                                    if (id != null) viewModel.loadWorld(id)
                                    else viewModel.navigateTo(ScreenRoute.PLAYING)
                                },
                                onSettings = {
                                    settingsReturnRoute = ScreenRoute.PAUSED
                                    viewModel.navigateTo(ScreenRoute.SETTINGS)
                                },
                                onMainMenu = { viewModel.saveAndReturnToTitle() },
                            )

                            ScreenRoute.DEAD -> DeathOverlay(
                                language = state.settings.language,
                                mode = state.activeWorld?.mode ?: GameMode.SURVIVAL,
                                onRespawn = { viewModel.respawn() },
                                onMainMenu = { viewModel.saveAndReturnToTitle() },
                            )
                            }
                        }
                    }
                }
            }
        }
    }
}
