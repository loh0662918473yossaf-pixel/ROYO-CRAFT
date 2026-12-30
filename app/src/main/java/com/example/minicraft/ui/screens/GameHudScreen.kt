package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WeatherType
import com.example.minicraft.game.GameEngine
import com.example.minicraft.ui.components.ItemIcon
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArmorSteel
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.HudSlotBg
import com.example.ui.theme.HudSlotSelected
import com.example.ui.theme.HungerOchre
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OverlayGlass
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.XpLime
import kotlin.math.hypot

@Composable
fun GameHudScreen(
    state: GameHudState,
    engine: GameEngine,
    onPause: () -> Unit,
    onOpenInventory: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleFly: () -> Unit,
    onOpenDiscovery: () -> Unit = {},
    onSkipIntro: () -> Unit = {},
) {
    BackHandler(onBack = onPause)
    val lang = state.settings.language
    val isCreative = state.activeWorld?.mode == GameMode.CREATIVE
    val isNight = state.timeOfDay < 0.22f || state.timeOfDay > 0.78f

    Box(modifier = Modifier.fillMaxSize()) {
        // Underwater caustic-tinted vignette
        if (state.isUnderwater) {
            Box(Modifier.fillMaxSize().background(Color(0x5A0A4A74)))
        }
        // Optional subtle cinematic depth vignette (custom graphics profile)
        if (state.settings.customGraphics.enableDof || (state.settings.customGraphics.enableMotionEffects && state.isSprinting)) {
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xFF060B12).copy(
                                alpha = (if (state.settings.customGraphics.enableDof) 0.24f else 0f) +
                                    (if (state.isSprinting && state.settings.customGraphics.enableMotionEffects) 0.14f else 0f)
                            ),
                        )
                    )
                )
            )
        }
        // Hurt pulse overlay
        if (state.hurtFlash > 0.02f) {
            Box(Modifier.fillMaxSize().background(TerracottaRed.copy(alpha = state.hurtFlash * 0.42f)))
        }
        // Lightning flash
        if (state.lightningFlash > 0.05f) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = state.lightningFlash * 0.35f)))
        }

        // Invisible Right/Center Touch-Look Drag Zone (smooth 3D camera rotation!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.settings.sensitivity, state.settings.invertY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        engine.player.turn(
                            deltaYaw = dragAmount.x * state.settings.sensitivity,
                            deltaPitch = dragAmount.y * state.settings.sensitivity,
                            invertY = state.settings.invertY,
                        )
                    }
                }
        )

        // Floating Skip Intro pill during cinematic world entry flyover
        AnimatedVisibility(
            visible = state.worldIntroActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 18.dp),
        ) {
            Surface(
                onClick = onSkipIntro,
                color = OverlayGlass,
                border = BorderStroke(1.5.dp, DiamondCyan.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.height(48.dp).testTag("hud_skip_intro_btn"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 18.dp),
                ) {
                    Text(
                        text = Strings.skipIntro(lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = DiamondCyan,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Center Crosshair + Circular Mining Progress Indicator (hidden during intro flyover)
        if (!state.worldIntroActive) Box(modifier = Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(38.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - 8.dp.toPx(), cy), Offset(cx + 8.dp.toPx(), cy), strokeWidth = 2.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, cy - 8.dp.toPx()), Offset(cx, cy + 8.dp.toPx()), strokeWidth = 2.dp.toPx())
                if (state.breakProgress > 0.02f) {
                    drawArc(
                        color = AmberGold,
                        startAngle = -90f,
                        sweepAngle = 360f * state.breakProgress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }

        // HUD Overlay Content (physical LTR positions so left thumb moves & right thumb acts even in Arabic RTL)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            // TOP BAR: Survival Stats + World Info + Camera/Pause
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Health / Hunger / Armor / XP (hidden or minimal in Creative)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!isCreative) {
                        StatBadgeRow(
                            health = state.health,
                            hunger = state.hunger,
                            armor = state.armor,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(Strings.levelLabel(lang, state.level), style = MaterialTheme.typography.labelSmall, color = XpLime)
                            LinearProgressIndicator(
                                progress = { state.xpProgress },
                                color = XpLime,
                                trackColor = ObsidianDeep.copy(alpha = 0.6f),
                                modifier = Modifier.width(120.dp).height(5.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    } else {
                        Surface(
                            color = OverlayGlass,
                            border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                Strings.creative(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = DiamondCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Targeted entity health bar when aiming at a creature
                    if (state.targetedEntityName != null) {
                        Surface(
                            color = OverlayGlass,
                            border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(state.targetedEntityName, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                LinearProgressIndicator(
                                    progress = { state.targetedEntityHealthRatio },
                                    color = HeartCrimson,
                                    trackColor = ObsidianDeep,
                                    modifier = Modifier.width(100.dp).height(4.dp),
                                )
                            }
                        }
                    }
                }

                // Center: Coords / Biome / Weather / FPS badge
                if (state.settings.showFps) {
                    Surface(
                        color = OverlayGlass,
                        border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                if (isNight) Icons.Default.NightsStay else Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = if (isNight) DiamondCyan else AmberGold,
                                modifier = Modifier.size(14.dp),
                            )
                            if (state.weather != WeatherType.CLEAR) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = DiamondCyan, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                "${if (lang == AppLanguage.AR) state.biomeAr else state.biomeEn} • ${state.posX},${state.posY},${state.posZ}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                            Text("${state.fps} FPS", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                }

                // Right: Camera Switch + Pause + LAN badge
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.multiplayer.isConnected) {
                            Surface(
                                color = EmeraldPrimary.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, EmeraldPrimary),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    "LAN ${state.multiplayer.connectedPlayers.size + 1}p",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = onOpenDiscovery,
                            color = OverlayGlass,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.7f)),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).testTag("hud_discovery_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Explore, contentDescription = Strings.discoveryTitle(lang), tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(
                            onClick = onToggleCamera,
                            color = OverlayGlass,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).testTag("hud_camera_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = Strings.cameraMode(lang), tint = DiamondCyan, modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(
                            onClick = onPause,
                            color = OverlayGlass,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).testTag("hud_pause_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Pause, contentDescription = Strings.paused(lang), tint = TextPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    // Compact Radar Minimap showing structures, boss, villagers & remote LAN players
                    if (state.settings.showMinimap) {
                        MinimapRadar(blips = state.minimapBlips, playerYaw = state.playerYaw)
                    }
                }
            }

            // Boss Health Bar Banner when Obsidian Warden is active
            if (state.activeBossName != null) {
                Surface(
                    color = ObsidianDeep.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, Color(0xFFFF2E63)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp).width(280.dp).testTag("hud_boss_bar"),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.activeBossName, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF2E63), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { state.activeBossHealthRatio },
                            color = Color(0xFFFF2E63),
                            trackColor = SlateBorder,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }

            // Bonus #1: Animated Region / Rare-Zone Banner on biome or rare zone transition
            AnimatedVisibility(
                visible = state.regionBannerTitle != null && !state.worldIntroActive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (state.activeBossName != null) 82.dp else 44.dp),
            ) {
                val accent = Color(state.regionBannerColor)
                Surface(
                    color = ObsidianDeep.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("hud_region_banner"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                    ) {
                        Text(
                            state.regionBannerTitle.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            state.regionBannerSubtitle.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Toast notification banner
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(
                    top = when {
                        state.activeBossName != null && state.regionBannerTitle != null -> 138.dp
                        state.activeBossName != null || state.regionBannerTitle != null -> 96.dp
                        else -> 42.dp
                    }
                ),
            ) {
                Surface(
                    color = ObsidianDeep.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            val btnScale = state.settings.buttonScale.coerceIn(0.75f, 1.35f)
            val joyOff = androidx.compose.ui.unit.IntOffset(
                state.settings.joystickOffsetX.toInt(),
                state.settings.joystickOffsetY.toInt(),
            )
            val actOff = androidx.compose.ui.unit.IntOffset(
                state.settings.actionOffsetX.toInt(),
                state.settings.actionOffsetY.toInt(),
            )

            // LEFT BOTTOM: Virtual Touch Joystick + Crouch (customizable offsets & scale)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 64.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.padding(start = joyOff.x.coerceAtLeast(0).dp, bottom = (-joyOff.y).coerceAtLeast(0).dp)) {
                    VirtualJoystick(
                        scale = btnScale,
                        onMove = { fwd, right ->
                            engine.moveForward = fwd
                            engine.moveRight = right
                        }
                    )
                }
                HoldActionCircle(
                    label = Strings.crouch(lang),
                    tint = if (state.isCrouching) AmberGold else SlateBorder,
                    sizeDp = (50 * btnScale).toInt().coerceAtLeast(48),
                    testTag = "hud_crouch_btn",
                    onHoldChanged = { engine.crouchHeld = it },
                )
            }

            // RIGHT BOTTOM: Mine (hold), Place/Use/Trade (tap), Jump/Fly Up, Creative Fly Toggle
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        bottom = (64 + (-actOff.y).coerceAtLeast(0)).dp,
                        end = (-actOff.x).coerceAtLeast(0).dp,
                    ),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isCreative) {
                        Surface(
                            onClick = onToggleFly,
                            color = if (state.isFlying) DiamondCyan.copy(alpha = 0.45f) else OverlayGlass,
                            border = BorderStroke(1.5.dp, if (state.isFlying) DiamondCyan else SlateBorder),
                            shape = CircleShape,
                            modifier = Modifier.size((50 * btnScale).toInt().coerceAtLeast(48).dp).testTag("hud_fly_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Flight, contentDescription = Strings.fly(lang), tint = DiamondCyan, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    // MINE (Hold to break block with progress ring!)
                    HoldActionCircle(
                        label = Strings.mine(lang),
                        tint = TerracottaRed,
                        sizeDp = (62 * btnScale).toInt().coerceAtLeast(48),
                        testTag = "hud_mine_btn",
                        onHoldChanged = { held ->
                            engine.mineHeld = held
                            if (held) engine.performAttackTap()
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // USE / PLACE / TRADE
                    Surface(
                        onClick = { engine.performPrimaryUseOrPlace() },
                        color = EmeraldPrimary.copy(alpha = if (state.isTargetingVillager) 0.48f else 0.28f),
                        border = BorderStroke(2.dp, if (state.isTargetingVillager) AmberGold else EmeraldPrimary),
                        shape = CircleShape,
                        modifier = Modifier.size((62 * btnScale).toInt().coerceAtLeast(48).dp).testTag("hud_place_btn"),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Build, contentDescription = Strings.place(lang), tint = if (state.isTargetingVillager) AmberGold else EmeraldPrimary, modifier = Modifier.size(20.dp))
                            Text(if (state.isTargetingVillager) Strings.trading(lang) else Strings.place(lang), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }

                    // JUMP / SWIM / FLY UP
                    HoldActionCircle(
                        label = Strings.jump(lang),
                        tint = DiamondCyan,
                        sizeDp = (62 * btnScale).toInt().coerceAtLeast(48),
                        testTag = "hud_jump_btn",
                        onHoldChanged = { engine.jumpHeld = it },
                    )
                }
            }

            // BOTTOM CENTER: 9-Slot Hotbar + Selected Item Name + Inventory Button
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val activeSlot = state.hotbar.getOrNull(state.selectedSlot)
                val targetName = state.targetedBlock?.localizedName(lang)
                val labelText = activeSlot?.item?.localizedName(lang) ?: targetName
                if (!labelText.isNullOrBlank()) {
                    Surface(color = ObsidianDeep.copy(alpha = 0.65f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            labelText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(OverlayGlass)
                        .padding(4.dp),
                ) {
                    state.hotbar.forEachIndexed { idx, slot ->
                        val selected = idx == state.selectedSlot
                        Surface(
                            color = HudSlotBg,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) HudSlotSelected else SlateBorder.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onSelectSlot(idx) }
                                .testTag("hotbar_slot_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (slot != null) {
                                    ItemIcon(slot.item, size = 26.dp)
                                    if (slot.count > 1) {
                                        Text(
                                            "${slot.count}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                        )
                                    }
                                    if (slot.isTool && slot.durability < slot.item.maxDurability) {
                                        val ratio = (slot.durability.toFloat() / slot.item.maxDurability).coerceIn(0f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth(0.8f)
                                                .padding(bottom = 2.dp)
                                                .height(3.dp)
                                                .background(ObsidianDeep)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(ratio)
                                                    .background(if (ratio > 0.35f) EmeraldPrimary else TerracottaRed)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Inventory / Crafting Button
                    Surface(
                        color = AmberGold.copy(alpha = 0.25f),
                        border = BorderStroke(1.5.dp, AmberGold),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onOpenInventory)
                            .testTag("hud_inventory_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Backpack, contentDescription = Strings.inventory(lang), tint = AmberGold, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun StatBadgeRow(health: Float, hunger: Float, armor: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = OverlayGlass, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, HeartCrimson.copy(alpha = 0.5f))) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = HeartCrimson, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${health.toInt()}/20", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
        }
        Surface(color = OverlayGlass, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, HungerOchre.copy(alpha = 0.5f))) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Restaurant, contentDescription = null, tint = HungerOchre, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${hunger.toInt()}/20", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
        }
        if (armor > 0f) {
            Surface(color = OverlayGlass, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, ArmorSteel.copy(alpha = 0.5f))) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ArmorSteel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${armor.toInt()}/20", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun HoldActionCircle(
    label: String,
    tint: Color,
    sizeDp: Int,
    testTag: String,
    onHoldChanged: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = tint.copy(alpha = if (pressed) 0.55f else 0.24f),
        border = BorderStroke(2.dp, tint),
        shape = CircleShape,
        modifier = Modifier
            .size(sizeDp.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChanged(true)
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    pressed = false
                    onHoldChanged(false)
                }
            }
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MinimapRadar(blips: List<com.example.minicraft.core.MinimapBlip>, playerYaw: Float) {
    Surface(
        color = ObsidianDeep.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, DiamondCyan.copy(alpha = 0.65f)),
        shape = CircleShape,
        modifier = Modifier.size(72.dp).testTag("hud_minimap"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            drawCircle(SlateBorder.copy(alpha = 0.35f), radius = r * 0.5f, center = c, style = Stroke(1.dp.toPx()))
            for (b in blips) {
                val bx = c.x + b.relX * r * 0.88f
                val by = c.y + b.relZ * r * 0.88f
                drawCircle(Color(b.colorHex), radius = 3.2.dp.toPx(), center = Offset(bx, by))
            }
            // Player facing needle
            val rad = Math.toRadians(playerYaw.toDouble())
            val tip = Offset(c.x + kotlin.math.sin(rad).toFloat() * 8.dp.toPx(), c.y - kotlin.math.cos(rad).toFloat() * 8.dp.toPx())
            drawLine(Color.White, c, tip, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(EmeraldPrimary, radius = 3.dp.toPx(), center = c)
        }
    }
}

@Composable
private fun VirtualJoystick(
    scale: Float = 1f,
    onMove: (forward: Float, right: Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val radiusDp = (56f * scale.coerceIn(0.75f, 1.35f)).dp

    Canvas(
        modifier = Modifier
            .size(radiusDp * 2)
            .pointerInput(Unit) {
                val maxR = size.width / 2f * 0.72f
                val center = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val ptr = event.changes.firstOrNull { it.id == down.id }
                        if (ptr != null && ptr.pressed) {
                            ptr.consume()
                            val delta = ptr.position - center
                            val dist = hypot(delta.x, delta.y)
                            val clamped = if (dist > maxR) delta * (maxR / dist) else delta
                            knob = clamped
                            onMove(
                                (-clamped.y / maxR).coerceIn(-1f, 1f),
                                (clamped.x / maxR).coerceIn(-1f, 1f),
                            )
                        } else break
                    } while (event.changes.any { it.pressed })
                    knob = Offset.Zero
                    onMove(0f, 0f)
                }
            }
            .testTag("hud_joystick"),
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(ObsidianDeep.copy(alpha = 0.45f), radius = size.width / 2f, center = center)
        drawCircle(SlateBorder.copy(alpha = 0.75f), radius = size.width / 2f, center = center, style = Stroke(2.dp.toPx()))
        drawCircle(DiamondCyan.copy(alpha = 0.55f), radius = (22f * scale).dp.toPx(), center = center + knob)
        drawCircle(Color.White.copy(alpha = 0.85f), radius = (22f * scale).dp.toPx(), center = center + knob, style = Stroke(2.dp.toPx()))
    }
}
