package com.example.minicraft.game

import com.example.minicraft.core.AchievementUi
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.PlayerStatsUi
import com.example.minicraft.core.QuestProgressUi
import kotlin.random.Random

data class VillagerTrade(
    val id: String,
    val costItem: ItemType,
    val costCount: Int,
    val rewardItem: ItemType,
    val rewardCount: Int,
    val xpReward: Int = 8,
)

data class QuestDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val target: Int,
    val progressSelector: (PlayerStatsUi) -> Int,
    val rewardItem: ItemType,
    val rewardCount: Int,
    val rewardXp: Int,
)

data class AchievementDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val condition: (PlayerStatsUi) -> Boolean,
)

object ProgressionSystem {
    val villagerTrades: List<VillagerTrade> = listOf(
        VillagerTrade("t_bread", ItemType.EMERALD, 1, ItemType.BREAD, 4, 6),
        VillagerTrade("t_seeds", ItemType.EMERALD, 1, ItemType.SEEDS, 6, 4),
        VillagerTrade("t_sell_wheat_seeds", ItemType.SEEDS, 6, ItemType.EMERALD, 1, 8),
        VillagerTrade("t_iron", ItemType.EMERALD, 2, ItemType.IRON_INGOT, 4, 10),
        VillagerTrade("t_gold_apple", ItemType.EMERALD, 3, ItemType.GOLDEN_APPLE, 1, 14),
        VillagerTrade("t_diamond", ItemType.EMERALD, 5, ItemType.DIAMOND, 2, 18),
        VillagerTrade("t_obsidian", ItemType.EMERALD, 4, ItemType.OBSIDIAN, 4, 15),
        VillagerTrade("t_boss_altar", ItemType.EMERALD, 6, ItemType.BOSS_ALTAR, 1, 25),
        VillagerTrade("t_sell_gold", ItemType.GOLD_INGOT, 3, ItemType.EMERALD, 2, 10),
    )

    val quests: List<QuestDef> = listOf(
        QuestDef("q_mine_20", "عامل المنجم: اكسر 20 مكعباً", "Miner: Break 20 blocks", 20, { it.blocksMined }, ItemType.IRON_INGOT, 4, 30),
        QuestDef("q_build_20", "المعماري: ضع 20 مكعباً", "Builder: Place 20 blocks", 20, { it.blocksPlaced }, ItemType.TORCH, 8, 25),
        QuestDef("q_craft_5", "الصانع: اصنع 5 عناصر", "Crafter: Craft 5 items", 5, { it.itemsCrafted }, ItemType.EMERALD, 2, 35),
        QuestDef("q_farm_4", "المزارع: احصد 4 محاصيل قمح", "Farmer: Harvest 4 wheat crops", 4, { it.cropsHarvested }, ItemType.BREAD, 4, 30),
        QuestDef("q_fish_2", "الصياد: اصطد سمكتين", "Angler: Catch 2 fish", 2, { it.fishCaught }, ItemType.EMERALD, 2, 30),
        QuestDef("q_treasure_1", "صائد الكنوز: افتح صندوق كنز", "Treasure Hunter: Loot 1 chest", 1, { it.treasuresFound }, ItemType.GOLDEN_APPLE, 2, 45),
        QuestDef("q_trade_2", "التاجر: أتمم صفقتين مع قروي", "Merchant: Complete 2 trades", 2, { it.tradesCompleted }, ItemType.DIAMOND, 2, 45),
        QuestDef("q_enchant_1", "الساحر: طوّر أداة بطاولة السحر", "Enchanter: Enchant 1 item", 1, { it.enchantmentsApplied }, ItemType.EMERALD, 4, 50),
        QuestDef("q_hunt_3", "المحارب: اهزم 3 كائنات", "Warrior: Defeat 3 creatures", 3, { it.creaturesDefeated }, ItemType.IRON_ARMOR, 1, 50),
        QuestDef("q_boss_1", "قاتل الزعماء: اهزم حارس الأوبسيديان", "Boss Slayer: Defeat Obsidian Warden", 1, { it.bossesDefeated }, ItemType.OBSIDIAN_BLADE, 1, 120),
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("a_first_break", "الضربة الأولى", "First Strike", "اكسر أول مكعب في العالم", "Mine your first block") { it.blocksMined >= 1 },
        AchievementDef("a_builder", "بنّاء محترف", "Master Builder", "ضع 50 مكعباً", "Place 50 blocks") { it.blocksPlaced >= 50 },
        AchievementDef("a_miner_pro", "خبير المناجم", "Deep Miner", "اكسر 100 مكعب", "Mine 100 blocks") { it.blocksMined >= 100 },
        AchievementDef("a_crafter", "حرفي ماهر", "Artisan", "اصنع 10 عناصر", "Craft 10 items") { it.itemsCrafted >= 10 },
        AchievementDef("a_farmer", "حصاد وفير", "Bountiful Harvest", "احصد 6 محاصيل", "Harvest 6 crops") { it.cropsHarvested >= 6 },
        AchievementDef("a_angler", "صياد البحر", "Ocean Angler", "اصطد 3 أسماك", "Catch 3 fish") { it.fishCaught >= 3 },
        AchievementDef("a_treasure", "مكتشف الكنوز", "Treasure Seeker", "افتح صندوق كنز", "Open a treasure chest") { it.treasuresFound >= 1 },
        AchievementDef("a_merchant", "تاجر القرية", "Village Merchant", "أتمم صفقة مع قروي", "Trade with a villager") { it.tradesCompleted >= 1 },
        AchievementDef("a_enchanter", "قوة السحر", "Arcane Touch", "طوّر أداة أو سلاحاً", "Enchant an item") { it.enchantmentsApplied >= 1 },
        AchievementDef("a_slayer", "حامي العالم", "World Defender", "اهزم 5 كائنات", "Defeat 5 creatures") { it.creaturesDefeated >= 5 },
        AchievementDef("a_warden", "قاهر الأوبسيديان", "Warden Vanquisher", "اهزم حارس الأوبسيديان", "Defeat the Obsidian Warden") { it.bossesDefeated >= 1 },
        AchievementDef("a_explorer", "مستكشف مثابر", "Dedicated Explorer", "العب لمدة 10 دقائق", "Play for 10 minutes") { it.playTimeSeconds >= 600L },
    )

    fun buildQuestStates(stats: PlayerStatsUi, claimed: Set<String>): List<QuestProgressUi> =
        quests.map { def ->
            val prog = def.progressSelector(stats).coerceAtMost(def.target)
            QuestProgressUi(
                id = def.id,
                titleAr = def.titleAr,
                titleEn = def.titleEn,
                progress = prog,
                target = def.target,
                rewardItem = def.rewardItem,
                rewardCount = def.rewardCount,
                rewardXp = def.rewardXp,
                completed = prog >= def.target,
                claimed = claimed.contains(def.id),
            )
        }

    fun buildAchievementStates(stats: PlayerStatsUi, unlocked: Set<String>): List<AchievementUi> =
        achievements.map { def ->
            val isUnlocked = unlocked.contains(def.id) || def.condition(stats)
            AchievementUi(
                id = def.id,
                titleAr = def.titleAr,
                titleEn = def.titleEn,
                descAr = def.descAr,
                descEn = def.descEn,
                unlocked = isUnlocked,
            )
        }

    fun executeTrade(slots: MutableList<InventorySlot?>, trade: VillagerTrade): Boolean {
        if (CraftingSystem.countItem(slots, trade.costItem) < trade.costCount) return false
        CraftingSystem.removeItems(slots, trade.costItem, trade.costCount)
        CraftingSystem.addItem(slots, trade.rewardItem, trade.rewardCount)
        return true
    }

    /**
     * Costs (nextLevel * 1) XP levels to enchant a tool, weapon, or armor up to +3.
     */
    fun canEnchant(slot: InventorySlot?, playerLevel: Int): Boolean {
        if (slot == null) return false
        val enchantable = slot.isTool || slot.item.isArmor
        if (!enchantable || slot.enchantLevel >= 3) return false
        val cost = slot.enchantLevel + 1
        return playerLevel >= cost
    }

    fun enchantCost(slot: InventorySlot?): Int = (slot?.enchantLevel ?: 0) + 1

    fun rollTreasureLoot(rng: Random = Random.Default): List<Pair<ItemType, Int>> {
        val pool = listOf(
            ItemType.EMERALD to (2 + rng.nextInt(3)),
            ItemType.GOLD_INGOT to (2 + rng.nextInt(4)),
            ItemType.DIAMOND to (1 + rng.nextInt(2)),
            ItemType.IRON_INGOT to (3 + rng.nextInt(4)),
            ItemType.GOLDEN_APPLE to 1,
            ItemType.BREAD to 3,
            ItemType.SEEDS to 5,
            ItemType.OBSIDIAN to 2,
        )
        return pool.shuffled(rng).take(3)
    }
}
