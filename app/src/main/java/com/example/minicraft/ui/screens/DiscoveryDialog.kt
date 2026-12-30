package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.Strings
import com.example.minicraft.game.GameEngine
import com.example.minicraft.ui.components.ItemIcon
import com.example.minicraft.ui.components.RoyoGlassPanel
import com.example.minicraft.world.Biome
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.ExplorationTracker
import com.example.minicraft.world.RareZoneType
import com.example.minicraft.world.ResourceCatalog
import com.example.minicraft.world.ResourceGuideEntry
import com.example.minicraft.world.ResourceRarity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * V6.0.0 In-Game Resource Discovery Guide & Fog-of-War Exploration Map.
 * Intentionally omits exact coordinates for rare resources to preserve exploration wonder.
 */
@Composable
fun DiscoveryDialog(
    state: GameHudState,
    engine: GameEngine,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val lang = state.settings.language
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Guide, 1 = Map

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.72f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("discovery_dialog"),
        contentAlignment = Alignment.Center,
    ) {
        RoyoGlassPanel(
            cornerRadius = 18.dp,
            accentBorder = DiamondCyan.copy(alpha = 0.65f),
            fillAlpha = 0.94f,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = DiamondCyan, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = Strings.discoveryTitle(lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (lang == AppLanguage.AR)
                                    "موارد: ${state.discoveredResourcesCount}/${ResourceCatalog.entries.size} • قطاعات مستكشفة: ${state.exploredChunksCount} • مناطق نادرة: ${state.discoveredRareZonesCount}/${RareZoneType.entries.size}"
                                else
                                    "Resources: ${state.discoveredResourcesCount}/${ResourceCatalog.entries.size} • Explored: ${state.exploredChunksCount} • Rare Zones: ${state.discoveredRareZonesCount}/${RareZoneType.entries.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DiamondCyan,
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).testTag("discovery_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = Strings.cancel(lang), tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Tabs: Resource Guide | Exploration Map
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text(Strings.resourceGuideTab(lang)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = ObsidianDeep,
                            selectedLeadingIconColor = ObsidianDeep,
                        ),
                        modifier = Modifier.height(48.dp).testTag("discovery_tab_guide"),
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text(Strings.explorationMapTab(lang)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DiamondCyan,
                            selectedLabelColor = ObsidianDeep,
                            selectedLeadingIconColor = ObsidianDeep,
                        ),
                        modifier = Modifier.height(48.dp).testTag("discovery_tab_map"),
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (selectedTab == 0) {
                    ResourceGuideTabContent(
                        lang = lang,
                        playerY = state.posY,
                        engine = engine,
                    )
                } else {
                    ExplorationMapTabContent(
                        lang = lang,
                        state = state,
                        engine = engine,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourceGuideTabContent(
    lang: AppLanguage,
    playerY: Int,
    engine: GameEngine,
) {
    var filterRarity by remember { mutableStateOf<ResourceRarity?>(null) }
    val strata = remember(playerY) { ExplorationTracker.strataForY(playerY) }
    val filtered = remember(filterRarity) {
        if (filterRarity == null) ResourceCatalog.entries
        else ResourceCatalog.entries.filter { it.rarity == filterRarity }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Bonus #4: Live Ore Depth Strata Indicator
        Surface(
            color = Color(strata.colorHex).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(strata.colorHex).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = Color(strata.colorHex), modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lang == AppLanguage.AR) "طبقتك الحالية: ${strata.arName} (Y=$playerY)" else "Current Layer: ${strata.enName} (Y=$playerY)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(strata.colorHex),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (lang == AppLanguage.AR) strata.arHint else strata.enHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }
            }
        }

        // No-exact-coordinates notice
        Text(
            text = Strings.noExactCoordsHint(lang),
            style = MaterialTheme.typography.labelSmall,
            color = AmberGold,
        )

        // Rarity filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = filterRarity == null,
                    onClick = { filterRarity = null },
                    label = { Text(Strings.filterAll(lang)) },
                    modifier = Modifier.height(48.dp),
                )
            }
            items(ResourceRarity.entries) { rarity ->
                FilterChip(
                    selected = filterRarity == rarity,
                    onClick = { filterRarity = rarity },
                    label = { Text(if (lang == AppLanguage.AR) rarity.arName else rarity.enName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(rarity.colorHex),
                        selectedLabelColor = ObsidianDeep,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(filtered, key = { it.id }) { entry ->
                val discovered = engine.explorationTracker.discoveredResources.contains(entry.item)
                ResourceEntryCard(entry = entry, discovered = discovered, lang = lang)
            }
        }
    }
}

@Composable
private fun ResourceEntryCard(
    entry: ResourceGuideEntry,
    discovered: Boolean,
    lang: AppLanguage,
) {
    val rarityCol = Color(entry.rarity.colorHex)
    Surface(
        color = SlateBorder.copy(alpha = if (discovered) 0.24f else 0.14f),
        border = BorderStroke(1.dp, if (discovered) rarityCol.copy(alpha = 0.65f) else SlateBorder.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianDeep.copy(alpha = 0.78f)),
            ) {
                ItemIcon(entry.item, size = 30.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.item.localizedName(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        color = rarityCol.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = if (lang == AppLanguage.AR) entry.rarity.arName else entry.rarity.enName,
                            style = MaterialTheme.typography.labelSmall,
                            color = rarityCol,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = entry.localizedDesc(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Text(
                    text = "${entry.biomes.joinToString(" • ") { it.localizedName(lang) }}  |  ${entry.depthLabel(lang)}  |  ${entry.localizedToolHint(lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DiamondCyan,
                )
                entry.rareZoneHint?.let { rz ->
                    Text(
                        text = if (lang == AppLanguage.AR) "منطقة نادرة مرتبطة: ${rz.arName}" else "Rare Zone Hint: ${rz.enName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(rz.colorHex),
                    )
                }
            }
            Icon(
                imageVector = if (discovered) Icons.Default.CheckCircle else Icons.Default.HelpOutline,
                contentDescription = if (discovered) Strings.discoveredLabel(lang) else Strings.undiscoveredLabel(lang),
                tint = if (discovered) EmeraldPrimary else TextSecondary.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ExplorationMapTabContent(
    lang: AppLanguage,
    state: GameHudState,
    engine: GameEngine,
) {
    val playerCx = Math.floorDiv(state.posX, Chunk.SIZE_X)
    val playerCz = Math.floorDiv(state.posZ, Chunk.SIZE_Z)
    val mapRadius = 7 // 15x15 chunk grid around player

    val cells = remember(playerCx, playerCz, state.exploredChunksCount, engine.world.seed) {
        val gen = engine.world.generator
        val list = ArrayList<MapCellData>((mapRadius * 2 + 1) * (mapRadius * 2 + 1))
        for (dz in -mapRadius..mapRadius) {
            for (dx in -mapRadius..mapRadius) {
                val cx = playerCx + dx
                val cz = playerCz + dz
                val explored = engine.explorationTracker.isChunkExplored(cx, cz)
                val cell = if (explored) {
                    gen.sampleMacroCell(cx * Chunk.SIZE_X + 8, cz * Chunk.SIZE_Z + 8)
                } else null
                list.add(MapCellData(dx, dz, explored, cell?.biome, cell?.structure != null, cell?.rareZone))
            }
        }
        list
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Fog-of-War Biome Map Canvas
        Box(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0F18)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val gridSize = mapRadius * 2 + 1
                val cellW = size.width / gridSize
                val cellH = size.height / gridSize
                for (c in cells) {
                    val gx = c.dx + mapRadius
                    val gz = c.dz + mapRadius
                    val left = gx * cellW
                    val top = gz * cellH
                    val color = if (!c.explored || c.biome == null) {
                        Color(0xFF131B29)
                    } else {
                        biomeMapColor(c.biome)
                    }
                    drawRect(
                        color = color,
                        topLeft = Offset(left + 0.5f, top + 0.5f),
                        size = Size((cellW - 1f).coerceAtLeast(1f), (cellH - 1f).coerceAtLeast(1f)),
                    )
                    if (c.explored && c.hasStructure) {
                        drawCircle(
                            color = AmberGold,
                            radius = (minOf(cellW, cellH) * 0.24f).coerceAtLeast(2.5f),
                            center = Offset(left + cellW * 0.5f, top + cellH * 0.5f),
                        )
                    }
                    if (c.explored && c.rareZone != null) {
                        drawCircle(
                            color = Color(c.rareZone.colorHex),
                            radius = (minOf(cellW, cellH) * 0.30f).coerceAtLeast(3f),
                            center = Offset(left + cellW * 0.5f, top + cellH * 0.5f),
                        )
                    }
                }

                // Player arrow in center
                val centerX = (mapRadius + 0.5f) * cellW
                val centerY = (mapRadius + 0.5f) * cellH
                rotate(degrees = state.playerYaw, pivot = Offset(centerX, centerY)) {
                    val tri = Path().apply {
                        val r = (minOf(cellW, cellH) * 0.55f).coerceAtLeast(6f)
                        moveTo(centerX, centerY - r)
                        lineTo(centerX + r * 0.7f, centerY + r * 0.75f)
                        lineTo(centerX, centerY + r * 0.3f)
                        lineTo(centerX - r * 0.7f, centerY + r * 0.75f)
                        close()
                    }
                    drawPath(tri, color = Color.White)
                }
            }
        }

        // Legend & Discovered Rare Zones Panel
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (lang == AppLanguage.AR) "مفتاح الخريطة" else "Map Legend",
                style = MaterialTheme.typography.titleSmall,
                color = DiamondCyan,
                fontWeight = FontWeight.Bold,
            )
            LegendItem(Color(0xFF3E8E5A), Biome.FOREST.localizedName(lang))
            LegendItem(Color(0xFFF48FB1), Biome.CHERRY_GROVE.localizedName(lang))
            LegendItem(Color(0xFF66C24E), Biome.PLAINS.localizedName(lang))
            LegendItem(Color(0xFFE0B96B), Biome.DESERT.localizedName(lang))
            LegendItem(Color(0xFF6C7A89), Biome.MOUNTAINS.localizedName(lang))
            LegendItem(Color(0xFFD6EAF8), Biome.SNOWY.localizedName(lang))
            LegendItem(Color(0xFF2874A6), Biome.OCEAN.localizedName(lang))
            LegendItem(AmberGold, if (lang == AppLanguage.AR) "معلم / قرية / معبد" else "Structure / Village")
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (lang == AppLanguage.AR) "المناطق النادرة المُكتشفة" else "Discovered Rare Zones",
                style = MaterialTheme.typography.labelLarge,
                color = AmberGold,
                fontWeight = FontWeight.Bold,
            )
            RareZoneType.entries.forEach { rz ->
                val found = engine.explorationTracker.discoveredRareZones.contains(rz)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (found) Color(rz.colorHex) else SlateBorder.copy(alpha = 0.45f)),
                    )
                    Text(
                        text = if (found) (if (lang == AppLanguage.AR) rz.arName else rz.enName)
                        else (if (lang == AppLanguage.AR) "منطقة غامضة ؟" else "Undiscovered Zone ?"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (found) TextPrimary else TextSecondary,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (lang == AppLanguage.AR) "الضباب ينكشف تلقائياً أثناء استكشافك للعالم." else "Fog of war clears automatically as you explore.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(11.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

private data class MapCellData(
    val dx: Int,
    val dz: Int,
    val explored: Boolean,
    val biome: Biome?,
    val hasStructure: Boolean,
    val rareZone: RareZoneType?,
)

private fun biomeMapColor(b: Biome): Color = when (b) {
    Biome.PLAINS -> Color(0xFF66C24E)
    Biome.FOREST -> Color(0xFF2E7D32)
    Biome.MOUNTAINS -> Color(0xFF78909C)
    Biome.DESERT -> Color(0xFFE0B96B)
    Biome.BEACH -> Color(0xFFF3DE9B)
    Biome.OCEAN -> Color(0xFF1F6FA5)
    Biome.RIVER -> Color(0xFF3498DB)
    Biome.SNOWY -> Color(0xFFE3F2FD)
    Biome.ISLAND -> Color(0xFF55AE5B)
    Biome.SWAMP -> Color(0xFF4F6D52)
    Biome.SAVANNA -> Color(0xFF9F9D4E)
    Biome.CHERRY_GROVE -> Color(0xFFF48FB1)
}
