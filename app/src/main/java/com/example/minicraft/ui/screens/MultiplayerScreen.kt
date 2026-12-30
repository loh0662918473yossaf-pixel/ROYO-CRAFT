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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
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
import com.example.minicraft.core.MultiplayerUiState
import com.example.minicraft.core.Strings
import com.example.minicraft.ui.components.ClassicPixelColors
import com.example.minicraft.ui.components.PixelBevelButton
import com.example.minicraft.ui.components.PixelBevelPanel
import com.example.minicraft.ui.components.PixelMenuButton
import com.example.minicraft.ui.components.PixelStackText
import com.example.minicraft.ui.components.PixelTextField
import com.example.minicraft.ui.components.PixelTitleText
import com.example.minicraft.ui.components.RoyoStatusPulse
import com.example.minicraft.ui.components.pixelBevelRaised
import com.example.minicraft.ui.components.pixelBevelRecessed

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
            .background(ClassicPixelColors.BackdropTint)
            .safeDrawingPadding()
            .padding(14.dp),
    ) {
        PixelBevelPanel(
            contentPadding = 12.dp,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.Center),
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PixelBevelButton(
                            fill = ClassicPixelColors.StoneBtn,
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("mp_back_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(language), tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = ClassicPixelColors.TextDark)
                        PixelTitleText(
                            text = Strings.multiplayer(language),
                            color = ClassicPixelColors.TextDark,
                            shadowColor = Color.White.copy(alpha = 0.65f),
                            fontSize = 19.sp,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .pixelBevelRecessed(fill = Color(0xFF222222), bevel = 1.5.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        RoyoStatusPulse(active = mpState.isConnected || mpState.isHosting)
                        PixelStackText(
                            text = if (mpState.isHosting) "HOST • ${mpState.localIp}:${mpState.port}"
                            else if (mpState.isConnected) "ONLINE • ${mpState.connectedPlayers.size + 1}"
                            else "LAN / HOTSPOT",
                            color = if (mpState.isConnected) ClassicPixelColors.GreenOrb else Color(0xFF7BE8FF),
                            fontSize = 10.sp,
                        )
                    }
                }

                // Offline Wi-Fi notice banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = Color(0xFF3E341C), bevel = 1.5.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = Strings.mpNotice(language),
                        color = ClassicPixelColors.GoldText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Left column: Host / Join Controls
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxSize()
                            .pixelBevelRecessed(fill = Color(0xFF9F9F9F), bevel = 2.dp)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelTextField(
                            value = playerName,
                            onValueChange = { playerName = it.take(18) },
                            label = Strings.playerName(language),
                            modifier = Modifier.fillMaxWidth().testTag("mp_player_name_input"),
                        )
                        PixelTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it.take(32) },
                            label = Strings.mpHostAddress(language),
                            modifier = Modifier.fillMaxWidth().testTag("mp_host_input"),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PixelMenuButton(
                                text = Strings.mpCreateRoom(language),
                                icon = Icons.Default.Lan,
                                fill = ClassicPixelColors.GreenActive,
                                onClick = { onCreateRoom(playerName) },
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f).testTag("mp_create_room_btn"),
                            )
                            PixelMenuButton(
                                text = Strings.mpConnect(language),
                                fill = ClassicPixelColors.CyanBtn,
                                onClick = { onJoinRoom(hostInput, playerName) },
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f).testTag("mp_connect_btn"),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PixelMenuButton(
                                text = Strings.mpPlayLocal(language),
                                icon = Icons.Default.PlayArrow,
                                fill = ClassicPixelColors.StoneBtn,
                                onClick = onPlayLocal,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f).testTag("mp_play_local_btn"),
                            )
                            if (mpState.isConnected || mpState.isHosting || mpState.isConnecting) {
                                PixelMenuButton(
                                    text = Strings.mpDisconnect(language),
                                    icon = Icons.Default.Close,
                                    fill = ClassicPixelColors.DangerRed,
                                    onClick = onDisconnect,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f).testTag("mp_disconnect_btn"),
                                )
                            }
                        }

                        if (mpState.statusMessage.isNotBlank() || mpState.lastError != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pixelBevelRecessed(fill = Color(0xFF1F1F1F), bevel = 1.5.dp)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = mpState.lastError ?: mpState.statusMessage,
                                    color = if (mpState.lastError != null) Color(0xFFFF6B6B) else ClassicPixelColors.GreenOrb,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                        if (mpState.bytesSent > 0 || mpState.bytesReceived > 0) {
                            Text(
                                text = "TX: ${mpState.bytesSent} B  •  RX: ${mpState.bytesReceived} B  •  Token: ${mpState.sessionToken.ifBlank { "client" }}",
                                color = ClassicPixelColors.TextDark,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Right column: Server List & Connected Players
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxSize()
                            .pixelBevelRecessed(fill = Color(0xFF2B2B2B), bevel = 2.dp)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelStackText(text = Strings.mpNearbyHosts(language), color = Color(0xFF7BE8FF), fontSize = 12.sp)
                        if (mpState.discoveredHosts.isEmpty()) {
                            Text(
                                text = if (language == AppLanguage.AR) "جارٍ البحث عبر UDP عن غرف محلية..." else "Scanning local Wi-Fi/Hotspot via UDP...",
                                color = Color(0xFFB5B5B5),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(mpState.discoveredHosts) { host ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pixelBevelRaised(fill = Color(0xFF4A4A4A), bevel = 2.dp, border = 1.5.dp)
                                            .clickable {
                                                hostInput = "${host.hostIp}:${host.port}"
                                                onJoinRoom(hostInput, playerName)
                                            }
                                            .padding(10.dp)
                                            .testTag("mp_host_${host.hostIp}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            PixelStackText("${host.worldName} (${host.name})", color = Color.White, fontSize = 11.sp)
                                            Text("${host.hostIp}:${host.port} • ${host.playerCount}p", color = Color(0xFFD0D0D0), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        PixelStackText(Strings.mpJoinRoom(language), color = ClassicPixelColors.GreenOrb, fontSize = 10.sp)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = ClassicPixelColors.GreenOrb, modifier = Modifier.size(18.dp))
                            PixelStackText("${Strings.mpPlayersList(language)} (${mpState.connectedPlayers.size})", color = ClassicPixelColors.GreenOrb, fontSize = 11.sp)
                        }
                        if (mpState.connectedPlayers.isEmpty()) {
                            Text(
                                text = if (language == AppLanguage.AR) "لا يوجد لاعبون متصلون حالياً." else "No remote players connected yet.",
                                color = Color(0xFFB5B5B5),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        } else {
                            mpState.connectedPlayers.forEach { p ->
                                Text(
                                    text = "• ${p.name} ${if (p.isHost) "(HOST)" else ""} — ${p.x.toInt()},${p.y.toInt()},${p.z.toInt()}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
