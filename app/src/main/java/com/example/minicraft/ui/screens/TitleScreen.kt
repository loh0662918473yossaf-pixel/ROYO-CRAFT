package com.example.minicraft.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.RoyoActionCard
import com.example.minicraft.ui.components.RoyoEmblemLogo
import com.example.minicraft.ui.components.RoyoGlowButton
import com.example.minicraft.ui.components.RoyoStaggeredReveal
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OverlayGlass
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
                        ObsidianDeep.copy(alpha = 0.80f),
                        ObsidianDeep.copy(alpha = 0.34f),
                        Color.Transparent,
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        // Top-right version badge + language pill
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = OverlayGlass,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.58f)),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    "v4.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(24.dp),
                color = OverlayGlass,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.height(48.dp).testTag("title_lang_toggle"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = Strings.language(language),
                        tint = DiamondCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "EN" else "عربي",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }
        }

        // Left-anchored Dark Fantasy Glass Menu leaving live 3D showcase clear on the right
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 430.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoyoStaggeredReveal(delayMillis = 0) {
                RoyoEmblemLogo(
                    subtitle = if (language == AppLanguage.AR)
                        "عالم فوكسل مفتوح • إضاءة ديناميكية • كائنات معبرة"
                    else
                        "Open Voxel Sandbox • Dynamic Lights • Living World",
                )
            }

            Spacer(Modifier.height(6.dp))

            // Primary Hero Row: Single Player + Multiplayer
            RoyoStaggeredReveal(delayMillis = 60) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoyoGlowButton(
                        label = Strings.singlePlayer(language),
                        icon = Icons.Default.PlayArrow,
                        accent = EmeraldPrimary,
                        tag = "title_play_button",
                        onClick = onSinglePlayer,
                        modifier = Modifier.weight(1.12f),
                    )
                    RoyoGlowButton(
                        label = Strings.multiplayer(language),
                        icon = Icons.Default.Wifi,
                        accent = DiamondCyan,
                        tag = "title_multiplayer_button",
                        onClick = onMultiplayer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Secondary Row: Worlds + Achievements
            RoyoStaggeredReveal(delayMillis = 120) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoyoActionCard(
                        label = Strings.worlds(language),
                        icon = Icons.Default.Public,
                        tint = DiamondCyan,
                        tag = "title_worlds_button",
                        onClick = onWorlds,
                        modifier = Modifier.weight(1f),
                    )
                    RoyoActionCard(
                        label = Strings.achievements(language),
                        icon = Icons.Default.EmojiEvents,
                        tint = AmberGold,
                        tag = "title_achievements_button",
                        onClick = onAchievements,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Locked Future Features Row
            RoyoStaggeredReveal(delayMillis = 180) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoyoActionCard(
                        label = Strings.cloudGaming(language),
                        icon = Icons.Default.Cloud,
                        tint = AmberGold,
                        lockedBadge = Strings.lockedBadge(language),
                        tag = "title_cloud_button",
                        onClick = onCloudGaming,
                        modifier = Modifier.weight(1f),
                    )
                    RoyoActionCard(
                        label = Strings.updates(language),
                        icon = Icons.Default.SystemUpdate,
                        tint = AmberGold,
                        lockedBadge = Strings.lockedBadge(language),
                        tag = "title_updates_button",
                        onClick = onUpdates,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Utility Row: Settings + About
            RoyoStaggeredReveal(delayMillis = 240) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoyoActionCard(
                        label = Strings.settings(language),
                        icon = Icons.Default.Settings,
                        tint = TextPrimary,
                        tag = "title_settings_button",
                        onClick = onSettings,
                        modifier = Modifier.weight(1f),
                    )
                    RoyoActionCard(
                        label = Strings.about(language),
                        icon = Icons.Default.Info,
                        tint = TextSecondary,
                        tag = "title_about_button",
                        onClick = onAbout,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
