package com.example.minicraft.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.ClassicPixelColors
import com.example.minicraft.ui.components.PixelBevelButton
import com.example.minicraft.ui.components.PixelMenuButton
import com.example.minicraft.ui.components.PixelStackText
import com.example.minicraft.ui.components.PixelTitleText
import com.example.minicraft.ui.components.RoyoStaggeredReveal
import com.example.minicraft.ui.components.pixelBevelRaised

/**
 * Classic Minecraft-styled beveled title menu anchored cleanly on the left over the live 3D showcase.
 */
@Composable
fun TitleScreen(
    language: AppLanguage,
    onSinglePlayer: () -> Unit,
    onMultiplayer: () -> Unit,
    onWorlds: () -> Unit,
    onAchievements: () -> Unit,
    onCloudGaming: () -> Unit,
    onUpdates: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xB80E1012),
                        Color(0x4A0E1012),
                        Color.Transparent,
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top-right classic version badge + language button
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .pixelBevelRaised(fill = Color(0xFF424242), bevel = 2.dp, border = 1.5.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                PixelStackText(text = "v8.0.0", color = ClassicPixelColors.GreenOrb, fontSize = 11.sp)
            }
            PixelBevelButton(
                fill = ClassicPixelColors.StoneBtn,
                onClick = onToggleLanguage,
                modifier = Modifier.height(48.dp).testTag("title_lang_toggle"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = Strings.language(language),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    PixelStackText(
                        text = if (language == AppLanguage.AR) "EN" else "عربي",
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        // Left-anchored classic Minecraft beveled menu leaving live 3D rotating world clear
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 430.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoyoStaggeredReveal(delayMillis = 0) {
                Column(
                    modifier = Modifier
                        .pixelBevelRaised(fill = Color(0xE03A3A3A), bevel = 3.dp, border = 2.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PixelTitleText(
                        text = "ROYO CRAFT ™",
                        color = Color(0xFFF3F3F3),
                        shadowColor = Color(0xFF1A1A1A),
                        fontSize = 26.sp,
                    )
                    PixelStackText(
                        text = if (language == AppLanguage.AR)
                            "نسخة البستان والقلعة • GLES 3.0 V8"
                        else
                            "Classic Voxel Edition • GLES 3.0 V8",
                        color = ClassicPixelColors.GoldText,
                        fontSize = 11.sp,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            RoyoStaggeredReveal(delayMillis = 60) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelMenuButton(
                        text = Strings.singlePlayer(language),
                        icon = Icons.Default.PlayArrow,
                        fill = ClassicPixelColors.GreenActive,
                        onClick = onSinglePlayer,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1.1f).testTag("title_play_button"),
                    )
                    PixelMenuButton(
                        text = Strings.multiplayer(language),
                        icon = Icons.Default.Wifi,
                        fill = ClassicPixelColors.CyanBtn,
                        onClick = onMultiplayer,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f).testTag("title_multiplayer_button"),
                    )
                }
            }

            RoyoStaggeredReveal(delayMillis = 120) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelMenuButton(
                        text = Strings.worlds(language),
                        icon = Icons.Default.Public,
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onWorlds,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f).testTag("title_worlds_button"),
                    )
                    PixelMenuButton(
                        text = Strings.achievements(language),
                        icon = Icons.Default.EmojiEvents,
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onAchievements,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f).testTag("title_achievements_button"),
                    )
                }
            }

            RoyoStaggeredReveal(delayMillis = 180) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelMenuButton(
                        text = Strings.cloudGaming(language),
                        icon = Icons.Default.Cloud,
                        fill = ClassicPixelColors.StoneBtnDark,
                        textColor = ClassicPixelColors.GoldText,
                        onClick = onCloudGaming,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f).testTag("title_cloud_button"),
                    )
                    PixelMenuButton(
                        text = Strings.updates(language),
                        icon = Icons.Default.SystemUpdate,
                        fill = ClassicPixelColors.StoneBtnDark,
                        textColor = ClassicPixelColors.GoldText,
                        onClick = onUpdates,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f).testTag("title_updates_button"),
                    )
                }
            }

            RoyoStaggeredReveal(delayMillis = 240) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelMenuButton(
                        text = Strings.settings(language),
                        icon = Icons.Default.Settings,
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onSettings,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f).testTag("title_settings_button"),
                    )
                    PixelMenuButton(
                        text = Strings.about(language),
                        icon = Icons.Default.Info,
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onAbout,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f).testTag("title_about_button"),
                    )
                }
            }
        }
    }
}
