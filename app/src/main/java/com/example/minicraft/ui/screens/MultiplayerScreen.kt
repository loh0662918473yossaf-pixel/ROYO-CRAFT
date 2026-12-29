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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.MultiplayerUiState
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.RoyoGlassPanel
import com.example.minicraft.ui.components.RoyoStatusPulse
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
fun MultiplayerScreen(
    language: AppLanguage,
    initialPlayerName: String,
    mpState: MultiplayerUiState,
    onBack: () -> Unit,
    onPlayLocal: () -> Unit,
    onCreateRoom: (playerName: String) -> Unit,
    onJoinRoom: (hostAddress: String, playerName: String) -> Unit,
    onDisconnect: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var playerName by remember(initialPlayerName) { mutableStateOf(initialPlayerName.ifBlank { "Player" }) }
    var hostInput by remember { mutableStateOf(mpState.hostAddress.ifBlank { "192.168.43.1:27845" }) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mp_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = DiamondCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.multiplayer(language), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }

                Surface(
                    color = if (mpState.isConnected) EmeraldPrimary.copy(alpha = 0.22f) else SlateCard,
                    border = BorderStroke(1.dp, if (mpState.isConnected) EmeraldPrimary else SlateBorder),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        RoyoStatusPulse(active = mpState.isConnected || mpState.isHosting)
                        Text(
                            text = if (mpState.isHosting) "HOST • ${mpState.localIp}:${mpState.port}"
                            else if (mpState.isConnected) "ONLINE • ${mpState.connectedPlayers.size + 1}"
                            else "LAN / HOTSPOT",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (mpState.isConnected) EmeraldPrimary else DiamondCyan,
                        )
                    }
                }
            }

            // Honest Wi-Fi Hotspot / Offline notice
            Surface(
                color = AmberGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = Strings.mpNotice(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            // Two-column landscape layout
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Left column: Controls & Join form
                RoyoGlassPanel(
                    accentBorder = EmeraldPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1.1f).fillMaxSize(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { playerName = it.take(18) },
                            label = { Text(Strings.playerName(language)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = SlateBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("mp_player_name_input"),
                        )

                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it.take(32) },
                            label = { Text(Strings.mpHostAddress(language)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DiamondCyan,
                                unfocusedBorderColor = SlateBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("mp_host_input"),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onCreateRoom(playerName) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("mp_create_room_btn"),
                            ) {
                                Icon(Icons.Default.Lan, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(Strings.mpCreateRoom(language), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { onJoinRoom(hostInput, playerName) },
                                colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = ObsidianDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("mp_connect_btn"),
                            ) {
                                Text(Strings.mpConnect(language), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onPlayLocal,
                                border = BorderStroke(1.dp, SlateBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("mp_play_local_btn"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(Strings.mpPlayLocal(language), color = TextPrimary, maxLines = 1)
                            }
                            if (mpState.isConnected || mpState.isHosting || mpState.isConnecting) {
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    border = BorderStroke(1.dp, TerracottaRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("mp_disconnect_btn"),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = TerracottaRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(Strings.mpDisconnect(language), color = TerracottaRed, maxLines = 1)
                                }
                            }
                        }

                        // Status & traffic info
                        if (mpState.statusMessage.isNotBlank() || mpState.lastError != null) {
                            Text(
                                text = mpState.lastError ?: mpState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (mpState.lastError != null) TerracottaRed else EmeraldPrimary,
                            )
                        }
                        if (mpState.bytesSent > 0 || mpState.bytesReceived > 0) {
                            Text(
                                text = "TX: ${mpState.bytesSent} B  •  RX: ${mpState.bytesReceived} B  •  Token: ${mpState.sessionToken.ifBlank { "client" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                // Right column: Discovered LAN Rooms & Connected Players
                RoyoGlassPanel(
                    accentBorder = DiamondCyan.copy(alpha = 0.45f),
                    modifier = Modifier.weight(0.95f).fillMaxSize(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(Strings.mpNearbyHosts(language), style = MaterialTheme.typography.titleSmall, color = DiamondCyan)
                        if (mpState.discoveredHosts.isEmpty()) {
                            Text(
                                text = if (language == AppLanguage.AR) "جارٍ البحث عبر UDP عن غرف محلية..." else "Scanning local Wi-Fi/Hotspot via UDP...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(mpState.discoveredHosts) { host ->
                                    Surface(
                                        onClick = {
                                            hostInput = "${host.hostIp}:${host.port}"
                                            onJoinRoom(hostInput, playerName)
                                        },
                                        color = ObsidianDeep.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("mp_host_${host.hostIp}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column {
                                                Text("${host.worldName} (${host.name})", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                                Text("${host.hostIp}:${host.port} • ${host.playerCount}p", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                            Text(Strings.mpJoinRoom(language), style = MaterialTheme.typography.labelSmall, color = DiamondCyan)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                "${Strings.mpPlayersList(language)} (${mpState.connectedPlayers.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldPrimary,
                            )
                        }
                        if (mpState.connectedPlayers.isEmpty()) {
                            Text(
                                text = if (language == AppLanguage.AR) "لا يوجد لاعبون متصلون حالياً." else "No remote players connected yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        } else {
                            mpState.connectedPlayers.forEach { p ->
                                Text(
                                    text = "• ${p.name} ${if (p.isHost) "(HOST)" else ""} — ${p.x.toInt()},${p.y.toInt()},${p.z.toInt()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
