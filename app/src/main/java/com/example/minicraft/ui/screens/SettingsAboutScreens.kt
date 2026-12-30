package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.CameraMode
import com.example.minicraft.core.CustomGraphicsConfig
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.HardwareProfileUi
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.ClassicPixelColors
import com.example.minicraft.ui.components.PixelBevelButton
import com.example.minicraft.ui.components.PixelBevelPanel
import com.example.minicraft.ui.components.PixelMenuButton
import com.example.minicraft.ui.components.PixelOptionChip
import com.example.minicraft.ui.components.PixelSliderRow
import com.example.minicraft.ui.components.PixelStackText
import com.example.minicraft.ui.components.PixelTitleText
import com.example.minicraft.ui.components.PixelToggleRow
import com.example.minicraft.ui.components.pixelBevelRaised
import com.example.minicraft.ui.components.pixelBevelRecessed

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
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding()
            .padding(14.dp)
    ) {
        PixelBevelPanel(
            contentPadding = 12.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.Center),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Classic Top Header Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PixelBevelButton(
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("settings_back_btn"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = Strings.back(lang),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    PixelTitleText(
                        text = Strings.settings(lang),
                        color = ClassicPixelColors.TextDark,
                        shadowColor = Color.White.copy(alpha = 0.65f),
                        fontSize = 20.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .pixelBevelRecessed(fill = Color(0xFF2B2B2B), bevel = 1.5.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        PixelStackText(
                            text = if (hardwareProfile.graphicsBackend.contains("3.0")) "GLES 3.0 V8" else "GLES 2.0",
                            color = ClassicPixelColors.GreenOrb,
                            fontSize = 11.sp,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Classic Stone Category Side Rail
                    Column(
                        modifier = Modifier
                            .width(184.dp)
                            .fillMaxHeight()
                            .pixelBevelRecessed(fill = Color(0xFF6B6B6B), bevel = 2.dp)
                            .padding(6.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CategoryRailItem(Strings.settingsCatGraphics(lang), Icons.Default.AutoAwesome, selectedCat == 0, "settings_cat_graphics") { selectedCat = 0 }
                        CategoryRailItem(Strings.settingsCatCamera(lang), Icons.Default.Videocam, selectedCat == 1, "settings_cat_camera") { selectedCat = 1 }
                        CategoryRailItem(Strings.settingsCatAudio(lang), Icons.Default.VolumeUp, selectedCat == 2, "settings_cat_audio") { selectedCat = 2 }
                        CategoryRailItem(Strings.settingsCatControls(lang), Icons.Default.Gamepad, selectedCat == 3, "settings_cat_controls") { selectedCat = 3 }
                        CategoryRailItem(Strings.settingsCatSystem(lang), Icons.Default.Language, selectedCat == 4, "settings_cat_system") { selectedCat = 4 }
                    }

                    // Recessed Options Body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pixelBevelRecessed(fill = Color(0xFF8B8B8B), bevel = 2.dp)
                            .padding(10.dp),
                    ) {
                        AnimatedContent(
                            targetState = selectedCat,
                            transitionSpec = {
                                fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(100, easing = FastOutSlowInEasing))
                            },
                            label = "settingsCategoryTransition",
                        ) { cat ->
                            Column(
                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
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
}

@Composable
private fun CategoryRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val fill = if (selected) ClassicPixelColors.GreenActive else ClassicPixelColors.StoneBtn
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pixelBevelRaised(fill = fill, bevel = 2.dp, border = 1.5.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFEBEBEB),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    val onLbl = if (lang == AppLanguage.AR) "تفعيل" else "ON"
    val offLbl = if (lang == AppLanguage.AR) "إيقاف" else "OFF"

    ClassicOptionGroup(title = Strings.graphics(lang)) {
        PixelToggleRow(
            label = Strings.autoGraphics(lang),
            checked = settings.autoGraphics,
            onLabel = onLbl,
            offLabel = offLbl,
            onChange = { onUpdate(settings.copy(autoGraphics = it)) },
        )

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
                val isSelected = (if (settings.autoGraphics && settings.graphicsQuality != GraphicsQuality.CUSTOM) effectiveQuality else settings.graphicsQuality) == q
                PixelOptionChip(
                    label = lbl,
                    selected = isSelected,
                    selectedColor = if (q == GraphicsQuality.CUSTOM) Color(0xFFB8860B) else ClassicPixelColors.GreenActive,
                    modifier = Modifier.testTag("gfx_chip_${q.name.lowercase()}"),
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
                )
            }
        }

        if (settings.graphicsQuality == GraphicsQuality.CUSTOM) {
            val cg = settings.customGraphics
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pixelBevelRecessed(fill = Color(0xFF5E5E5E), bevel = 2.dp)
                    .padding(8.dp)
                    .testTag("custom_gfx_panel"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PixelSliderRow("${Strings.shadowQuality(lang)}: ${cg.shadowLevel}/3", cg.shadowLevel.toFloat(), 0f..3f, steps = 2) {
                    onUpdate(settings.copy(customGraphics = cg.copy(shadowLevel = it.toInt())))
                }
                PixelSliderRow("${Strings.textureDetail(lang)}: ${cg.textureDetail}/2", cg.textureDetail.toFloat(), 0f..2f, steps = 1) {
                    onUpdate(settings.copy(customGraphics = cg.copy(textureDetail = it.toInt())))
                }
                PixelSliderRow("${Strings.lightingQuality(lang)}: ${cg.lightingLevel}/3", cg.lightingLevel.toFloat(), 0f..3f, steps = 2) {
                    onUpdate(settings.copy(customGraphics = cg.copy(lightingLevel = it.toInt())))
                }
                PixelSliderRow("${Strings.waterQuality(lang)}: ${cg.waterQuality}/3", cg.waterQuality.toFloat(), 0f..3f, steps = 2) {
                    onUpdate(settings.copy(customGraphics = cg.copy(waterQuality = it.toInt())))
                }
                PixelSliderRow("${Strings.vegetationDensity(lang)}: ${cg.vegetationDensity}/3", cg.vegetationDensity.toFloat(), 0f..3f, steps = 2) {
                    onUpdate(settings.copy(customGraphics = cg.copy(vegetationDensity = it.toInt())))
                }
                PixelSliderRow("${Strings.entityDensity(lang)}: ${cg.entityDensity}/2", cg.entityDensity.toFloat(), 0f..2f, steps = 1) {
                    onUpdate(settings.copy(customGraphics = cg.copy(entityDensity = it.toInt())))
                }
                PixelToggleRow(Strings.bloomEffect(lang), cg.enableBloom, { onUpdate(settings.copy(customGraphics = cg.copy(enableBloom = it))) }, onLabel = onLbl, offLabel = offLbl)
                PixelToggleRow(Strings.dofEffect(lang), cg.enableDof, { onUpdate(settings.copy(customGraphics = cg.copy(enableDof = it))) }, onLabel = onLbl, offLabel = offLbl)
                PixelToggleRow(Strings.motionEffects(lang), cg.enableMotionEffects, { onUpdate(settings.copy(customGraphics = cg.copy(enableMotionEffects = it))) }, onLabel = onLbl, offLabel = offLbl)
                PixelToggleRow(Strings.antiAliasing(lang), cg.antiAliasing, { onUpdate(settings.copy(customGraphics = cg.copy(antiAliasing = it))) }, onLabel = onLbl, offLabel = offLbl)
                PixelToggleRow(Strings.dynamicRes(lang), cg.dynamicResolution, { onUpdate(settings.copy(customGraphics = cg.copy(dynamicResolution = it))) }, onLabel = onLbl, offLabel = offLbl)
            }
        }

        PixelSliderRow(
            label = "${Strings.renderDistance(lang)}: ${if (settings.graphicsQuality == GraphicsQuality.CUSTOM) settings.customGraphics.renderDistance else settings.renderDistance}",
            value = (if (settings.graphicsQuality == GraphicsQuality.CUSTOM) settings.customGraphics.renderDistance else settings.renderDistance).toFloat(),
            range = 2f..5f,
            steps = 2,
            onChange = {
                val d = it.toInt()
                onUpdate(settings.copy(autoGraphics = false, renderDistance = d, customGraphics = settings.customGraphics.copy(renderDistance = d)))
            },
        )
        PixelToggleRow(Strings.showFps(lang), settings.showFps, { onUpdate(settings.copy(showFps = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelToggleRow(Strings.showMinimap(lang), settings.showMinimap, { onUpdate(settings.copy(showMinimap = it)) }, onLabel = onLbl, offLabel = offLbl)

        // Classic Dark F3-Style Telemetry Console Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pixelBevelRecessed(fill = Color(0xFF1A1A1A), bevel = 2.dp)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                "ENGINE: ${hardwareProfile.graphicsBackend}",
                color = ClassicPixelColors.GreenOrb,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                "DRAW: ${hardwareProfile.drawCalls}  VBO: ${hardwareProfile.vboChunks} (${hardwareProfile.visibleChunks} vis)  TRIS: ${hardwareProfile.totalTriangles}",
                color = Color(0xFFE0E0E0),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                "SHADOW: ${if (hardwareProfile.shadowMapSize > 0) "${hardwareProfile.shadowMapSize}px Poisson-12" else "OFF"}  LIGHTS: ${hardwareProfile.worldLightsCount}/4  FRAME: ${"%.1f".format(hardwareProfile.avgFrameTimeMs)}ms",
                color = Color(0xFF7BE8FF),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                "REC: ${hardwareProfile.recommendedQuality.name}  GPU: ${hardwareProfile.glRenderer}",
                color = ClassicPixelColors.GoldText,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun CameraSettingsSection(settings: GameSettings, lang: AppLanguage, onUpdate: (GameSettings) -> Unit) {
    val onLbl = if (lang == AppLanguage.AR) "تفعيل" else "ON"
    val offLbl = if (lang == AppLanguage.AR) "إيقاف" else "OFF"
    ClassicOptionGroup(title = Strings.settingsCatCamera(lang)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CameraMode.entries.forEach { cm ->
                PixelOptionChip(
                    label = if (cm == CameraMode.FIRST_PERSON) Strings.firstPerson(lang) else Strings.thirdPerson(lang),
                    selected = settings.cameraMode == cm,
                    selectedColor = ClassicPixelColors.CyanBtn,
                    onClick = { onUpdate(settings.copy(cameraMode = cm)) },
                )
            }
        }
        PixelToggleRow(Strings.cinematicCamera(lang), settings.cinematicCamera, { onUpdate(settings.copy(cinematicCamera = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelToggleRow(Strings.worldIntroCinematic(lang), settings.worldIntroCinematic, { onUpdate(settings.copy(worldIntroCinematic = it)) }, onLabel = onLbl, offLabel = offLbl)
    }
}

@Composable
private fun AudioSettingsSection(settings: GameSettings, lang: AppLanguage, onUpdate: (GameSettings) -> Unit) {
    val onLbl = if (lang == AppLanguage.AR) "تفعيل" else "ON"
    val offLbl = if (lang == AppLanguage.AR) "إيقاف" else "OFF"
    ClassicOptionGroup(title = Strings.audio(lang)) {
        PixelToggleRow(Strings.soundFx(lang), settings.soundEnabled, { onUpdate(settings.copy(soundEnabled = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelSliderRow("${Strings.soundFx(lang)}: ${(settings.soundVolume * 100).toInt()}%", settings.soundVolume, 0f..1f) {
            onUpdate(settings.copy(soundVolume = it))
        }
        PixelToggleRow(Strings.music(lang), settings.musicEnabled, { onUpdate(settings.copy(musicEnabled = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelSliderRow("${Strings.music(lang)}: ${(settings.musicVolume * 100).toInt()}%", settings.musicVolume, 0f..1f) {
            onUpdate(settings.copy(musicVolume = it))
        }
    }
}

@Composable
private fun ControlsSettingsSection(
    settings: GameSettings,
    lang: AppLanguage,
    onUpdate: (GameSettings) -> Unit,
    onOpenControlsEditor: () -> Unit,
) {
    val onLbl = if (lang == AppLanguage.AR) "تفعيل" else "ON"
    val offLbl = if (lang == AppLanguage.AR) "إيقاف" else "OFF"
    ClassicOptionGroup(title = Strings.controls(lang)) {
        PixelSliderRow("${Strings.sensitivity(lang)}: ${(settings.sensitivity * 100).toInt()}%", settings.sensitivity, 0.08f..0.55f) {
            onUpdate(settings.copy(sensitivity = it))
        }
        PixelToggleRow(Strings.invertY(lang), settings.invertY, { onUpdate(settings.copy(invertY = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelToggleRow(Strings.vibration(lang), settings.vibrationEnabled, { onUpdate(settings.copy(vibrationEnabled = it)) }, onLabel = onLbl, offLabel = offLbl)
        PixelMenuButton(
            text = Strings.customizeControls(lang),
            fill = ClassicPixelColors.CyanBtn,
            onClick = onOpenControlsEditor,
            modifier = Modifier.fillMaxWidth().testTag("open_controls_editor_btn"),
        )
    }
}

@Composable
private fun SystemSettingsSection(
    settings: GameSettings,
    hardwareProfile: HardwareProfileUi,
    lang: AppLanguage,
    onUpdate: (GameSettings) -> Unit,
) {
    ClassicOptionGroup(title = Strings.language(lang)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { l ->
                PixelOptionChip(
                    label = l.displayName,
                    selected = settings.language == l,
                    onClick = { onUpdate(settings.copy(language = l)) },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pixelBevelRecessed(fill = Color(0xFF1A1A1A), bevel = 2.dp)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text("CPU: ${hardwareProfile.cpuCores} cores • RAM: ${hardwareProfile.totalRamMb} MB • Pressure: ${hardwareProfile.memoryPressurePercent}%", color = Color(0xFF7BE8FF), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text("DISPLAY: ${hardwareProfile.screenWidth}×${hardwareProfile.screenHeight} @ ${hardwareProfile.refreshRateHz.toInt()}Hz", color = Color(0xFFE0E0E0), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text("RENDERER: ${hardwareProfile.glRenderer} (${hardwareProfile.graphicsBackend})", color = ClassicPixelColors.GreenOrb, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun ClassicOptionGroup(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pixelBevelRaised(fill = ClassicPixelColors.PanelFill, bevel = 2.dp, border = 1.5.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            color = ClassicPixelColors.TextDark,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
        )
        content()
    }
}

@Composable
fun AboutScreen(language: AppLanguage, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelBevelPanel(
            contentPadding = 16.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixelBevelButton(
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("about_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    PixelTitleText(
                        text = Strings.aboutTitle(language),
                        color = ClassicPixelColors.TextDark,
                        shadowColor = Color.White.copy(alpha = 0.65f),
                        fontSize = 19.sp,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = Color(0xFF1F1F1F), bevel = 2.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PixelTitleText(
                        text = "ROYO CRAFT ™ • v8.0.0",
                        color = ClassicPixelColors.GreenOrb,
                        fontSize = 20.sp,
                    )
                    Text(
                        text = Strings.aboutBody(language),
                        color = Color(0xFFECECEC),
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 20.sp,
                    )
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
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        PixelBevelPanel(
            contentPadding = 18.dp,
            modifier = Modifier.widthIn(min = 320.dp, max = 440.dp).padding(16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PixelTitleText(
                    text = Strings.paused(language),
                    color = ClassicPixelColors.TextDark,
                    shadowColor = Color.White.copy(alpha = 0.65f),
                    fontSize = 22.sp,
                )
                Spacer(Modifier.height(2.dp))
                PixelMenuButton(
                    text = Strings.resume(language),
                    icon = Icons.Default.PlayArrow,
                    fill = ClassicPixelColors.GreenActive,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().testTag("pause_resume_btn"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PixelMenuButton(
                        text = Strings.saveGame(language),
                        icon = Icons.Default.Save,
                        fill = ClassicPixelColors.CyanBtn,
                        onClick = onSave,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f).testTag("pause_save_btn"),
                    )
                    PixelMenuButton(
                        text = Strings.loadLastSave(language),
                        icon = Icons.Default.Refresh,
                        fill = Color(0xFFB3861B),
                        onClick = onReloadSave,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f).testTag("pause_reload_btn"),
                    )
                }
                PixelMenuButton(
                    text = Strings.settings(language),
                    icon = Icons.Default.Settings,
                    fill = ClassicPixelColors.StoneBtn,
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().testTag("pause_settings_btn"),
                )
                PixelMenuButton(
                    text = Strings.mainMenu(language),
                    icon = Icons.Default.Home,
                    fill = ClassicPixelColors.DangerRed,
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth().testTag("pause_menu_btn"),
                )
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
            .background(Color(0x99581010))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        PixelBevelPanel(
            contentPadding = 20.dp,
            modifier = Modifier.widthIn(min = 320.dp, max = 420.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PixelTitleText(
                    text = Strings.youDied(language),
                    color = ClassicPixelColors.DangerRed,
                    shadowColor = Color.Black,
                    fontSize = 24.sp,
                )
                if (mode == GameMode.HARDCORE) {
                    Text(
                        Strings.hardcoreDead(language),
                        color = ClassicPixelColors.TextDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    PixelMenuButton(
                        text = Strings.respawn(language),
                        fill = ClassicPixelColors.GreenActive,
                        onClick = onRespawn,
                        modifier = Modifier.fillMaxWidth().testTag("death_respawn_btn"),
                    )
                }
                PixelMenuButton(
                    text = Strings.mainMenu(language),
                    fill = ClassicPixelColors.StoneBtn,
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth().testTag("death_menu_btn"),
                )
            }
        }
    }
}
