package com.example.minicraft.game

import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType

data class RecipeIngredient(val item: ItemType, val count: Int)

enum class RecipeCategory(val ar: String, val en: String) {
    BLOCKS("مكعبات", "Blocks"),
    TOOLS("أدوات وأسلحة", "Tools"),
    SURVIVAL("بقاء ودروع", "Survival");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.AR) ar else en
}

data class CraftingRecipe(
    val id: String,
    val result: ItemType,
    val resultCount: Int,
    val ingredients: List<RecipeIngredient>,
    val category: RecipeCategory,
)

object CraftingSystem {
    val recipes: List<CraftingRecipe> = listOf(
        // Blocks & Materials
        CraftingRecipe("planks", ItemType.PLANKS, 4, listOf(RecipeIngredient(ItemType.OAK_WOOD, 1)), RecipeCategory.BLOCKS),
        CraftingRecipe("sticks", ItemType.STICK, 4, listOf(RecipeIngredient(ItemType.PLANKS, 2)), RecipeCategory.BLOCKS),
        CraftingRecipe("torches", ItemType.TORCH, 4, listOf(RecipeIngredient(ItemType.COAL, 1), RecipeIngredient(ItemType.STICK, 1)), RecipeCategory.BLOCKS),
        CraftingRecipe("bricks", ItemType.BRICKS, 4, listOf(RecipeIngredient(ItemType.COBBLESTONE, 2), RecipeIngredient(ItemType.DIRT, 2)), RecipeCategory.BLOCKS),
        CraftingRecipe("glass", ItemType.GLASS, 4, listOf(RecipeIngredient(ItemType.SAND, 3), RecipeIngredient(ItemType.COAL, 1)), RecipeCategory.BLOCKS),
        CraftingRecipe("cobble_wall", ItemType.STONE, 4, listOf(RecipeIngredient(ItemType.COBBLESTONE, 4)), RecipeCategory.BLOCKS),
        CraftingRecipe("snow_block", ItemType.ICE, 2, listOf(RecipeIngredient(ItemType.SNOW, 4)), RecipeCategory.BLOCKS),
        CraftingRecipe("chest", ItemType.CHEST, 1, listOf(RecipeIngredient(ItemType.PLANKS, 6)), RecipeCategory.BLOCKS),
        CraftingRecipe("gold_block", ItemType.GOLD_BLOCK, 1, listOf(RecipeIngredient(ItemType.GOLD_INGOT, 4)), RecipeCategory.BLOCKS),
        CraftingRecipe("enchant_table", ItemType.ENCHANT_TABLE, 1, listOf(RecipeIngredient(ItemType.DIAMOND, 2), RecipeIngredient(ItemType.OBSIDIAN, 2)), RecipeCategory.BLOCKS),
        CraftingRecipe("boss_altar", ItemType.BOSS_ALTAR, 1, listOf(RecipeIngredient(ItemType.OBSIDIAN, 4), RecipeIngredient(ItemType.GOLD_INGOT, 2)), RecipeCategory.BLOCKS),

        // Tools & Weapons
        CraftingRecipe("wood_pick", ItemType.WOODEN_PICKAXE, 1, listOf(RecipeIngredient(ItemType.PLANKS, 3), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("stone_pick", ItemType.STONE_PICKAXE, 1, listOf(RecipeIngredient(ItemType.COBBLESTONE, 3), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("iron_pick", ItemType.IRON_PICKAXE, 1, listOf(RecipeIngredient(ItemType.IRON_INGOT, 3), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("diamond_pick", ItemType.DIAMOND_PICKAXE, 1, listOf(RecipeIngredient(ItemType.DIAMOND, 3), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("axe", ItemType.AXE, 1, listOf(RecipeIngredient(ItemType.COBBLESTONE, 3), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("shovel", ItemType.SHOVEL, 1, listOf(RecipeIngredient(ItemType.COBBLESTONE, 1), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("hoe", ItemType.HOE, 1, listOf(RecipeIngredient(ItemType.PLANKS, 2), RecipeIngredient(ItemType.STICK, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("sword", ItemType.SWORD, 1, listOf(RecipeIngredient(ItemType.IRON_INGOT, 2), RecipeIngredient(ItemType.STICK, 1)), RecipeCategory.TOOLS),
        CraftingRecipe("obsidian_blade", ItemType.OBSIDIAN_BLADE, 1, listOf(RecipeIngredient(ItemType.OBSIDIAN, 3), RecipeIngredient(ItemType.BOSS_SHARD, 1)), RecipeCategory.TOOLS),
        CraftingRecipe("bow", ItemType.BOW, 1, listOf(RecipeIngredient(ItemType.STICK, 3), RecipeIngredient(ItemType.WOOL, 2)), RecipeCategory.TOOLS),
        CraftingRecipe("arrows", ItemType.ARROW, 6, listOf(RecipeIngredient(ItemType.STICK, 2), RecipeIngredient(ItemType.FEATHER, 1)), RecipeCategory.TOOLS),
        CraftingRecipe("rod", ItemType.FISHING_ROD, 1, listOf(RecipeIngredient(ItemType.STICK, 3), RecipeIngredient(ItemType.WOOL, 1)), RecipeCategory.TOOLS),

        // Survival, Food & Armor
        CraftingRecipe("bread", ItemType.BREAD, 2, listOf(RecipeIngredient(ItemType.SEEDS, 3)), RecipeCategory.SURVIVAL),
        CraftingRecipe("cooked_beef", ItemType.COOKED_BEEF, 2, listOf(RecipeIngredient(ItemType.RAW_BEEF, 2), RecipeIngredient(ItemType.COAL, 1)), RecipeCategory.SURVIVAL),
        CraftingRecipe("golden_apple", ItemType.GOLDEN_APPLE, 1, listOf(RecipeIngredient(ItemType.APPLE, 1), RecipeIngredient(ItemType.GOLD_INGOT, 4)), RecipeCategory.SURVIVAL),
        CraftingRecipe("leather_armor", ItemType.LEATHER_ARMOR, 1, listOf(RecipeIngredient(ItemType.LEATHER, 4)), RecipeCategory.SURVIVAL),
        CraftingRecipe("iron_armor", ItemType.IRON_ARMOR, 1, listOf(RecipeIngredient(ItemType.IRON_INGOT, 5)), RecipeCategory.SURVIVAL),
        CraftingRecipe("diamond_armor", ItemType.DIAMOND_ARMOR, 1, listOf(RecipeIngredient(ItemType.DIAMOND, 5)), RecipeCategory.SURVIVAL),
        CraftingRecipe("warden_armor", ItemType.WARDEN_ARMOR, 1, listOf(RecipeIngredient(ItemType.OBSIDIAN, 4), RecipeIngredient(ItemType.BOSS_SHARD, 2)), RecipeCategory.SURVIVAL),
    )

    fun countItem(slots: List<InventorySlot?>, item: ItemType): Int =
        slots.sumOf { if (it?.item == item) it.count else 0 }

    fun canCraft(allSlots: List<InventorySlot?>, recipe: CraftingRecipe): Boolean =
        recipe.ingredients.all { ing -> countItem(allSlots, ing.item) >= ing.count }

    fun removeItems(slots: MutableList<InventorySlot?>, item: ItemType, amount: Int): Boolean {
        if (countItem(slots, item) < amount) return false
        var remaining = amount
        for (i in slots.indices) {
            val s = slots[i] ?: continue
            if (s.item != item) continue
            if (s.count <= remaining) {
                remaining -= s.count
                slots[i] = null
            } else {
                slots[i] = s.copy(count = s.count - remaining)
                remaining = 0
            }
            if (remaining <= 0) break
        }
        return true
    }

    fun addItem(slots: MutableList<InventorySlot?>, item: ItemType, amount: Int): Boolean {
        var remaining = amount
        if (item.maxStack > 1) {
            for (i in slots.indices) {
                val s = slots[i] ?: continue
                if (s.item == item && s.count < item.maxStack) {
                    val space = item.maxStack - s.count
                    val toAdd = minOf(space, remaining)
                    slots[i] = s.copy(count = s.count + toAdd)
                    remaining -= toAdd
                    if (remaining <= 0) return true
                }
            }
        }
        for (i in slots.indices) {
            if (slots[i] == null) {
                val toAdd = minOf(item.maxStack, remaining)
                slots[i] = InventorySlot(item, toAdd, item.maxDurability)
                remaining -= toAdd
                if (remaining <= 0) return true
            }
        }
        return remaining < amount
    }

    fun craft(allSlots: MutableList<InventorySlot?>, recipe: CraftingRecipe): Boolean {
        if (!canCraft(allSlots, recipe)) return false
        recipe.ingredients.forEach { removeItems(allSlots, it.item, it.count) }
        addItem(allSlots, recipe.result, recipe.resultCount)
        return true
    }
}
