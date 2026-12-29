package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.CameraMode
import com.example.minicraft.core.CustomGraphicsConfig
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.HardwareProfileUi
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.RoyoGlassPanel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OverlayGlassStrong
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    hardwareProfile: HardwareProfileUi,
    effectiveQuality: GraphicsQuality,
    onUpdate: (GameSettings) -> Unit,
    onOpenControlsEditor: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val lang = settings.language
    var selectedCat by remember { mutableIntStateOf(0) } // 0=Graphics, 1=Camera, 2=Audio, 3=Controls, 4=System

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.Center)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(lang), tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text(Strings.settings(lang), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Dark Fantasy Side Category Rail
                RoyoGlassPanel(
                    cornerRadius = 14.dp,
                    accentBorder = DiamondCyan.copy(alpha = 0.45f),
                    modifier = Modifier.width(178.dp).fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CategoryRailItem(Strings.settingsCatGraphics(lang), Icons.Default.AutoAwesome, EmeraldPrimary, selectedCat == 0, "settings_cat_graphics") { selectedCat = 0 }
                        CategoryRailItem(Strings.settingsCatCamera(lang), Icons.Default.Videocam, DiamondCyan, selectedCat == 1, "settings_cat_camera") { selectedCat = 1 }
                        CategoryRailItem(Strings.settingsCatAudio(lang), Icons.Default.VolumeUp, AmberGold, selectedCat == 2, "settings_cat_audio") { selectedCat = 2 }
                        CategoryRailItem(Strings.settingsCatControls(lang), Icons.Default.Gamepad, DiamondCyan, selectedCat == 3, "settings_cat_controls") { selectedCat = 3 }
                        CategoryRailItem(Strings.settingsCatSystem(lang), Icons.Default.Language, EmeraldPrimary, selectedCat == 4, "settings_cat_system") { selectedCat = 4 }
                    }
                }

                // Active Category Panel with smooth AnimatedContent transition
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = selectedCat,
                        transitionSpec = {
                            fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
                        },
                        label = "settingsCategoryTransition",
                    ) { cat ->
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (cat) {
                                0 -> GraphicsSettingsSection(settings, hardwareProfile, effectiveQuality, lang, onUpdate)
                                1 -> CameraSettingsSection(settings, lang, onUpdate)
                                2 -> AudioSettingsSection(settings, lang, onUpdate)
                                3 -> ControlsSettingsSection(settings, lang, onUpdate, onOpenControlsEditor)
                                4 -> SystemSettingsSection(settings, hardwareProfile, lang, onUpdate)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRailItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.20f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.85f) else Color.Transparent),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else TextSecondary, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GraphicsSettingsSection(
    settings: GameSettings,
    hardwareProfile: HardwareProfileUi,
    effectiveQuality: GraphicsQuality,
    lang: AppLanguage,
    onUpdate: (GameSettings) -> Unit,
) {
    SettingCard(accent = EmeraldPrimary) {
        Text(Strings.graphics(lang), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
        ToggleRow(Strings.autoGraphics(lang), settings.autoGraphics) {
            onUpdate(settings.copy(autoGraphics = it))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            GraphicsQuality.entries.forEach { q ->
                val lbl = when (q) {
                    GraphicsQuality.LOW -> Strings.qualityLow(lang)
                    GraphicsQuality.MEDIUM -> Strings.qualityMed(lang)
                    GraphicsQuality.HIGH -> Strings.qualityHigh(lang)
                    GraphicsQuality.ULTRA -> Strings.qualityUltra(lang)
                    GraphicsQuality.CUSTOM -> Strings.qualityCustom(lang)
                }
                FilterChip(
                    selected = (if (settings.autoGraphics && settings.graphicsQuality != GraphicsQuality.CUSTOM) effectiveQuality else settings.graphicsQuality) == q,
                    onClick = {
                        if (q == GraphicsQuality.CUSTOM) {
                            onUpdate(settings.copy(autoGraphics = false, graphicsQuality = GraphicsQuality.CUSTOM))
                        } else {
                            onUpdate(
                                settings.copy(
                                    autoGraphics = false,
                                    graphicsQuality = q,
                                    renderDistance = q.renderRadius,
                                    customGraphics = CustomGraphicsConfig.fromPreset(q),
                                )
                            )
                        }
                    },
                    label = { Text(lbl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (q == GraphicsQuality.CUSTOM) AmberGold else EmeraldPrimary,
                        selectedLabelColor = ObsidianDeep,
                    ),
                    modifier = Modifier.height(48.dp).testTag("gfx_chip_${q.name.lowercase()}"),
                )
            }
        }

        if (settings.graphicsQuality == GraphicsQuality.CUSTOM) {
            val cg = settings.customGraphics
            Surface(
                color = ObsidianDeep.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("custom_gfx_panel"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SliderRow("${Strings.shadowQuality(lang)}: ${cg.shadowLevel}/3", cg.shadowLevel.toFloat(), 0f..3f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(shadowLevel = it.toInt())))
                    }
                    SliderRow("${Strings.textureDetail(lang)}: ${cg.textureDetail}/2", cg.textureDetail.toFloat(), 0f..2f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(textureDetail = it.toInt())))
                    }
                    SliderRow("${Strings.lightingQuality(lang)}: ${cg.lightingLevel}/3", cg.lightingLevel.toFloat(), 0f..3f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(lightingLevel = it.toInt())))
                    }
                    SliderRow("${Strings.waterQuality(lang)}: ${cg.waterQuality}/3", cg.waterQuality.toFloat(), 0f..3f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(waterQuality = it.toInt())))
                    }
                    SliderRow("${Strings.vegetationDensity(lang)}: ${cg.vegetationDensity}/3", cg.vegetationDensity.toFloat(), 0f..3f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(vegetationDensity = it.toInt())))
                    }
                    SliderRow("${Strings.entityDensity(lang)}: ${cg.entityDensity}/2", cg.entityDensity.toFloat(), 0f..2f) {
                        onUpdate(settings.copy(customGraphics = cg.copy(entityDensity = it.toInt())))
                    }
                    ToggleRow(Strings.bloomEffect(lang), cg.enableBloom) {
                        onUpdate(settings.copy(customGraphics = cg.copy(enableBloom = it)))
                    }
                    ToggleRow(Strings.dofEffect(lang), cg.enableDof) {
                        onUpdate(settings.copy(customGraphics = cg.copy(enableDof = it)))
                    }
                    ToggleRow(Strings.motionEffects(lang), cg.enableMotionEffects) {
                        onUpdate(settings.copy(customGraphics = cg.copy(enableMotionEffects = it)))
                    }
                    ToggleRow(Strings.antiAliasing(lang), cg.antiAliasing) {
                        onUpdate(settings.copy(customGraphics = cg.copy(antiAliasing = it)))
                    }
                    ToggleRow(Strings.dynamicRes(lang), cg.dynamicResolution) {
                        onUpdate(settings.copy(customGraphics = cg.copy(dynamicResolution = it)))
                    }
                }
            }
        }

        SliderRow(
            label = "${Strings.renderDistance(lang)}: ${if (settings.graphicsQuality == GraphicsQuality.CUSTOM) settings.customGraphics.renderDistance else settings.renderDistance}",
            value = (if (settings.graphicsQuality == GraphicsQuality.CUSTOM) settings.customGraphics.renderDistance else settings.renderDistance).toFloat(),
            range = 2f..5f,
            onChange = {
                val d = it.toInt()
                onUpdate(settings.copy(autoGraphics = false, renderDistance = d, customGraphics = settings.customGraphics.copy(renderDistance = d)))
            },
        )
        ToggleRow(Strings.showFps(lang), settings.showFps) {
            onUpdate(settings.copy(showFps = it))
        }
        ToggleRow(Strings.showMinimap(lang), settings.showMinimap) {
            onUpdate(settings.copy(showMinimap = it))
        }

        Surface(
            color = ObsidianDeep.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, SlateBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Draw Calls: ${hardwareProfile.drawCalls} • VBOs: ${hardwareProfile.vboChunks} (${hardwareProfile.visibleChunks} vis) • Tris: ${hardwareProfile.totalTriangles} • Lights: ${hardwareProfile.worldLightsCount}/4",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                )
                Text(
                    "Backend: ${hardwareProfile.graphicsBackend} • Shadow: ${if (hardwareProfile.shadowMapSize > 0) "${hardwareProfile.shadowMapSize}²" else "OFF"} • Frame: ${"%.1f".format(hardwareProfile.avgFrameTimeMs)} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = DiamondCyan,
                )
                Text(
                    "Rec: ${hardwareProfile.recommendedQuality.name} • GPU: ${hardwareProfile.glRenderer}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun CameraSettingsSection(settings: GameSettings, lang: AppLanguage, onUpdate: (GameSettings) -> Unit) {
    SettingCard(accent = DiamondCyan) {
        Text(Strings.settingsCatCamera(lang), style = MaterialTheme.typography.titleMedium, color = DiamondCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CameraMode.entries.forEach { cm ->
                FilterChip(
                    selected = settings.cameraMode == cm,
                    onClick = { onUpdate(settings.copy(cameraMode = cm)) },
                    label = { Text(if (cm == CameraMode.FIRST_PERSON) Strings.firstPerson(lang) else Strings.thirdPerson(lang)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DiamondCyan,
                        selectedLabelColor = ObsidianDeep,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
        }
        ToggleRow(Strings.cinematicCamera(lang), settings.cinematicCamera) {
            onUpdate(settings.copy(cinematicCamera = it))
        }
        ToggleRow(Strings.worldIntroCinematic(lang), settings.worldIntroCinematic) {
            onUpdate(settings.copy(worldIntroCinematic = it))
        }
    }
}

@Composable
private fun AudioSettingsSection(settings: GameSettings, lang: AppLanguage, onUpdate: (GameSettings) -> Unit) {
    SettingCard(accent = AmberGold) {
        Text(Strings.audio(lang), style = MaterialTheme.typography.titleMedium, color = AmberGold)
        ToggleRow(Strings.soundFx(lang), settings.soundEnabled) {
            onUpdate(settings.copy(soundEnabled = it))
        }
        SliderRow(
            label = "${Strings.soundFx(lang)}: ${(settings.soundVolume * 100).toInt()}%",
            value = settings.soundVolume,
            range = 0f..1f,
            onChange = { onUpdate(settings.copy(soundVolume = it)) },
        )
        ToggleRow(Strings.music(lang), settings.musicEnabled) {
            onUpdate(settings.copy(musicEnabled = it))
        }
        SliderRow(
            label = "${Strings.music(lang)}: ${(settings.musicVolume * 100).toInt()}%",
            value = settings.musicVolume,
            range = 0f..1f,
            onChange = { onUpdate(settings.copy(musicVolume = it)) },
        )
    }
}

@Composable
private fun ControlsSettingsSection(
    settings: GameSettings,
    lang: AppLanguage,
    onUpdate: (GameSettings) -> Unit,
    onOpenControlsEditor: () -> Unit,
) {
    SettingCard(accent = DiamondCyan) {
        Text(Strings.controls(lang), style = MaterialTheme.typography.titleMedium, color = DiamondCyan)
        SliderRow(
            label = "${Strings.sensitivity(lang)}: ${(settings.sensitivity * 100).toInt()}%",
            value = settings.sensitivity,
            range = 0.08f..0.55f,
            onChange = { onUpdate(settings.copy(sensitivity = it)) },
        )
        ToggleRow(Strings.invertY(lang), settings.invertY) {
            onUpdate(settings.copy(invertY = it))
        }
        ToggleRow(Strings.vibration(lang), settings.vibrationEnabled) {
            onUpdate(settings.copy(vibrationEnabled = it))
        }
        OutlinedButton(
            onClick = onOpenControlsEditor,
            border = BorderStroke(1.dp, DiamondCyan),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_controls_editor_btn"),
        ) {
            Text(Strings.customizeControls(lang), color = DiamondCyan, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SystemSettingsSection(
    settings: GameSettings,
    hardwareProfile: HardwareProfileUi,
    lang: AppLanguage,
    onUpdate: (GameSettings) -> Unit,
) {
    SettingCard(accent = EmeraldPrimary) {
        Text(Strings.language(lang), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppLanguage.entries.forEach { l ->
                FilterChip(
                    selected = settings.language == l,
                    onClick = { onUpdate(settings.copy(language = l)) },
                    label = { Text(l.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPrimary,
                        selectedLabelColor = ObsidianDeep,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("CPU: ${hardwareProfile.cpuCores} cores • RAM: ${hardwareProfile.totalRamMb} MB • Pressure: ${hardwareProfile.memoryPressurePercent}%", style = MaterialTheme.typography.labelSmall, color = DiamondCyan)
        Text("${hardwareProfile.screenWidth}×${hardwareProfile.screenHeight} @ ${hardwareProfile.refreshRateHz.toInt()}Hz • Active World Lights: ${hardwareProfile.worldLightsCount}/4", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text("Renderer: ${hardwareProfile.glRenderer} (${hardwareProfile.graphicsBackend})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun SettingCard(accent: Color = SlateBorder, content: @Composable () -> Unit) {
    RoyoGlassPanel(
        cornerRadius = 14.dp,
        accentBorder = accent.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary, checkedThumbColor = ObsidianDeep),
        )
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = DiamondCyan, activeTrackColor = EmeraldPrimary),
        )
    }
}

@Composable
fun AboutScreen(language: AppLanguage, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text(Strings.aboutTitle(language), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            }
            Spacer(Modifier.height(14.dp))
            RoyoGlassPanel(
                cornerRadius = 16.dp,
                accentBorder = EmeraldPrimary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "ROYO CRAFT ™ • v4.0.0",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize),
                        color = EmeraldPrimary,
                    )
                    Text(Strings.aboutBody(language), style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    language: AppLanguage,
    onResume: () -> Unit,
    onSave: () -> Unit,
    onReloadSave: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onResume)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        RoyoGlassPanel(
            cornerRadius = 18.dp,
            accentBorder = DiamondCyan.copy(alpha = 0.55f),
            fillAlpha = 0.94f,
            modifier = Modifier.widthIn(min = 320.dp, max = 420.dp).padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(Strings.paused(language), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_btn"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.resume(language), fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onSave,
                        border = BorderStroke(1.dp, DiamondCyan),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_save_btn"),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = DiamondCyan)
                        Spacer(Modifier.width(4.dp))
                        Text(Strings.saveGame(language), color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onReloadSave,
                        border = BorderStroke(1.dp, AmberGold),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_reload_btn"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(4.dp))
                        Text(Strings.loadLastSave(language), color = TextPrimary)
                    }
                }
                OutlinedButton(
                    onClick = onSettings,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_btn"),
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = TextSecondary)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.settings(language), color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_btn"),
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = TerracottaRed)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.mainMenu(language), color = TerracottaRed)
                }
            }
        }
    }
}

@Composable
fun DeathOverlay(
    language: AppLanguage,
    mode: GameMode,
    onRespawn: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TerracottaRed.copy(alpha = 0.42f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        RoyoGlassPanel(
            cornerRadius = 18.dp,
            accentBorder = TerracottaRed,
            fillAlpha = 0.94f,
            modifier = Modifier.widthIn(min = 320.dp, max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(Strings.youDied(language), style = MaterialTheme.typography.headlineLarge, color = TerracottaRed)
                if (mode == GameMode.HARDCORE) {
                    Text(Strings.hardcoreDead(language), style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                } else {
                    Button(
                        onClick = onRespawn,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("death_respawn_btn"),
                    ) {
                        Text(Strings.respawn(language), fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("death_menu_btn"),
                ) {
                    Text(Strings.mainMenu(language), color = TextPrimary)
                }
            }
        }
    }
}
