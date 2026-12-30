package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WorldBackupInfo
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.ui.components.ClassicPixelColors
import com.example.minicraft.ui.components.PixelBevelButton
import com.example.minicraft.ui.components.PixelBevelPanel
import com.example.minicraft.ui.components.PixelMenuButton
import com.example.minicraft.ui.components.PixelStackText
import com.example.minicraft.ui.components.PixelTextField
import com.example.minicraft.ui.components.PixelTitleText
import com.example.minicraft.ui.components.WorldBiomePreviewBanner
import com.example.minicraft.ui.components.pixelBevelRaised
import com.example.minicraft.ui.components.pixelBevelRecessed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun WorldSelectScreen(
    language: AppLanguage,
    worlds: List<WorldSummary>,
    backups: List<WorldBackupInfo>,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onPlayWorld: (String) -> Unit,
    onDeleteWorld: (String) -> Unit,
    onCreateBackup: (String) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var backupWorldId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding()
            .padding(14.dp),
    ) {
        PixelBevelPanel(
            contentPadding = 12.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.Center),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PixelBevelButton(
                            fill = ClassicPixelColors.StoneBtn,
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("worlds_back_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        PixelTitleText(
                            text = Strings.worlds(language),
                            color = ClassicPixelColors.TextDark,
                            shadowColor = Color.White.copy(alpha = 0.65f),
                            fontSize = 20.sp,
                        )
                    }

                    PixelMenuButton(
                        text = Strings.newWorld(language),
                        icon = Icons.Default.Add,
                        fill = ClassicPixelColors.GreenActive,
                        onClick = onCreateNew,
                        modifier = Modifier.testTag("worlds_new_btn"),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = Color(0xFF2B2B2B), bevel = 2.dp)
                        .padding(10.dp),
                ) {
                    if (worlds.isEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = Color(0xFF7BE8FF), modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(12.dp))
                            PixelStackText(Strings.noWorldsYet(language), color = Color(0xFFD6D6D6), fontSize = 14.sp)
                            Spacer(Modifier.height(16.dp))
                            PixelMenuButton(
                                text = Strings.createWorld(language),
                                fill = ClassicPixelColors.GreenActive,
                                onClick = onCreateNew,
                                modifier = Modifier.testTag("empty_create_world_btn"),
                            )
                        }
                    } else {
                        val sdf = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(worlds, key = { it.id }) { world ->
                                val worldBackups = backups.filter { it.worldId == world.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pixelBevelRaised(fill = Color(0xFF4F4F4F), bevel = 2.dp, border = 1.5.dp)
                                        .clickable { onPlayWorld(world.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("world_card_${world.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    WorldBiomePreviewBanner(
                                        seed = world.seed,
                                        mode = world.mode,
                                        modifier = Modifier.width(78.dp).height(52.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        PixelStackText(world.name, color = Color.White, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(modeLabel(world.mode, language), color = modeColor(world.mode), fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                            Text("Seed: ${world.seed}", color = Color(0xFFD0D0D0), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            Text(sdf.format(Date(world.lastPlayed)), color = Color(0xFFB8B8B8), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                    PixelMenuButton(
                                        text = "${Strings.backups(language)} (${worldBackups.size})",
                                        fill = Color(0xFF9C7818),
                                        fontSize = 10.sp,
                                        onClick = { backupWorldId = world.id },
                                        modifier = Modifier.testTag("backups_btn_${world.id}"),
                                    )
                                    PixelBevelButton(
                                        fill = ClassicPixelColors.DangerRed,
                                        onClick = { onDeleteWorld(world.id) },
                                        modifier = Modifier.size(48.dp).testTag("delete_world_${world.id}"),
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = Strings.deleteWorld(language), tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    PixelMenuButton(
                                        text = Strings.loadWorld(language),
                                        icon = Icons.Default.PlayArrow,
                                        fill = ClassicPixelColors.GreenActive,
                                        fontSize = 11.sp,
                                        onClick = { onPlayWorld(world.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Classic Backups Management Modal Overlay
        val activeBackupWorld = worlds.firstOrNull { it.id == backupWorldId }
        if (activeBackupWorld != null) {
            val sdf = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
            val list = backups.filter { it.worldId == activeBackupWorld.id }
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xB8000000)),
                contentAlignment = Alignment.Center,
            ) {
                PixelBevelPanel(
                    contentPadding = 14.dp,
                    modifier = Modifier.fillMaxWidth(0.86f).padding(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            PixelTitleText(
                                text = "${Strings.backups(language)} — ${activeBackupWorld.name}",
                                color = ClassicPixelColors.TextDark,
                                shadowColor = Color.White.copy(alpha = 0.6f),
                                fontSize = 16.sp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PixelMenuButton(
                                    text = Strings.createBackup(language),
                                    fill = ClassicPixelColors.GreenActive,
                                    onClick = { onCreateBackup(activeBackupWorld.id) },
                                    modifier = Modifier.testTag("create_backup_btn"),
                                )
                                PixelMenuButton(
                                    text = Strings.cancel(language),
                                    fill = ClassicPixelColors.StoneBtn,
                                    onClick = { backupWorldId = null },
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pixelBevelRecessed(fill = Color(0xFF2B2B2B), bevel = 2.dp)
                                .padding(10.dp),
                        ) {
                            if (list.isEmpty()) {
                                Text(Strings.noBackupsYet(language), color = Color(0xFFC8C8C8), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            } else {
                                LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(list, key = { it.id }) { bk ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pixelBevelRaised(fill = Color(0xFF4A4A4A), bevel = 1.5.dp, border = 1.dp)
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                PixelStackText("${bk.label} • ${sdf.format(Date(bk.timestamp))}", color = Color.White, fontSize = 11.sp)
                                                Text("SHA-256: ${bk.checksum.take(12)}… • ${bk.sizeBytes} B", color = Color(0xFFD0D0D0), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            }
                                            PixelMenuButton(
                                                text = Strings.restore(language),
                                                fill = ClassicPixelColors.CyanBtn,
                                                fontSize = 10.sp,
                                                onClick = {
                                                    onRestoreBackup(bk.id)
                                                    backupWorldId = null
                                                },
                                                modifier = Modifier.testTag("restore_bk_${bk.id}"),
                                            )
                                            PixelBevelButton(
                                                fill = ClassicPixelColors.DangerRed,
                                                onClick = { onDeleteBackup(bk.id) },
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = Strings.deleteWorld(language), tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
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
fun CreateWorldScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onCreate: (name: String, seed: Long, mode: GameMode) -> Unit,
) {
    BackHandler(onBack = onBack)

    var name by remember { mutableStateOf(if (language == AppLanguage.AR) "عالم المغامرة" else "Adventure World") }
    var seedText by remember { mutableStateOf(Random.nextLong(100000L, 9999999L).toString()) }
    var mode by remember { mutableStateOf(GameMode.SURVIVAL) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelBevelPanel(
            contentPadding = 16.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixelBevelButton(
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("create_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    PixelTitleText(
                        text = Strings.newWorld(language),
                        color = ClassicPixelColors.TextDark,
                        shadowColor = Color.White.copy(alpha = 0.65f),
                        fontSize = 20.sp,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = Color(0xFF9F9F9F), bevel = 2.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        PixelTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = Strings.worldName(language),
                            modifier = Modifier.weight(1.2f).testTag("world_name_input"),
                        )
                        PixelTextField(
                            value = seedText,
                            onValueChange = { seedText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(12) },
                            label = Strings.seedLabel(language),
                            modifier = Modifier.weight(1f).testTag("world_seed_input"),
                            trailing = {
                                IconButton(
                                    onClick = { seedText = Random.nextLong(100000L, 9999999L).toString() },
                                ) {
                                    Icon(Icons.Default.Casino, contentDescription = Strings.randomSeed(language), tint = ClassicPixelColors.GoldText)
                                }
                            },
                        )
                    }

                    Text(
                        Strings.gameMode(language),
                        color = ClassicPixelColors.TextDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GameMode.entries.forEach { m ->
                            val selected = m == mode
                            val fillCol = when {
                                !selected -> ClassicPixelColors.StoneBtn
                                m == GameMode.SURVIVAL -> ClassicPixelColors.GreenActive
                                m == GameMode.CREATIVE -> ClassicPixelColors.CyanBtn
                                else -> ClassicPixelColors.DangerRed
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .pixelBevelRaised(fill = fillCol, bevel = 2.5.dp, border = 2.dp)
                                    .clickable { mode = m }
                                    .padding(12.dp)
                                    .testTag("mode_${m.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelStackText(modeLabel(m, language), color = Color.White, fontSize = 13.sp)
                                Text(
                                    when (m) {
                                        GameMode.SURVIVAL -> Strings.survivalDesc(language)
                                        GameMode.CREATIVE -> Strings.creativeDesc(language)
                                        GameMode.HARDCORE -> Strings.hardcoreDesc(language)
                                    },
                                    color = Color(0xFFEEEEEE),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    PixelMenuButton(
                        text = Strings.cancel(language),
                        fill = ClassicPixelColors.StoneBtn,
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                    )
                    PixelMenuButton(
                        text = Strings.createWorld(language),
                        icon = Icons.Default.PlayArrow,
                        fill = ClassicPixelColors.GreenActive,
                        onClick = {
                            val seed = seedText.toLongOrNull() ?: seedText.hashCode().toLong()
                            onCreate(name, seed, mode)
                        },
                        modifier = Modifier.weight(2f).testTag("confirm_create_world_btn"),
                    )
                }
            }
        }
    }
}

fun modeColor(mode: GameMode): Color = when (mode) {
    GameMode.SURVIVAL -> Color(0xFF7BFF47)
    GameMode.CREATIVE -> Color(0xFF7BE8FF)
    GameMode.HARDCORE -> Color(0xFFFF6B6B)
}

fun modeLabel(mode: GameMode, lang: AppLanguage): String = when (mode) {
    GameMode.SURVIVAL -> Strings.survival(lang)
    GameMode.CREATIVE -> Strings.creative(lang)
    GameMode.HARDCORE -> Strings.hardcore(lang)
}
