package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WorldSummary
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun WorldSelectScreen(
    language: AppLanguage,
    worlds: List<WorldSummary>,
    backups: List<com.example.minicraft.core.WorldBackupInfo>,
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
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("worlds_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.worlds(language), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                }

                Button(
                    onClick = onCreateNew,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("worlds_new_btn"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(Strings.newWorld(language), style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(14.dp))

            if (worlds.isEmpty()) {
                Surface(
                    color = SlateCard.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = DiamondCyan, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(Strings.noWorldsYet(language), style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onCreateNew,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                            modifier = Modifier.height(48.dp).testTag("empty_create_world_btn"),
                        ) {
                            Text(Strings.createWorld(language), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                val sdf = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(worlds, key = { it.id }) { world ->
                        val worldBackups = backups.filter { it.worldId == world.id }
                        Surface(
                            color = SlateCard.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayWorld(world.id) }
                                .testTag("world_card_${world.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = modeColor(world.mode).copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Public, contentDescription = null, tint = modeColor(world.mode))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(world.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(modeLabel(world.mode, language), style = MaterialTheme.typography.labelSmall, color = modeColor(world.mode))
                                        Text("Seed: ${world.seed}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text(sdf.format(Date(world.lastPlayed)), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { backupWorldId = world.id },
                                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp).testTag("backups_btn_${world.id}"),
                                ) {
                                    Text("${Strings.backups(language)} (${worldBackups.size})", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                }
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = { onDeleteWorld(world.id) },
                                    modifier = Modifier.testTag("delete_world_${world.id}"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = Strings.deleteWorld(language), tint = TerracottaRed)
                                }
                                Button(
                                    onClick = { onPlayWorld(world.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(Strings.loadWorld(language))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Backups Management Modal Overlay
        val activeBackupWorld = worlds.firstOrNull { it.id == backupWorldId }
        if (activeBackupWorld != null) {
            val sdf = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
            val list = backups.filter { it.worldId == activeBackupWorld.id }
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianDeep.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = SlateCard,
                    border = BorderStroke(1.5.dp, AmberGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(0.84f).padding(16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${Strings.backups(language)} — ${activeBackupWorld.name}", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onCreateBackup(activeBackupWorld.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                    modifier = Modifier.height(48.dp).testTag("create_backup_btn"),
                                ) {
                                    Text(Strings.createBackup(language), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { backupWorldId = null }, modifier = Modifier.height(48.dp)) {
                                    Text(Strings.cancel(language), color = TextPrimary)
                                }
                            }
                        }

                        if (list.isEmpty()) {
                            Text(Strings.noBackupsYet(language), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(list, key = { it.id }) { bk ->
                                    Surface(color = ObsidianDeep.copy(alpha = 0.7f), border = BorderStroke(1.dp, SlateBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${bk.label} • ${sdf.format(Date(bk.timestamp))}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                                Text("SHA-256: ${bk.checksum.take(12)}… • ${bk.sizeBytes} B", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onRestoreBackup(bk.id)
                                                    backupWorldId = null
                                                },
                                                modifier = Modifier.height(48.dp).testTag("restore_bk_${bk.id}"),
                                            ) {
                                                Text(Strings.restore(language), color = DiamondCyan)
                                            }
                                            IconButton(onClick = { onDeleteBackup(bk.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = Strings.deleteWorld(language), tint = TerracottaRed)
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
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("create_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text(Strings.newWorld(language), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(Strings.worldName(language)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.weight(1.2f).testTag("world_name_input"),
                    )

                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { seedText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(12) },
                        label = { Text(Strings.seedLabel(language)) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { seedText = Random.nextLong(100000L, 9999999L).toString() }) {
                                Icon(Icons.Default.Casino, contentDescription = Strings.randomSeed(language), tint = DiamondCyan)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DiamondCyan,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.weight(1f).testTag("world_seed_input"),
                    )
                }

                Text(Strings.gameMode(language), style = MaterialTheme.typography.titleMedium, color = TextSecondary)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    GameMode.entries.forEach { m ->
                        val selected = m == mode
                        val col = modeColor(m)
                        Surface(
                            onClick = { mode = m },
                            color = if (selected) col.copy(alpha = 0.22f) else SlateCard,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) col else SlateBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("mode_${m.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(modeLabel(m, language), style = MaterialTheme.typography.titleMedium, color = col, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    when (m) {
                                        GameMode.SURVIVAL -> Strings.survivalDesc(language)
                                        GameMode.CREATIVE -> Strings.creativeDesc(language)
                                        GameMode.HARDCORE -> Strings.hardcoreDesc(language)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Text(Strings.cancel(language), color = TextPrimary)
                }
                Button(
                    onClick = {
                        val seed = seedText.toLongOrNull() ?: seedText.hashCode().toLong()
                        onCreate(name, seed, mode)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                    modifier = Modifier.weight(2f).height(52.dp).testTag("confirm_create_world_btn"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.createWorld(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun modeColor(mode: GameMode): Color = when (mode) {
    GameMode.SURVIVAL -> EmeraldPrimary
    GameMode.CREATIVE -> DiamondCyan
    GameMode.HARDCORE -> TerracottaRed
}

fun modeLabel(mode: GameMode, lang: AppLanguage): String = when (mode) {
    GameMode.SURVIVAL -> Strings.survival(lang)
    GameMode.CREATIVE -> Strings.creative(lang)
    GameMode.HARDCORE -> Strings.hardcore(lang)
}
