package com.example.minicraft.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.Strings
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
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "titleScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        ObsidianDeep.copy(alpha = 0.72f),
                        ObsidianDeep.copy(alpha = 0.25f),
                        Color.Transparent,
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        // Top-right corner language toggle & version badge
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = OverlayGlass,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text("v2.0.0", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(24.dp),
                color = OverlayGlass,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.testTag("title_lang_toggle"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Default.Language, contentDescription = Strings.language(language), tint = DiamondCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "EN" else "عربي",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }
        }

        // Main Title & Clear Phase 2 Section Menu anchored so live 3D voxel showcase fills right half
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = "ROYO CRAFT ™",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = (42 * scale).sp,
                    shadow = Shadow(
                        color = ObsidianDeep.copy(alpha = 0.92f),
                        offset = Offset(4f, 6f),
                        blurRadius = 10f,
                    ),
                ),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = if (language == AppLanguage.AR)
                    "لعب فردي • جماعي محلي LAN • معابد وزعماء • رسومات ذكية"
                else
                    "Single Player • Offline LAN • Bosses & Structures • Smart FPS",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Spacer(Modifier.height(4.dp))

            // Primary row: Single Player + Multiplayer
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSinglePlayer,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(50.dp)
                        .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = EmeraldPrimary, spotColor = EmeraldPrimary)
                        .testTag("title_play_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.singlePlayer(language), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onMultiplayer,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = ObsidianDeep),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("title_multiplayer_button"),
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.multiplayer(language), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Secondary row: Worlds + Achievements
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile(
                    label = Strings.worlds(language),
                    icon = Icons.Default.Public,
                    tint = DiamondCyan,
                    tag = "title_worlds_button",
                    onClick = onWorlds,
                    modifier = Modifier.weight(1f),
                )
                MenuTile(
                    label = Strings.achievements(language),
                    icon = Icons.Default.EmojiEvents,
                    tint = AmberGold,
                    tag = "title_achievements_button",
                    onClick = onAchievements,
                    modifier = Modifier.weight(1f),
                )
            }

            // Locked Future Features row: Cloud Gaming [SOON] + Updates [SOON]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile(
                    label = Strings.cloudGaming(language),
                    icon = Icons.Default.Cloud,
                    tint = AmberGold,
                    lockedBadge = Strings.lockedBadge(language),
                    tag = "title_cloud_button",
                    onClick = onCloudGaming,
                    modifier = Modifier.weight(1f),
                )
                MenuTile(
                    label = Strings.updates(language),
                    icon = Icons.Default.SystemUpdate,
                    tint = AmberGold,
                    lockedBadge = Strings.lockedBadge(language),
                    tag = "title_updates_button",
                    onClick = onUpdates,
                    modifier = Modifier.weight(1f),
                )
            }

            // Utility row: Settings + About
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile(
                    label = Strings.settings(language),
                    icon = Icons.Default.Settings,
                    tint = TextPrimary,
                    tag = "title_settings_button",
                    onClick = onSettings,
                    modifier = Modifier.weight(1f),
                )
                MenuTile(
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

@Composable
private fun MenuTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lockedBadge: String? = null,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (lockedBadge != null) AmberGold.copy(alpha = 0.55f) else SlateBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = OverlayGlass, contentColor = TextPrimary),
        modifier = modifier.height(48.dp).testTag(tag),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (lockedBadge != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.Lock, contentDescription = lockedBadge, tint = AmberGold, modifier = Modifier.size(13.dp))
        }
    }
}
