package com.example.minicraft.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.GameHudState
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.Strings
import com.example.minicraft.core.ToolKind
import com.example.minicraft.game.CraftingRecipe
import com.example.minicraft.game.CraftingSystem
import com.example.minicraft.game.ProgressionSystem
import com.example.minicraft.game.RecipeCategory
import com.example.minicraft.game.VillagerTrade
import com.example.minicraft.ui.components.ClassicPixelColors
import com.example.minicraft.ui.components.EnchantTooltipPanel
import com.example.minicraft.ui.components.ItemIcon
import com.example.minicraft.ui.components.PixelBevelButton
import com.example.minicraft.ui.components.PixelBevelPanel
import com.example.minicraft.ui.components.PixelBevelSlot
import com.example.minicraft.ui.components.PixelEnchantBook
import com.example.minicraft.ui.components.PixelPlayerPortrait
import com.example.minicraft.ui.components.PixelRecipeBookIcon
import com.example.minicraft.ui.components.PixelStackText
import com.example.minicraft.ui.components.pixelBevelRaised
import com.example.minicraft.ui.components.pixelBevelRecessed

/**
 * ROYO CRAFT ™ V7 — Authentic Classic Beveled Pixel-Gray Inventory, Recipe Book,
 * Creative Search Catalog, Trading, Enchanting Table & Quests GUI.
 * Preserves all existing testTags and game callbacks.
 */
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
    var showRecipeBook by remember { mutableStateOf(false) }

    val combinedSlots = remember(state.hotbar, state.inventory) { state.hotbar + state.inventory }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .safeDrawingPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .fillMaxHeight(0.96f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top protruding classic pixel tabs + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        PixelTab(Strings.inventory(lang), tab == 0, "inv_tab_bag") { tab = 0 }
                        PixelTab(Strings.crafting(lang), tab == 1, "inv_tab_craft") { tab = 1 }
                        if (isCreative) PixelTab(Strings.creativeCatalog(lang), tab == 2, "inv_tab_creative") { tab = 2 }
                        PixelTab(Strings.trading(lang), tab == 3, "inv_tab_trade") { tab = 3 }
                        PixelTab(Strings.enchanting(lang), tab == 4, "inv_tab_enchant") { tab = 4 }
                        PixelTab(Strings.quests(lang), tab == 5, "inv_tab_quests") { tab = 5 }
                    }
                    // Armor & XP summary pill
                    Box(
                        modifier = Modifier
                            .pixelBevelRaised(fill = ClassicPixelColors.PanelFillDim, bevel = 2.dp, border = 1.5.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = Strings.armor(lang), tint = ClassicPixelColors.TextDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${state.armor.toInt()}/20 • L${state.level}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ClassicPixelColors.TextDark,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .pixelBevelRaised(fill = Color(0xFFD06050), bevel = 2.dp, border = 1.5.dp)
                            .testTag("inv_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = Strings.back(lang), tint = Color.White)
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Main Content Area
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        0 -> SurvivalInventorySplitView(
                            state = state,
                            combinedSlots = combinedSlots,
                            lang = lang,
                            showRecipeBook = showRecipeBook,
                            onToggleRecipeBook = { showRecipeBook = !showRecipeBook },
                            onCraft = onCraft,
                            onSwapBagSlot = onSwapBagSlot,
                            onEquipArmor = onEquipArmor,
                        )
                        1 -> ClassicCraftingListView(combinedSlots, lang, onCraft)
                        2 -> ClassicCreativeCatalogView(lang, onGiveCreativeItem)
                        3 -> ClassicTradingView(combinedSlots, lang, onTrade)
                        4 -> ClassicEnchantingSplitView(state, combinedSlots, lang, onEnchant)
                        5 -> ClassicQuestsView(state, lang, onClaimQuest)
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelTab(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val bg = if (selected) ClassicPixelColors.PanelFill else ClassicPixelColors.PanelFillDim
    Box(
        modifier = Modifier
            .height(48.dp)
            .pixelBevelRaised(fill = bg, bevel = 2.dp, border = 1.5.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) Color(0xFF1A1A1A) else ClassicPixelColors.TextMuted,
        )
    }
}

// ─── TAB 0: Classic Survival Inventory + 3D Character Portrait + 2×2 Craft + Recipe Book ───
@Composable
private fun SurvivalInventorySplitView(
    state: GameHudState,
    combinedSlots: List<InventorySlot?>,
    lang: AppLanguage,
    showRecipeBook: Boolean,
    onToggleRecipeBook: () -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onSwapBagSlot: (Int) -> Unit,
    onEquipArmor: (Int) -> Unit,
) {
    var bookCategory by remember { mutableIntStateOf(0) } // 0=All, 1=Tools, 2=Blocks, 3=Survival
    var bookSearch by remember { mutableStateOf("") }
    var craftableOnly by remember { mutableStateOf(false) }

    val filteredRecipes = remember(bookCategory, bookSearch, craftableOnly, combinedSlots) {
        CraftingSystem.recipes.filter { r ->
            val catOk = when (bookCategory) {
                1 -> r.category == RecipeCategory.TOOLS
                2 -> r.category == RecipeCategory.BLOCKS
                3 -> r.category == RecipeCategory.SURVIVAL
                else -> true
            }
            val q = bookSearch.trim().lowercase()
            val searchOk = q.isEmpty() || r.result.enName.lowercase().contains(q) || r.result.arName.contains(q)
            val makeOk = !craftableOnly || CraftingSystem.canCraft(combinedSlots, r)
            catOk && searchOk && makeOk
        }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Optional Left Split Recipe Book Panel (matches reference images__6__ & images__8__)
        if (showRecipeBook) {
            Row(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
                // Vertical category rail on the left edge
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    RecipeRailIcon(Icons.Default.Explore, bookCategory == 0, "All") { bookCategory = 0 }
                    RecipeRailIcon(Icons.Default.Construction, bookCategory == 1, "Tools") { bookCategory = 1 }
                    RecipeRailIcon(Icons.Default.GridView, bookCategory == 2, "Blocks") { bookCategory = 2 }
                    RecipeRailIcon(Icons.Default.Restaurant, bookCategory == 3, "Survival") { bookCategory = 3 }
                }
                PixelBevelPanel(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 8.dp) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Search bar + green craftable toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PixelSearchBar(
                                value = bookSearch,
                                onValueChange = { bookSearch = it },
                                placeholder = if (lang == AppLanguage.AR) "بحث..." else "Search...",
                                modifier = Modifier.weight(1f),
                            )
                            PixelBevelButton(
                                fill = if (craftableOnly) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFillDim,
                                onClick = { craftableOnly = !craftableOnly },
                                modifier = Modifier.size(width = 48.dp, height = 36.dp),
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Craftable only",
                                    tint = if (craftableOnly) Color.White else ClassicPixelColors.TextDark,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        // Recipe Icon Grid
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f).pixelBevelRecessed(fill = Color(0xFF474747), bevel = 2.dp).padding(4.dp),
                        ) {
                            items(filteredRecipes, key = { it.id }) { rec ->
                                val can = CraftingSystem.canCraft(combinedSlots, rec)
                                PixelBevelSlot(
                                    highlighted = can,
                                    accentBorder = if (can) ClassicPixelColors.GreenOrb else null,
                                    enabled = can,
                                    onClick = { onCraft(rec) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    ItemIcon(rec.result, size = 26.dp)
                                    if (rec.resultCount > 1) {
                                        PixelStackText(
                                            "${rec.resultCount}",
                                            fontSize = 9.sp,
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Classic Inventory Panel ("ROYO CRAFT")
        PixelBevelPanel(
            modifier = Modifier
                .weight(if (showRecipeBook) 1.35f else 1f)
                .fillMaxHeight(),
            contentPadding = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                // Header: "ROYO CRAFT" + "Crafting"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 4 vertical armor slots
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("ROYO CRAFT", fontSize = 11.sp, fontWeight = FontWeight.Black, color = ClassicPixelColors.TextDark)
                        val armorLabels = listOf("H", "C", "L", "B")
                        armorLabels.forEachIndexed { idx, lbl ->
                            PixelBevelSlot(modifier = Modifier.size(30.dp)) {
                                Text(
                                    lbl,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.armor >= (idx + 1) * 4f) ClassicPixelColors.GreenOrbDark else Color(0xFF606060),
                                )
                            }
                        }
                    }

                    // Recessed Black Live Player Portrait
                    PixelPlayerPortrait(
                        armorValue = state.armor,
                        modifier = Modifier
                            .size(width = 96.dp, height = 128.dp)
                            .padding(top = 14.dp),
                    )

                    // Right top: 2×2 Crafting Grid + Arrow + Output + Shield + Green Recipe Book toggle
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            Strings.crafting(lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ClassicPixelColors.TextDark,
                        )
                        val quickRecipe = remember(combinedSlots) {
                            CraftingSystem.recipes.firstOrNull { CraftingSystem.canCraft(combinedSlots, it) }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    PixelBevelSlot(modifier = Modifier.size(32.dp)) {
                                        quickRecipe?.ingredients?.getOrNull(0)?.let { ItemIcon(it.item, size = 20.dp) }
                                    }
                                    PixelBevelSlot(modifier = Modifier.size(32.dp)) {
                                        quickRecipe?.ingredients?.getOrNull(1)?.let { ItemIcon(it.item, size = 20.dp) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    PixelBevelSlot(modifier = Modifier.size(32.dp)) {}
                                    PixelBevelSlot(modifier = Modifier.size(32.dp)) {}
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ClassicPixelColors.ArrowGray,
                                modifier = Modifier.size(22.dp),
                            )
                            PixelBevelSlot(
                                highlighted = quickRecipe != null,
                                enabled = quickRecipe != null,
                                onClick = { quickRecipe?.let(onCraft) },
                                modifier = Modifier.size(38.dp),
                            ) {
                                quickRecipe?.let {
                                    ItemIcon(it.result, size = 24.dp)
                                    if (it.resultCount > 1) {
                                        PixelStackText(
                                            "${it.resultCount}",
                                            fontSize = 9.sp,
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Off-hand shield slot + green Recipe Book toggle button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PixelBevelSlot(modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFF5A5A5A), modifier = Modifier.size(18.dp))
                            }
                            PixelBevelButton(
                                fill = if (showRecipeBook) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFill,
                                onClick = onToggleRecipeBook,
                                modifier = Modifier.size(width = 48.dp, height = 38.dp).testTag("recipe_book_toggle"),
                            ) {
                                PixelRecipeBookIcon()
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // 9×3 Inventory Grid (exact testTag bag_slot_$idx preserved)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            for (col in 0 until 9) {
                                val idx = row * 9 + col
                                val slot = state.inventory.getOrNull(idx)
                                InventoryGridSlot(
                                    slot = slot,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .testTag("bag_slot_$idx"),
                                    onClick = {
                                        if (slot?.item?.isArmor == true) onEquipArmor(idx)
                                        else onSwapBagSlot(idx)
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    // 9-slot Hotbar strip underneath
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        for (col in 0 until 9) {
                            val slot = state.hotbar.getOrNull(col)
                            InventoryGridSlot(
                                slot = slot,
                                modifier = Modifier.weight(1f).height(36.dp),
                                accent = if (col == state.selectedSlot) Color.White else null,
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryGridSlot(
    slot: InventorySlot?,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: () -> Unit,
) {
    PixelBevelSlot(
        modifier = modifier,
        accentBorder = accent ?: if (slot != null && slot.enchantLevel > 0) Color(0xFF9B51E0) else null,
        enabled = slot != null,
        onClick = onClick,
    ) {
        if (slot != null) {
            ItemIcon(slot.item, size = 24.dp)
            if (slot.enchantLevel > 0) {
                PixelStackText(
                    "+${slot.enchantLevel}",
                    color = Color(0xFF7BE8FF),
                    fontSize = 8.sp,
                    modifier = Modifier.align(Alignment.TopStart).padding(1.dp),
                )
            }
            if (slot.count > 1) {
                PixelStackText(
                    "${slot.count}",
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                )
            }
        }
    }
}

// ─── TAB 1: Full Crafting List inside Beveled Pixel Chrome ───
@Composable
private fun ClassicCraftingListView(
    combinedSlots: List<InventorySlot?>,
    lang: AppLanguage,
    onCraft: (CraftingRecipe) -> Unit,
) {
    PixelBevelPanel(modifier = Modifier.fillMaxSize(), contentPadding = 10.dp) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            items(CraftingSystem.recipes, key = { it.id }) { recipe ->
                val canMake = CraftingSystem.canCraft(combinedSlots, recipe)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = if (canMake) Color(0xFF9A9A9A) else Color(0xFF787878))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    ItemIcon(recipe.result, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${recipe.result.localizedName(lang)} ×${recipe.resultCount}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canMake) Color.White else Color(0xFFD0D0D0),
                        )
                        Text(
                            recipe.ingredients.joinToString(" + ") { "${it.count} ${it.item.localizedName(lang)}" },
                            fontSize = 11.sp,
                            color = Color(0xFFE0E0E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PixelBevelButton(
                        fill = if (canMake) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFillDim,
                        enabled = canMake,
                        onClick = { onCraft(recipe) },
                        modifier = Modifier.height(48.dp).testTag("craft_${recipe.id}"),
                    ) {
                        Text(
                            Strings.craft(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (canMake) Color.White else ClassicPixelColors.TextMuted,
                        )
                    }
                }
            }
        }
    }
}

// ─── TAB 2: Classic Creative Search Catalog (matches reference images__8__ left) ───
@Composable
private fun ClassicCreativeCatalogView(
    lang: AppLanguage,
    onGiveCreativeItem: (ItemType) -> Unit,
) {
    var cat by remember { mutableIntStateOf(0) } // 0=All, 1=Blocks, 2=Tools, 3=Food, 4=Special
    var search by remember { mutableStateOf("") }

    val items = remember(cat, search) {
        ItemType.entries.filter { it ->
            val catOk = when (cat) {
                1 -> it.isBlock
                2 -> it.toolKind != ToolKind.NONE || it.isArmor
                3 -> it.isFood
                4 -> !it.isBlock && it.toolKind == ToolKind.NONE && !it.isFood && !it.isArmor
                else -> true
            }
            val q = search.trim().lowercase()
            val searchOk = q.isEmpty() || it.enName.lowercase().contains(q) || it.arName.contains(q)
            catOk && searchOk
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // Top icon category tabs
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CreativeIconTab(Icons.Default.GridView, cat == 0, "All") { cat = 0 }
            CreativeIconTab(Icons.Default.Explore, cat == 1, "Blocks") { cat = 1 }
            CreativeIconTab(Icons.Default.Construction, cat == 2, "Tools") { cat = 2 }
            CreativeIconTab(Icons.Default.Restaurant, cat == 3, "Food") { cat = 3 }
            CreativeIconTab(Icons.Default.Star, cat == 4, "Items") { cat = 4 }
        }
        PixelBevelPanel(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = 10.dp) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        Strings.creativeCatalog(lang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = ClassicPixelColors.TextDark,
                    )
                    PixelSearchBar(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = if (lang == AppLanguage.AR) "بحث..." else "Search...",
                        modifier = Modifier.width(200.dp),
                    )
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        items(items, key = { it.name }) { item ->
                            PixelBevelSlot(
                                onClick = { onGiveCreativeItem(item) },
                                contentDesc = item.localizedName(lang),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("creative_${item.name.lowercase()}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    ItemIcon(item, size = 24.dp)
                                    Text(
                                        item.localizedName(lang),
                                        fontSize = 8.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    // Classic scrollbar indicator track
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .fillMaxHeight()
                            .pixelBevelRecessed(fill = Color(0xFF707070), bevel = 1.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .pixelBevelRaised(fill = ClassicPixelColors.PanelFill, bevel = 1.5.dp, border = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

// ─── TAB 3: Villager Trading ───
@Composable
private fun ClassicTradingView(
    combinedSlots: List<InventorySlot?>,
    lang: AppLanguage,
    onTrade: (VillagerTrade) -> Unit,
) {
    PixelBevelPanel(modifier = Modifier.fillMaxSize(), contentPadding = 10.dp) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            items(ProgressionSystem.villagerTrades, key = { it.id }) { tr ->
                val canBuy = CraftingSystem.countItem(combinedSlots, tr.costItem) >= tr.costCount
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = if (canBuy) Color(0xFF969696) else Color(0xFF787878))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    ItemIcon(tr.costItem, size = 26.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("${tr.costCount} ${tr.costItem.localizedName(lang)}", color = Color(0xFFFFE57F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("  →  ", color = Color.White)
                    ItemIcon(tr.rewardItem, size = 26.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("${tr.rewardCount} ${tr.rewardItem.localizedName(lang)}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    PixelBevelButton(
                        fill = if (canBuy) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFillDim,
                        enabled = canBuy,
                        onClick = { onTrade(tr) },
                        modifier = Modifier.height(48.dp).testTag("trade_${tr.id}"),
                    ) {
                        Text(Strings.trading(lang), color = if (canBuy) Color.White else ClassicPixelColors.TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ─── TAB 4: Classic Enchanting Table Split View (matches reference images__5__) ───
@Composable
private fun ClassicEnchantingSplitView(
    state: GameHudState,
    combinedSlots: List<InventorySlot?>,
    lang: AppLanguage,
    onEnchant: (Int) -> Unit,
) {
    val enchantable = remember(combinedSlots) {
        combinedSlots.mapIndexedNotNull { idx, slot ->
            if (slot != null && (slot.isTool || slot.item.isArmor)) idx to slot else null
        }
    }
    var selectedSlotIdx by remember(enchantable) {
        mutableIntStateOf(enchantable.firstOrNull()?.first ?: -1)
    }
    var selectedTier by remember { mutableIntStateOf(2) } // 0,1,2 -> Orb 1,2,3
    val selectedEntry = enchantable.firstOrNull { it.first == selectedSlotIdx }
    val selectedSlot = selectedEntry?.second

    val runes = listOf("ᔑʖᓵ ↸ᒷ⎓", "⊣⍑╎ ⋮ꖌꖎ ᒲ", "リ𝙹!¡ ᑑ∷ᓭ ℸ")
    val tierNamesEn = listOf("Efficiency I... ?", "Sharpness II... ?", "Arcane Touch III... ?")
    val tierNamesAr = listOf("كفاءة I... ؟", "حدة II... ؟", "لمسة السحر III... ؟")

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Left Enchanting Table Panel
        PixelBevelPanel(modifier = Modifier.weight(1.05f).fillMaxHeight(), contentPadding = 10.dp) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            Strings.enchanting(lang),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = ClassicPixelColors.TextDark,
                        )
                        Spacer(Modifier.height(4.dp))
                        PixelEnchantBook()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PixelBevelSlot(modifier = Modifier.size(40.dp)) {
                            selectedSlot?.let { ItemIcon(it.item, size = 26.dp) }
                        }
                        PixelBevelSlot(modifier = Modifier.size(40.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(ClassicPixelColors.LapisBlue),
                            )
                            PixelStackText(
                                "${state.level}",
                                fontSize = 9.sp,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                            )
                        }
                    }
                }

                // 3 Runic Enchantment Rows with Green Level Orbs
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (tier in 0..2) {
                        val reqLvl = tier + 1
                        val canClick = selectedSlot != null && selectedSlot.enchantLevel < 3 && state.level >= reqLvl
                        val isSel = selectedTier == tier
                        val rowColor = when {
                            isSel && canClick -> ClassicPixelColors.EnchantRowSelected
                            canClick -> ClassicPixelColors.EnchantRowBg
                            else -> ClassicPixelColors.EnchantRowDisabled
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .pixelBevelRaised(fill = rowColor, bevel = 1.5.dp, border = 1.dp)
                                .clickable { selectedTier = tier }
                                .padding(horizontal = 8.dp),
                        ) {
                            // Green Level Orb
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (canClick) ClassicPixelColors.GreenOrb else Color(0xFF4F6B43)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$reqLvl",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (canClick) Color(0xFF1A3A10) else Color(0xFFD0D0D0),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                runes[tier],
                                color = if (canClick) Color(0xFF3E3422) else Color(0xFFB5ABA0),
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "$reqLvl",
                                color = if (canClick) ClassicPixelColors.GreenOrb else Color(0xFFAA4444),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                // Authentic Dark-Purple Enchant Tooltip (#100010 / #5000FF)
                EnchantTooltipPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (lang == AppLanguage.AR) tierNamesAr[selectedTier] else tierNamesEn[selectedTier],
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    val cost = selectedSlot?.let { ProgressionSystem.enchantCost(it) } ?: (selectedTier + 1)
                    Text(
                        text = if (lang == AppLanguage.AR)
                            "التكلفة: $cost مستوى سحر (المتاح: ${state.level})"
                        else
                            "Cost: $cost Enchantment Levels (Current: ${state.level})",
                        color = Color(0xFFB5B5D5),
                        fontSize = 10.sp,
                    )
                }
            }
        }

        // Right Player Portrait + Enchantable Gear List
        PixelBevelPanel(modifier = Modifier.weight(1.2f).fillMaxHeight(), contentPadding = 10.dp) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PixelPlayerPortrait(
                        armorValue = state.armor,
                        modifier = Modifier.size(width = 68.dp, height = 84.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ROYO CRAFT", fontSize = 12.sp, fontWeight = FontWeight.Black, color = ClassicPixelColors.TextDark)
                        Text(
                            if (lang == AppLanguage.AR) "اختر أداة أو سلاحاً أو درعاً لتطويره" else "Select a tool, weapon, or armor to enchant",
                            fontSize = 11.sp,
                            color = ClassicPixelColors.TextMuted,
                        )
                        Text(
                            "XP LVL: ${state.level} • Armor: ${state.armor.toInt()}/20",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ClassicPixelColors.GreenOrbDark,
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    if (enchantable.isEmpty()) {
                        item {
                            Text(
                                if (lang == AppLanguage.AR) "لا توجد أدوات أو دروع قابلة للسحر في حقيبتك." else "No enchantable tools or armor in your bag.",
                                fontSize = 12.sp,
                                color = ClassicPixelColors.TextDark,
                            )
                        }
                    } else {
                        items(enchantable, key = { it.first }) { (slotIdx, slot) ->
                            val canEnch = ProgressionSystem.canEnchant(slot, state.level)
                            val cost = ProgressionSystem.enchantCost(slot)
                            val isChosen = selectedSlotIdx == slotIdx
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pixelBevelRecessed(fill = if (isChosen) Color(0xFF7B6C8F) else Color(0xFF8B8B8B))
                                    .clickable { selectedSlotIdx = slotIdx }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                ItemIcon(slot.item, size = 26.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${slot.item.localizedName(lang)} (+${slot.enchantLevel})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF7BE8FF),
                                    )
                                    Text(
                                        if (slot.enchantLevel >= 3) "MAX (+3)" else "Cost: $cost LVL",
                                        fontSize = 10.sp,
                                        color = Color.White,
                                    )
                                }
                                PixelBevelButton(
                                    fill = if (canEnch) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFillDim,
                                    enabled = canEnch,
                                    onClick = { onEnchant(slotIdx) },
                                    modifier = Modifier.height(48.dp).testTag("enchant_slot_$slotIdx"),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(Strings.enchanting(lang), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── TAB 5: Quests ───
@Composable
private fun ClassicQuestsView(
    state: GameHudState,
    lang: AppLanguage,
    onClaimQuest: (String) -> Unit,
) {
    PixelBevelPanel(modifier = Modifier.fillMaxSize(), contentPadding = 10.dp) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            items(state.quests, key = { it.id }) { q ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pixelBevelRecessed(fill = Color(0xFF8C8C8C))
                        .padding(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (lang == AppLanguage.AR) q.titleAr else q.titleEn, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        LinearProgressIndicator(
                            progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = if (q.completed) ClassicPixelColors.GreenOrb else Color(0xFF55E6FF),
                            trackColor = Color(0xFF3E3E3E),
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                        Text("${q.progress}/${q.target} • +${q.rewardCount} ${q.rewardItem.localizedName(lang)}", color = Color(0xFFFFF2B2), fontSize = 10.sp)
                    }
                    PixelBevelButton(
                        fill = if (q.completed && !q.claimed) ClassicPixelColors.GreenActive else ClassicPixelColors.PanelFillDim,
                        enabled = q.completed && !q.claimed,
                        onClick = { onClaimQuest(q.id) },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            if (q.claimed) Strings.claimed(lang) else Strings.claimReward(lang),
                            color = if (q.completed && !q.claimed) Color.White else ClassicPixelColors.TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(36.dp)
            .pixelBevelRecessed(fill = ClassicPixelColors.SearchBg, bevel = 1.5.dp)
            .padding(horizontal = 8.dp),
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFCCCCCC), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = Color(0xFF9E9E9E), fontSize = 12.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RecipeRailIcon(
    icon: ImageVector,
    selected: Boolean,
    desc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .pixelBevelRaised(
                fill = if (selected) ClassicPixelColors.PanelFill else ClassicPixelColors.PanelFillDim,
                bevel = 2.dp,
                border = 1.5.dp,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (selected) ClassicPixelColors.GreenDark else ClassicPixelColors.TextDark,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun CreativeIconTab(
    icon: ImageVector,
    selected: Boolean,
    desc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 48.dp)
            .pixelBevelRaised(
                fill = if (selected) ClassicPixelColors.PanelFill else ClassicPixelColors.PanelFillDim,
                bevel = 2.dp,
                border = 1.5.dp,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (selected) Color(0xFF1A1A1A) else ClassicPixelColors.TextMuted,
            modifier = Modifier.size(22.dp),
        )
    }
}
