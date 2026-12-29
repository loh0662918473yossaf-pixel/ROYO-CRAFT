package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.Strings
import com.example.minicraft.game.CraftingRecipe
import com.example.minicraft.game.CraftingSystem
import com.example.minicraft.game.ProgressionSystem
import com.example.minicraft.game.VillagerTrade
import com.example.minicraft.ui.components.ItemIcon
import com.example.minicraft.ui.components.RoyoGlassPanel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArmorSteel
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HudSlotBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OverlayGlassStrong
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun InventoryCraftingDialog(
    state: GameHudState,
    initialTab: Int = 0,
    onClose: () -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onTrade: (VillagerTrade) -> Unit,
    onEnchant: (Int) -> Unit,
    onClaimQuest: (String) -> Unit,
    onSwapBagSlot: (Int) -> Unit,
    onEquipArmor: (Int) -> Unit,
    onGiveCreativeItem: (ItemType) -> Unit,
) {
    BackHandler(onBack = onClose)
    val lang = state.settings.language
    val isCreative = state.activeWorld?.mode == GameMode.CREATIVE
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Bag, 1=Craft, 2=Creative, 3=Trade, 4=Enchant, 5=Quests

    val combinedSlots = remember(state.hotbar, state.inventory) { state.hotbar + state.inventory }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayGlassStrong)
            .safeDrawingPadding()
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        RoyoGlassPanel(
            cornerRadius = 18.dp,
            accentBorder = DiamondCyan.copy(alpha = 0.55f),
            fillAlpha = 0.92f,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.92f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Header Tabs (scrollable for small screens)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TabChip(Strings.inventory(lang), tab == 0, EmeraldPrimary, "inv_tab_bag") { tab = 0 }
                        TabChip(Strings.crafting(lang), tab == 1, AmberGold, "inv_tab_craft") { tab = 1 }
                        if (isCreative) TabChip(Strings.creativeCatalog(lang), tab == 2, DiamondCyan, "inv_tab_creative") { tab = 2 }
                        TabChip(Strings.trading(lang), tab == 3, EmeraldPrimary, "inv_tab_trade") { tab = 3 }
                        TabChip(Strings.enchanting(lang), tab == 4, DiamondCyan, "inv_tab_enchant") { tab = 4 }
                        TabChip(Strings.quests(lang), tab == 5, AmberGold, "inv_tab_quests") { tab = 5 }
                    }

                    Surface(
                        color = ObsidianDeep.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = Strings.armor(lang), tint = ArmorSteel, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${state.armor.toInt()}/20 • L${state.level}", style = MaterialTheme.typography.labelSmall, color = ArmorSteel)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("inv_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = Strings.back(lang), tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(8.dp))

                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(120, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "invTabTransition",
                ) { activeTab ->
                    Column(modifier = Modifier.fillMaxSize()) {
                        when (activeTab) {
                    0 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(9),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            itemsIndexed(state.inventory) { idx, slot ->
                                Surface(
                                    color = HudSlotBg,
                                    border = BorderStroke(1.dp, if (slot != null && slot.enchantLevel > 0) DiamondCyan else if (slot != null) SlateBorder else SlateBorder.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clickable(enabled = slot != null) {
                                            if (slot?.item?.isArmor == true) onEquipArmor(idx)
                                            else onSwapBagSlot(idx)
                                        }
                                        .testTag("bag_slot_$idx"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (slot != null) {
                                            ItemIcon(slot.item, size = 28.dp)
                                            if (slot.enchantLevel > 0) {
                                                Text("+${slot.enchantLevel}", style = MaterialTheme.typography.labelSmall, color = DiamondCyan, modifier = Modifier.align(Alignment.TopStart).padding(2.dp))
                                            }
                                            if (slot.count > 1) {
                                                Text("${slot.count}", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(CraftingSystem.recipes, key = { it.id }) { recipe ->
                            val canMake = CraftingSystem.canCraft(combinedSlots, recipe)
                            Surface(
                                color = if (canMake) ObsidianDeep.copy(alpha = 0.78f) else ObsidianDeep.copy(alpha = 0.38f),
                                border = BorderStroke(1.dp, if (canMake) EmeraldPrimary.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    ItemIcon(recipe.result, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${recipe.result.localizedName(lang)} ×${recipe.resultCount}", style = MaterialTheme.typography.titleSmall, color = if (canMake) TextPrimary else TextSecondary, fontWeight = FontWeight.Bold)
                                        Text(recipe.ingredients.joinToString(" + ") { "${it.count} ${it.item.localizedName(lang)}" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = { onCraft(recipe) },
                                        enabled = canMake,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                        modifier = Modifier.height(48.dp).testTag("craft_${recipe.id}"),
                                    ) { Text(Strings.craft(lang), fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }

                    2 -> LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(ItemType.entries) { item ->
                            Surface(
                                color = HudSlotBg,
                                border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(66.dp).clickable { onGiveCreativeItem(item) }.testTag("creative_${item.name.lowercase()}"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(4.dp)) {
                                    ItemIcon(item, size = 26.dp)
                                    Text(item.localizedName(lang), style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // Villager Trading
                    3 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(ProgressionSystem.villagerTrades, key = { it.id }) { tr ->
                            val canBuy = CraftingSystem.countItem(combinedSlots, tr.costItem) >= tr.costCount
                            Surface(
                                color = ObsidianDeep.copy(alpha = if (canBuy) 0.78f else 0.4f),
                                border = BorderStroke(1.dp, if (canBuy) EmeraldPrimary else SlateBorder.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    ItemIcon(tr.costItem, size = 28.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${tr.costCount} ${tr.costItem.localizedName(lang)}", style = MaterialTheme.typography.bodyMedium, color = AmberGold)
                                    Text("  →  ", color = TextSecondary)
                                    ItemIcon(tr.rewardItem, size = 28.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${tr.rewardCount} ${tr.rewardItem.localizedName(lang)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = { onTrade(tr) },
                                        enabled = canBuy,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                        modifier = Modifier.height(48.dp).testTag("trade_${tr.id}"),
                                    ) { Text(Strings.trading(lang), fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }

                    // Enchanting Table
                    4 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        val enchantable = combinedSlots.mapIndexedNotNull { idx, slot ->
                            if (slot != null && (slot.isTool || slot.item.isArmor)) idx to slot else null
                        }
                        if (enchantable.isEmpty()) {
                            item {
                                Text(
                                    if (lang == AppLanguage.AR) "احمل أداة أو سلاحاً أو درعاً لتطويره." else "Hold a tool, weapon, or armor to enchant.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextSecondary,
                                )
                            }
                        } else {
                            items(enchantable, key = { it.first }) { (slotIdx, slot) ->
                                val canEnch = ProgressionSystem.canEnchant(slot, state.level)
                                val cost = ProgressionSystem.enchantCost(slot)
                                Surface(
                                    color = ObsidianDeep.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, if (canEnch) DiamondCyan else SlateBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        ItemIcon(slot.item, size = 30.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${slot.item.localizedName(lang)} (+${slot.enchantLevel})", style = MaterialTheme.typography.titleSmall, color = DiamondCyan)
                                            Text(
                                                if (slot.enchantLevel >= 3) "MAX (+3)" else "Cost: $cost LVL (Current: ${state.level})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                        }
                                        Button(
                                            onClick = { onEnchant(slotIdx) },
                                            enabled = canEnch,
                                            colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = ObsidianDeep),
                                            modifier = Modifier.height(48.dp).testTag("enchant_slot_$slotIdx"),
                                        ) { Text(Strings.enchanting(lang), fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                    }

                    // Quests quick panel
                    5 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(state.quests, key = { it.id }) { q ->
                            Surface(
                                color = ObsidianDeep.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, if (q.completed && !q.claimed) EmeraldPrimary else SlateBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(if (lang == AppLanguage.AR) q.titleAr else q.titleEn, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        LinearProgressIndicator(
                                            progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                            color = if (q.completed) EmeraldPrimary else DiamondCyan,
                                            trackColor = SlateCard,
                                            modifier = Modifier.fillMaxWidth().height(6.dp),
                                        )
                                        Text("${q.progress}/${q.target} • +${q.rewardCount} ${q.rewardItem.localizedName(lang)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Button(
                                        onClick = { onClaimQuest(q.id) },
                                        enabled = q.completed && !q.claimed,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianDeep),
                                        modifier = Modifier.height(48.dp),
                                    ) { Text(if (q.claimed) Strings.claimed(lang) else Strings.claimReward(lang)) }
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
private fun TabChip(label: String, selected: Boolean, accent: androidx.compose.ui.graphics.Color, tag: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = ObsidianDeep),
        modifier = Modifier.height(48.dp).testTag(tag),
    )
}
