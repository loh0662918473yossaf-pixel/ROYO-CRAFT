package com.example.minicraft.world

import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.ItemType
import java.util.concurrent.ConcurrentHashMap

enum class ResourceRarity(val arName: String, val enName: String, val colorHex: Long) {
    COMMON("شائع", "Common", 0xFFB0BEC5),
    UNCOMMON("غير شائع", "Uncommon", 0xFF4CAF50),
    RARE("نادر", "Rare", 0xFF2FE4FF),
    EPIC("أسطوري", "Epic", 0xFFFFB733),
}

enum class DepthStrata(val arName: String, val enName: String, val arHint: String, val enHint: String, val colorHex: Long) {
    SURFACE(
        "السطح",
        "Surface",
        "الأخشاب، الحجر، الفحم، النباتات والمحاصيل.",
        "Wood, stone, surface coal, flora, and crops.",
        0xFF66C24E,
    ),
    UPPER_CAVES(
        "الكهوف العليا (Y 20–36)",
        "Upper Caves (Y 20–36)",
        "وفرة الفحم، الحديد، الحصى، والفطر المتوهج.",
        "Rich coal, iron ore, gravel, and glowing mushrooms.",
        0xFFD0AE90,
    ),
    DEEP_CAVERNS(
        "الأعماق السحيقة (Y 8–19)",
        "Deep Caverns (Y 8–19)",
        "عروق الذهب، الألماس، الزمرد، والأوبسيديان.",
        "Gold, diamond, emerald veins, and obsidian pools.",
        0xFF2FE4FF,
    ),
    BEDROCK_CORE(
        "قلب الصخر (Y 0–7)",
        "Bedrock Core (Y 0–7)",
        "أخطر طبقة: حمم بركانية، أوبسيديان، وأندر الألماس.",
        "Extreme zone: lava pockets, obsidian, and deepest diamonds.",
        0xFFFF5E1A,
    ),
}

/**
 * Resource discovery guide entry. Intentionally omits exact coordinates for fairness & exploration.
 */
data class ResourceGuideEntry(
    val id: String,
    val item: ItemType,
    val rarity: ResourceRarity,
    val arDesc: String,
    val enDesc: String,
    val biomes: List<Biome>,
    val minDepthY: Int,
    val maxDepthY: Int,
    val arToolHint: String,
    val enToolHint: String,
    val rareZoneHint: RareZoneType? = null,
) {
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.AR) arDesc else enDesc
    fun localizedToolHint(lang: AppLanguage): String = if (lang == AppLanguage.AR) arToolHint else enToolHint
    fun depthLabel(lang: AppLanguage): String =
        if (lang == AppLanguage.AR) "العمق Y: $minDepthY – $maxDepthY" else "Depth Y: $minDepthY – $maxDepthY"
}

data class DiscoveryEvent(
    val arTitle: String,
    val enTitle: String,
    val arSubtitle: String,
    val enSubtitle: String,
    val colorHex: Long,
) {
    fun toastText(lang: AppLanguage): String =
        if (lang == AppLanguage.AR) "$arTitle: $arSubtitle" else "$enTitle: $enSubtitle"
}

object ResourceCatalog {
    val entries: List<ResourceGuideEntry> = listOf(
        ResourceGuideEntry(
            id = "oak_wood",
            item = ItemType.OAK_WOOD,
            rarity = ResourceRarity.COMMON,
            arDesc = "أساس البناء وصناعة الأدوات الأولى والمشاعل.",
            enDesc = "Foundation for shelter, starter tools, and torches.",
            biomes = listOf(Biome.FOREST, Biome.PLAINS, Biome.SWAMP, Biome.SAVANNA),
            minDepthY = 23, maxDepthY = 50,
            arToolHint = "فأس أو باليد",
            enToolHint = "Axe or hand",
        ),
        ResourceGuideEntry(
            id = "coal",
            item = ItemType.COAL,
            rarity = ResourceRarity.COMMON,
            arDesc = "وقود ضروري لصناعة المشاعل وإضاءة الكهوف المظلمة.",
            enDesc = "Essential fuel for crafting torches to light deep caves.",
            biomes = listOf(Biome.MOUNTAINS, Biome.PLAINS, Biome.FOREST, Biome.SNOWY),
            minDepthY = 6, maxDepthY = 42,
            arToolHint = "معول خشبي+",
            enToolHint = "Wooden Pickaxe+",
        ),
        ResourceGuideEntry(
            id = "sand",
            item = ItemType.SAND,
            rarity = ResourceRarity.COMMON,
            arDesc = "يُصهر لصناعة الزجاج النقي وبناء المعالم الساحلية.",
            enDesc = "Used to craft clear glass and coastal builds.",
            biomes = listOf(Biome.DESERT, Biome.BEACH, Biome.RIVER),
            minDepthY = 16, maxDepthY = 34,
            arToolHint = "مجرفة",
            enToolHint = "Shovel",
        ),
        ResourceGuideEntry(
            id = "mossy_stone",
            item = ItemType.MOSSY_STONE,
            rarity = ResourceRarity.UNCOMMON,
            arDesc = "حجر أثري مكسو بالطحالب في الأطلال والمستنقعات.",
            enDesc = "Ancient moss-covered masonry from ruins and swamps.",
            biomes = listOf(Biome.SWAMP, Biome.FOREST),
            minDepthY = 18, maxDepthY = 40,
            arToolHint = "معول حجري+",
            enToolHint = "Stone Pickaxe+",
        ),
        ResourceGuideEntry(
            id = "iron",
            item = ItemType.IRON_INGOT,
            rarity = ResourceRarity.UNCOMMON,
            arDesc = "معدن متين للأدوات الحديدية والدروع القوية.",
            enDesc = "Strong metal for iron pickaxes, swords, and armor.",
            biomes = listOf(Biome.MOUNTAINS, Biome.PLAINS, Biome.FOREST, Biome.DESERT),
            minDepthY = 4, maxDepthY = 34,
            arToolHint = "معول حجري+",
            enToolHint = "Stone Pickaxe+",
        ),
        ResourceGuideEntry(
            id = "wheat",
            item = ItemType.BREAD,
            rarity = ResourceRarity.UNCOMMON,
            arDesc = "ينمو في مزارع القرى والواحات، مصدر غذاء مستدام.",
            enDesc = "Grows in village farms and oases for steady food.",
            biomes = listOf(Biome.PLAINS, Biome.DESERT, Biome.SAVANNA),
            minDepthY = 22, maxDepthY = 36,
            arToolHint = "حصاد باليد",
            enToolHint = "Harvest by hand",
            rareZoneHint = RareZoneType.ANCIENT_OASIS,
        ),
        ResourceGuideEntry(
            id = "gold",
            item = ItemType.GOLD_INGOT,
            rarity = ResourceRarity.RARE,
            arDesc = "معدن نفيس لصناعة التفاح الذهبي وزخارف المعابد.",
            enDesc = "Precious ore used for golden apples and temple trims.",
            biomes = listOf(Biome.MOUNTAINS, Biome.DESERT, Biome.FOREST),
            minDepthY = 5, maxDepthY = 20,
            arToolHint = "معول حديدي+",
            enToolHint = "Iron Pickaxe+",
        ),
        ResourceGuideEntry(
            id = "diamond",
            item = ItemType.DIAMOND,
            rarity = ResourceRarity.RARE,
            arDesc = "بلورة شديدة الصلابة لصناعة أقوى المعاول والدروع.",
            enDesc = "Ultra-hard crystal for top-tier pickaxes and armor.",
            biomes = listOf(Biome.MOUNTAINS, Biome.SNOWY, Biome.PLAINS, Biome.FOREST),
            minDepthY = 3, maxDepthY = 14,
            arToolHint = "معول حديدي+",
            enToolHint = "Iron Pickaxe+",
            rareZoneHint = RareZoneType.CRYSTAL_GROVE,
        ),
        ResourceGuideEntry(
            id = "emerald",
            item = ItemType.EMERALD,
            rarity = ResourceRarity.RARE,
            arDesc = "عملة التجارة النادرة مع القرويين وتوجد بعيداً عن البداية.",
            enDesc = "Rare trading gem found far from spawn and in shrines.",
            biomes = listOf(Biome.MOUNTAINS, Biome.FOREST, Biome.PLAINS),
            minDepthY = 3, maxDepthY = 16,
            arToolHint = "معول حديدي+",
            enToolHint = "Iron Pickaxe+",
            rareZoneHint = RareZoneType.EMERALD_SANCTUARY,
        ),
        ResourceGuideEntry(
            id = "obsidian",
            item = ItemType.OBSIDIAN,
            rarity = ResourceRarity.RARE,
            arDesc = "زجاج بركاني قاسٍ يحيط بحلبة الزعيم والفوهات العميقة.",
            enDesc = "Hard volcanic glass found near craters and boss arenas.",
            biomes = listOf(Biome.MOUNTAINS, Biome.DESERT),
            minDepthY = 4, maxDepthY = 18,
            arToolHint = "معول حديدي+",
            enToolHint = "Iron Pickaxe+",
            rareZoneHint = RareZoneType.OBSIDIAN_CRATER,
        ),
        ResourceGuideEntry(
            id = "warden_shard",
            item = ItemType.BOSS_SHARD,
            rarity = ResourceRarity.EPIC,
            arDesc = "شظية أسطورية لا تُنال إلا بعد هزيمة حارس الأوبسيديان.",
            enDesc = "Legendary relic dropped by defeating the Obsidian Warden.",
            biomes = listOf(Biome.MOUNTAINS, Biome.DESERT, Biome.PLAINS),
            minDepthY = 18, maxDepthY = 45,
            arToolHint = "نصل قوي + درع",
            enToolHint = "Strong blade & armor",
        ),
        ResourceGuideEntry(
            id = "treasure",
            item = ItemType.CHEST,
            rarity = ResourceRarity.EPIC,
            arDesc = "صناديق أثرية مخبأة في المعابد والأطلال والمناجم القديمة.",
            enDesc = "Ancient loot chests hidden in temples, ruins, and shafts.",
            biomes = listOf(Biome.DESERT, Biome.FOREST, Biome.PLAINS, Biome.SWAMP),
            minDepthY = 12, maxDepthY = 42,
            arToolHint = "فأس أو باليد",
            enToolHint = "Axe or hand",
        ),
    )

    fun entryForItem(item: ItemType): ResourceGuideEntry? = entries.firstOrNull { it.item == item }
}

class ExplorationTracker {
    val exploredChunks: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    val discoveredResources: MutableSet<ItemType> = ConcurrentHashMap.newKeySet()
    val discoveredBiomes: MutableSet<Biome> = ConcurrentHashMap.newKeySet()
    val discoveredRareZones: MutableSet<RareZoneType> = ConcurrentHashMap.newKeySet()

    @Volatile var lastBiome: Biome? = null
        private set
    @Volatile var lastRareZone: RareZoneType? = null
        private set

    fun reset() {
        exploredChunks.clear()
        discoveredResources.clear()
        discoveredBiomes.clear()
        discoveredRareZones.clear()
        lastBiome = null
        lastRareZone = null
    }

    fun markChunkExplored(cx: Int, cz: Int) {
        exploredChunks.add(Chunk.key(cx, cz))
    }

    fun isChunkExplored(cx: Int, cz: Int): Boolean = exploredChunks.contains(Chunk.key(cx, cz))

    /**
     * Marks player's current chunk and a tight 1-chunk visibility ring as explored.
     * Emits a DiscoveryEvent when entering a brand-new biome or rare zone.
     */
    fun updatePlayerPosition(
        cx: Int,
        cz: Int,
        biome: Biome,
        rareZone: RareZoneType?,
        emitBiomeChange: Boolean = true,
    ): DiscoveryEvent? {
        for (dz in -1..1) {
            for (dx in -1..1) {
                exploredChunks.add(Chunk.key(cx + dx, cz + dz))
            }
        }
        val isNewBiome = discoveredBiomes.add(biome)
        val isNewRare = rareZone != null && discoveredRareZones.add(rareZone)
        val biomeChanged = lastBiome != null && lastBiome != biome
        val enteredRare = rareZone != null && lastRareZone != rareZone
        lastBiome = biome
        lastRareZone = rareZone

        return when {
            isNewRare && rareZone != null -> DiscoveryEvent(
                arTitle = "اكتشاف منطقة نادرة!",
                enTitle = "Rare Zone Discovered!",
                arSubtitle = rareZone.arName,
                enSubtitle = rareZone.enName,
                colorHex = rareZone.colorHex,
            )
            enteredRare && rareZone != null -> DiscoveryEvent(
                arTitle = "دخلت منطقة مميزة",
                enTitle = "Entered Special Zone",
                arSubtitle = rareZone.arName,
                enSubtitle = rareZone.enName,
                colorHex = rareZone.colorHex,
            )
            emitBiomeChange && isNewBiome -> DiscoveryEvent(
                arTitle = "بيوم جديد مُكتشف",
                enTitle = "New Biome Discovered",
                arSubtitle = biome.localizedName(AppLanguage.AR),
                enSubtitle = biome.localizedName(AppLanguage.EN),
                colorHex = 0xFF39D353,
            )
            emitBiomeChange && biomeChanged -> DiscoveryEvent(
                arTitle = "المنطقة الحالية",
                enTitle = "Entered Region",
                arSubtitle = biome.localizedName(AppLanguage.AR),
                enSubtitle = biome.localizedName(AppLanguage.EN),
                colorHex = 0xFF2FE4FF,
            )
            else -> null
        }
    }

    fun recordResource(item: ItemType): DiscoveryEvent? {
        val entry = ResourceCatalog.entryForItem(item) ?: return null
        return if (discoveredResources.add(item)) {
            DiscoveryEvent(
                arTitle = "مورد مُكتشف",
                enTitle = "Resource Discovered",
                arSubtitle = item.arName,
                enSubtitle = item.enName,
                colorHex = entry.rarity.colorHex,
            )
        } else {
            null
        }
    }

    fun recordBlockMined(block: BlockType): DiscoveryEvent? {
        val mapped = when (block) {
            BlockType.CHEST -> ItemType.CHEST
            BlockType.WHEAT -> ItemType.BREAD
            else -> ItemType.fromBlock(block)
        } ?: return null
        return recordResource(mapped)
    }

    fun exploredChunkCount(): Int = exploredChunks.size
    fun discoveredResourceCount(): Int = discoveredResources.size
    fun discoveredBiomeCount(): Int = discoveredBiomes.size
    fun discoveredRareZoneCount(): Int = discoveredRareZones.size

    companion object {
        fun strataForY(y: Int): DepthStrata = when {
            y <= 7 -> DepthStrata.BEDROCK_CORE
            y <= 19 -> DepthStrata.DEEP_CAVERNS
            y <= 36 -> DepthStrata.UPPER_CAVES
            else -> DepthStrata.SURFACE
        }
    }
}
