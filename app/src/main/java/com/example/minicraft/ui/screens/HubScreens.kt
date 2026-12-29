package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.minicraft.cloud.LockedCloudGamingGateway
import com.example.minicraft.core.AchievementUi
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameSettings
import com.example.minicraft.core.PlayerStatsUi
import com.example.minicraft.core.QuestProgressUi
import com.example.minicraft.core.Strings
import com.example.minicraft.updates.DefaultUpdateManager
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
import kotlin.math.roundToInt

/**
 * Strictly locked Cloud Gaming architecture screen. No fake connections or mock servers.
 */
@Composable
fun CloudGamingScreen(
    language: AppLanguage,
    gateway: LockedCloudGamingGateway,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val regions = remember(gateway) { gateway.listRegions() }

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
                .widthIn(max = 780.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("cloud_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.Cloud, contentDescription = null, tint = DiamondCyan)
                Spacer(Modifier.width(8.dp))
                Text(Strings.cloudGaming(language), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            Surface(
                color = AmberGold.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, AmberGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("cloud_locked_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = AmberGold, modifier = Modifier.size(32.dp))
                    Column {
                        Text(Strings.comingSoon(language), style = MaterialTheme.typography.titleMedium, color = AmberGold, fontWeight = FontWeight.Bold)
                        Text(
                            if (language == AppLanguage.AR)
                                "البنية البرمجية للعب السحابي جاهزة ومفصولة عن اللعب المحلي، لكنها مغلقة تماماً حالياً حتى يتم ربط خوادم بث حقيقية."
                            else
                                "Cloud Gaming architecture is cleanly decoupled from local play and strictly locked until live streaming servers are deployed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Disabled future server region selector
            Surface(
                color = SlateCard.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (language == AppLanguage.AR) "اختيار الخادم المستقبلي (معطّل حالياً)" else "Future Server Regions (Disabled)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        regions.forEach { region ->
                            FilterChip(
                                selected = false,
                                enabled = false,
                                onClick = {},
                                label = { Text(if (language == AppLanguage.AR) region.nameAr else region.nameEn, maxLines = 1) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            )
                        }
                    }
                }
            }

            // Architecture status cards
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ArchStatusCard(
                    title = if (language == AppLanguage.AR) "المصادقة المستقبلية" else "Auth Contract",
                    detail = gateway.currentAuth().provider,
                    modifier = Modifier.weight(1f),
                )
                ArchStatusCard(
                    title = if (language == AppLanguage.AR) "إدارة الجلسات" else "Session Manager",
                    detail = "LOCKED (${gateway.status.name})",
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cloud_disabled_connect_btn"),
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (language == AppLanguage.AR) "الاتصال السحابي غير متاح حالياً" else "Cloud Streaming Unavailable (Locked)")
            }
        }
    }
}

@Composable
private fun ArchStatusCard(title: String, detail: String, modifier: Modifier = Modifier) {
    Surface(
        color = SlateCard.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DiamondCyan)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

/**
 * Strictly locked In-Game Update System screen. Real SHA-256 verification and rollback contract exist,
 * while download & installation stay locked until signed release servers are live.
 */
@Composable
fun UpdatesScreen(
    language: AppLanguage,
    updateManager: DefaultUpdateManager,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val upcoming = updateManager.upcomingVersionInfo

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
                .widthIn(max = 780.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("updates_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = EmeraldPrimary)
                Spacer(Modifier.width(8.dp))
                Text(Strings.updates(language), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            Surface(
                color = SlateCard,
                border = BorderStroke(1.2.dp, AmberGold.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("updates_locked_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ROYO CRAFT ™ v${updateManager.currentVersionName}", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        Surface(color = AmberGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                            Text(Strings.lockedBadge(language), style = MaterialTheme.typography.labelSmall, color = AmberGold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Text(
                        if (language == AppLanguage.AR)
                            "التحديثات المستقبلية المخططة: ${upcoming.versionName} • التحقق من التوقيع وSHA-256 والاسترجاع (Rollback v${updateManager.rollbackVersionName}) مدمج."
                        else
                            "Planned upcoming build: ${upcoming.versionName} • SHA-256 verification, signature hook & rollback (v${updateManager.rollbackVersionName}) ready.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("updates_download_disabled_btn"),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (language == AppLanguage.AR) "التحميل معطّل (قيد التطوير)" else "Download Locked")
                        }
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(if (language == AppLanguage.AR) "التثبيت معطّل" else "Install Locked")
                        }
                    }
                }
            }

            // Changelog history
            updateManager.changelog.forEach { entry ->
                Surface(
                    color = SlateCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "v${entry.version} — ${if (language == AppLanguage.AR) entry.titleAr else entry.titleEn}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(entry.dateLabel, style = MaterialTheme.typography.labelSmall, color = DiamondCyan)
                        }
                        val items = if (language == AppLanguage.AR) entry.itemsAr else entry.itemsEn
                        items.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsStatsScreen(
    language: AppLanguage,
    stats: PlayerStatsUi,
    quests: List<QuestProgressUi>,
    achievements: List<AchievementUi>,
    onClaimQuest: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0=Achievements, 1=Quests, 2=Stats

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().widthIn(max = 820.dp).align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ach_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                }
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberGold)
                Text(Strings.achievements(language), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text(Strings.achievements(language)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AmberGold, selectedLabelColor = ObsidianDeep),
                    modifier = Modifier.height(48.dp),
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text(Strings.quests(language)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldPrimary, selectedLabelColor = ObsidianDeep),
                    modifier = Modifier.height(48.dp),
                )
                FilterChip(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    label = { Text(Strings.stats(language)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DiamondCyan, selectedLabelColor = ObsidianDeep),
                    modifier = Modifier.height(48.dp),
                )
            }

            when (tab) {
                0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(achievements, key = { it.id }) { ach ->
                        Surface(
                            color = if (ach.unlocked) SlateCard else ObsidianDeep.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (ach.unlocked) AmberGold else SlateBorder.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (language == AppLanguage.AR) ach.titleAr else ach.titleEn, style = MaterialTheme.typography.titleMedium, color = if (ach.unlocked) AmberGold else TextSecondary, fontWeight = FontWeight.Bold)
                                    Text(if (language == AppLanguage.AR) ach.descAr else ach.descEn, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Text(if (ach.unlocked) Strings.unlocked(language) else Strings.locked(language), style = MaterialTheme.typography.labelMedium, color = if (ach.unlocked) EmeraldPrimary else TextSecondary)
                            }
                        }
                    }
                }

                1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(quests, key = { it.id }) { q ->
                        Surface(
                            color = SlateCard,
                            border = BorderStroke(1.dp, if (q.completed && !q.claimed) EmeraldPrimary else SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(if (language == AppLanguage.AR) q.titleAr else q.titleEn, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    LinearProgressIndicator(
                                        progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                        color = if (q.completed) EmeraldPrimary else DiamondCyan,
                                        trackColor = ObsidianDeep,
                                        modifier = Modifier.fillMaxWidth().height(6.dp),
                                    )
                                    Text(
                                        "${q.progress}/${q.target} • +${q.rewardCount} ${q.rewardItem.localizedName(language)} (+${q.rewardXp} XP)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                                Button(
                                    onClick = { onClaimQuest(q.id) },
                                    enabled = q.completed && !q.claimed,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                    modifier = Modifier.height(48.dp).testTag("claim_${q.id}"),
                                ) {
                                    Text(if (q.claimed) Strings.claimed(language) else Strings.claimReward(language))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val rows = listOf(
                        (if (language == AppLanguage.AR) "مكعبات مكسورة" else "Blocks Mined") to stats.blocksMined.toString(),
                        (if (language == AppLanguage.AR) "مكعبات موضوعة" else "Blocks Placed") to stats.blocksPlaced.toString(),
                        (if (language == AppLanguage.AR) "عناصر مصنوعة" else "Items Crafted") to stats.itemsCrafted.toString(),
                        (if (language == AppLanguage.AR) "كائنات مهزومة" else "Creatures Defeated") to stats.creaturesDefeated.toString(),
                        (if (language == AppLanguage.AR) "زعماء مهزومون" else "Bosses Defeated") to stats.bossesDefeated.toString(),
                        (if (language == AppLanguage.AR) "محاصيل محصودة" else "Crops Harvested") to stats.cropsHarvested.toString(),
                        (if (language == AppLanguage.AR) "أسماك مصطادة" else "Fish Caught") to stats.fishCaught.toString(),
                        (if (language == AppLanguage.AR) "كنوز مفتوحة" else "Treasures Found") to stats.treasuresFound.toString(),
                        (if (language == AppLanguage.AR) "صفقات تجارية" else "Trades Completed") to stats.tradesCompleted.toString(),
                        (if (language == AppLanguage.AR) "تطويرات مطبقة" else "Enchantments") to stats.enchantmentsApplied.toString(),
                        (if (language == AppLanguage.AR) "وقت اللعب" else "Play Time") to "${stats.playTimeSeconds / 60}m ${stats.playTimeSeconds % 60}s",
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(rows) { (label, value) ->
                            Surface(color = SlateCard, border = BorderStroke(1.dp, SlateBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                                    Text(value, style = MaterialTheme.typography.titleMedium, color = DiamondCyan, fontWeight = FontWeight.Bold)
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
fun ControlsEditorScreen(
    settings: GameSettings,
    onSave: (GameSettings) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val lang = settings.language
    var scale by remember { mutableFloatStateOf(settings.buttonScale) }
    var sens by remember { mutableFloatStateOf(settings.sensitivity) }
    var vib by remember { mutableStateOf(settings.vibrationEnabled) }
    var jx by remember { mutableFloatStateOf(settings.joystickOffsetX) }
    var jy by remember { mutableFloatStateOf(settings.joystickOffsetY) }
    var ax by remember { mutableFloatStateOf(settings.actionOffsetX) }
    var ay by remember { mutableFloatStateOf(settings.actionOffsetY) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 820.dp).align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ctrl_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(lang), tint = TextPrimary)
                    }
                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = DiamondCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.customizeControls(lang), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { scale = 1f; jx = 0f; jy = 0f; ax = 0f; ay = 0f; sens = 0.22f; vib = true },
                        modifier = Modifier.height(48.dp).testTag("ctrl_reset_btn"),
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(4.dp))
                        Text(Strings.reset(lang), color = TextPrimary)
                    }
                    Button(
                        onClick = {
                            onSave(settings.copy(
                                buttonScale = scale,
                                sensitivity = sens,
                                vibrationEnabled = vib,
                                joystickOffsetX = jx,
                                joystickOffsetY = jy,
                                actionOffsetX = ax,
                                actionOffsetY = ay,
                            ))
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                        modifier = Modifier.height(48.dp).testTag("ctrl_save_btn"),
                    ) {
                        Text(Strings.save(lang), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live interactive preview box
            Surface(
                color = ObsidianDeep.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Surface(
                        color = DiamondCyan.copy(alpha = 0.35f),
                        border = BorderStroke(2.dp, DiamondCyan),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset { IntOffset(jx.roundToInt() / 2, jy.roundToInt() / 2) }
                            .size((70 * scale).dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("JOY", style = MaterialTheme.typography.labelSmall, color = TextPrimary) }
                    }
                    Surface(
                        color = TerracottaRed.copy(alpha = 0.35f),
                        border = BorderStroke(2.dp, TerracottaRed),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset { IntOffset(ax.roundToInt() / 2, ay.roundToInt() / 2) }
                            .size((62 * scale).dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("ACT", style = MaterialTheme.typography.labelSmall, color = TextPrimary) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${Strings.buttonScale(lang)}: ${(scale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.75f..1.35f, colors = SliderDefaults.colors(thumbColor = DiamondCyan, activeTrackColor = EmeraldPrimary))
                    Text("${Strings.sensitivity(lang)}: ${(sens * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(value = sens, onValueChange = { sens = it }, valueRange = 0.08f..0.55f, colors = SliderDefaults.colors(thumbColor = DiamondCyan, activeTrackColor = EmeraldPrimary))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(Strings.vibration(lang), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = vib, onCheckedChange = { vib = it }, colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary, checkedThumbColor = ObsidianDeep))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Joystick X/Y: ${jx.toInt()} / ${jy.toInt()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(value = jx, onValueChange = { jx = it }, valueRange = -80f..80f)
                    Slider(value = jy, onValueChange = { jy = it }, valueRange = -80f..40f)
                    Text("Action X/Y: ${ax.toInt()} / ${ay.toInt()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(value = ax, onValueChange = { ax = it }, valueRange = -80f..80f)
                    Slider(value = ay, onValueChange = { ay = it }, valueRange = -80f..40f)
                }
            }
        }
    }
}
