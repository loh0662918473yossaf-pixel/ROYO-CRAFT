package com.example.minicraft.core

/**
 * Physical surface response class used by the OpenGL ES 2.0 material shader so
 * stone, wood, foliage, glass, water, crystal, metal, and emissive blocks look distinct.
 */
enum class MaterialClass(val code: Float) {
    MATTE(0f),      // Dirt, stone, sand, gravel, snow
    WOOD(1f),       // Oak logs, planks, chest, farmland
    FOLIAGE(2f),    // Leaves, tall grass, flowers, shrub, kelp, wheat (wind sway!)
    GLASS(3f),      // Glass, ice (crisp specular & sky reflection, NO water waves!)
    WATER(4f),      // Animated multi-wave water with Fresnel & caustics
    CRYSTAL(5f),    // Diamond/Emerald ore, enchanting table, obsidian
    METAL(6f),      // Gold block, gold/iron ore
    EMISSIVE(7f),   // Lava, torch, boss altar
}

/**
 * Texture Atlas grid is 16x16 tiles (1024x1024 px total, 64x64 px per tile).
 * Tiles 0..25, crack overlays 32..37, Phase 2 tiles 26..31 & 38..41,
 * Phase 3 living-world botanical tiles 42..47, V7 biome/castle/portal tiles 48..55.
 */
enum class BlockType(
    val id: Byte,
    val arName: String,
    val enName: String,
    val breakTime: Float,
    val preferredTool: ToolKind,
    val requiredTier: Int,
    val isSolid: Boolean,
    val isTransparent: Boolean,
    val isLiquid: Boolean,
    val emitsLight: Boolean,
    val soundGroup: SoundGroup,
    val topTile: Int,
    val sideTile: Int,
    val bottomTile: Int,
    val previewColor: Long,
    val materialClass: MaterialClass = MaterialClass.MATTE,
    val isCrossPlant: Boolean = false,
) {
    AIR(0, "هواء", "Air", 0f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.DIRT, 0, 0, 0, 0x00000000),
    GRASS(1, "مكعب عشب", "Grass Block", 0.55f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.GRASS, 0, 1, 2, 0xFF56B847, MaterialClass.MATTE),
    DIRT(2, "تراب", "Dirt", 0.45f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.DIRT, 2, 2, 2, 0xFF8C5B35, MaterialClass.MATTE),
    STONE(3, "حجر", "Stone", 1.8f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 3, 3, 3, 0xFF7D858C, MaterialClass.MATTE),
    COBBLESTONE(4, "حجر مرصوف", "Cobblestone", 2.0f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 4, 4, 4, 0xFF6B7178, MaterialClass.MATTE),
    SAND(5, "رمل", "Sand", 0.4f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.SAND, 5, 5, 5, 0xFFE3CA86, MaterialClass.MATTE),
    GRAVEL(6, "حصى", "Gravel", 0.5f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.SAND, 6, 6, 6, 0xFF938D89, MaterialClass.MATTE),
    OAK_WOOD(7, "خشب البلوط", "Oak Wood", 1.2f, ToolKind.AXE, 0, true, false, false, false, SoundGroup.WOOD, 8, 7, 8, 0xFF7A5332, MaterialClass.WOOD),
    LEAVES(8, "أوراق شجر", "Leaves", 0.25f, ToolKind.AXE, 0, true, true, false, false, SoundGroup.GRASS, 9, 9, 9, 0xFF2F8A41, MaterialClass.FOLIAGE),
    GLASS(9, "زجاج", "Glass", 0.3f, ToolKind.PICKAXE, 0, true, true, false, false, SoundGroup.GLASS, 10, 10, 10, 0xFFB8E8F5, MaterialClass.GLASS),
    BRICKS(10, "طوب", "Bricks", 2.1f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 11, 11, 11, 0xFFB35340, MaterialClass.MATTE),
    PLANKS(11, "ألواح خشب", "Planks", 1.0f, ToolKind.AXE, 0, true, false, false, false, SoundGroup.WOOD, 12, 12, 12, 0xFFC89B62, MaterialClass.WOOD),
    BEDROCK(12, "صخر القاع", "Bedrock", -1f, ToolKind.NONE, 99, true, false, false, false, SoundGroup.STONE, 13, 13, 13, 0xFF333940, MaterialClass.MATTE),
    WATER(13, "ماء", "Water", -1f, ToolKind.NONE, 99, false, true, true, false, SoundGroup.WATER, 14, 14, 14, 0xAA2389DA, MaterialClass.WATER),
    LAVA(14, "حمم بركانية", "Lava", -1f, ToolKind.NONE, 99, false, true, true, true, SoundGroup.LAVA, 15, 15, 15, 0xFFFF5E1A, MaterialClass.EMISSIVE),
    COAL_ORE(15, "خام الفحم", "Coal Ore", 2.2f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 16, 16, 16, 0xFF3D4145, MaterialClass.MATTE),
    IRON_ORE(16, "خام الحديد", "Iron Ore", 2.6f, ToolKind.PICKAXE, 2, true, false, false, false, SoundGroup.STONE, 17, 17, 17, 0xFFD0AE90, MaterialClass.METAL),
    GOLD_ORE(17, "خام الذهب", "Gold Ore", 3.0f, ToolKind.PICKAXE, 3, true, false, false, false, SoundGroup.STONE, 18, 18, 18, 0xFFF7C948, MaterialClass.METAL),
    DIAMOND_ORE(18, "خام الألماس", "Diamond Ore", 3.6f, ToolKind.PICKAXE, 3, true, false, false, true, SoundGroup.STONE, 19, 19, 19, 0xFF2FE4FF, MaterialClass.CRYSTAL),
    EMERALD_ORE(19, "خام الزمرد", "Emerald Ore", 3.8f, ToolKind.PICKAXE, 3, true, false, false, true, SoundGroup.STONE, 20, 20, 20, 0xFF39D353, MaterialClass.CRYSTAL),
    SNOW(20, "ثلج", "Snow", 0.35f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.SNOW, 21, 21, 21, 0xFFEFF6FA, MaterialClass.MATTE),
    ICE(21, "جليد", "Ice", 0.45f, ToolKind.PICKAXE, 0, true, true, false, false, SoundGroup.GLASS, 22, 22, 22, 0xFF8CD3F2, MaterialClass.GLASS),
    CACTUS(22, "صبار", "Cactus", 0.45f, ToolKind.AXE, 0, true, false, false, false, SoundGroup.GRASS, 24, 23, 24, 0xFF2D7D3E, MaterialClass.MATTE),
    TORCH(23, "مشعل", "Torch", 0.1f, ToolKind.NONE, 0, false, true, false, true, SoundGroup.WOOD, 25, 25, 25, 0xFFFFB733, MaterialClass.EMISSIVE),

    // Phase 2 Structure, Farming, Treasure, Enchanting & Boss blocks
    CHEST(24, "صندوق كنز", "Treasure Chest", 1.1f, ToolKind.AXE, 0, true, false, false, true, SoundGroup.WOOD, 27, 26, 27, 0xFFD99A3B, MaterialClass.WOOD),
    FARMLAND(25, "أرض زراعية", "Farmland", 0.45f, ToolKind.SHOVEL, 0, true, false, false, false, SoundGroup.DIRT, 28, 2, 2, 0xFF5D3A1E, MaterialClass.MATTE),
    WHEAT(26, "قمح ناضج", "Wheat Crop", 0.18f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 29, 29, 29, 0xFFF2C94C, MaterialClass.FOLIAGE, isCrossPlant = true),
    ENCHANT_TABLE(27, "طاولة السحر", "Enchanting Table", 2.4f, ToolKind.PICKAXE, 2, true, false, false, true, SoundGroup.STONE, 30, 31, 38, 0xFF9B51E0, MaterialClass.CRYSTAL),
    OBSIDIAN(28, "أوبسيديان", "Obsidian", 4.8f, ToolKind.PICKAXE, 3, true, false, false, false, SoundGroup.STONE, 38, 38, 38, 0xFF2B1C3D, MaterialClass.CRYSTAL),
    GOLD_BLOCK(29, "مكعب ذهب", "Gold Block", 2.4f, ToolKind.PICKAXE, 2, true, false, false, true, SoundGroup.STONE, 39, 39, 39, 0xFFFFD54F, MaterialClass.METAL),
    MOSSY_STONE(30, "حجر مطحلب", "Mossy Stone", 1.9f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 40, 40, 40, 0xFF5A785A, MaterialClass.MATTE),
    BOSS_ALTAR(31, "مذبح الزعيم", "Boss Altar", 3.5f, ToolKind.PICKAXE, 2, true, false, false, true, SoundGroup.STONE, 41, 41, 38, 0xFFFF2E63, MaterialClass.EMISSIVE),

    // Phase 3 Living World Flora (cross-quad alpha cutout + wind sway!)
    TALL_GRASS(32, "عشب طويل", "Tall Grass", 0.08f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 42, 42, 42, 0xFF66C24E, MaterialClass.FOLIAGE, isCrossPlant = true),
    FLOWER_RED(33, "زهرة حمراء", "Red Poppy", 0.08f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 43, 43, 43, 0xFFE53935, MaterialClass.FOLIAGE, isCrossPlant = true),
    FLOWER_YELLOW(34, "زهرة صفراء", "Golden Flower", 0.08f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 44, 44, 44, 0xFFFDD835, MaterialClass.FOLIAGE, isCrossPlant = true),
    SHRUB(35, "شجيرة صحراوية", "Dry Shrub", 0.12f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 45, 45, 45, 0xFF8C7346, MaterialClass.FOLIAGE, isCrossPlant = true),
    MUSHROOM(36, "فطر الكهف", "Glow Mushroom", 0.10f, ToolKind.NONE, 0, false, true, false, true, SoundGroup.GRASS, 46, 46, 46, 0xFF7CE8FF, MaterialClass.EMISSIVE, isCrossPlant = true),
    KELP(37, "أعشاب مائية", "Aquatic Kelp", 0.12f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.WATER, 47, 47, 47, 0xFF1F9D6E, MaterialClass.FOLIAGE, isCrossPlant = true),

    // V7 Cherry Blossom Grove, Medieval Castle & Glowing Portal
    CHERRY_WOOD(38, "خشب الكرز", "Cherry Wood", 1.2f, ToolKind.AXE, 0, true, false, false, false, SoundGroup.WOOD, 49, 48, 49, 0xFF42222B, MaterialClass.WOOD),
    CHERRY_LEAVES(39, "أوراق الكرز", "Cherry Leaves", 0.25f, ToolKind.AXE, 0, true, true, false, false, SoundGroup.GRASS, 50, 50, 50, 0xFFF48FB1, MaterialClass.FOLIAGE),
    PINK_PETALS(40, "بتلات الكرز", "Pink Petals", 0.08f, ToolKind.NONE, 0, false, true, false, false, SoundGroup.GRASS, 51, 51, 51, 0xFFFFB2D0, MaterialClass.FOLIAGE, isCrossPlant = true),
    PORTAL_BLOCK(41, "طاقة البوابة", "Portal Core", -1f, ToolKind.NONE, 99, false, true, false, true, SoundGroup.GLASS, 53, 53, 53, 0xFFC04DFF, MaterialClass.EMISSIVE),
    CASTLE_STONE(42, "حجر القلعة", "Castle Stone", 2.2f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 54, 54, 54, 0xFF8A929A, MaterialClass.MATTE),
    CASTLE_ROOF(43, "سقف القلعة", "Slate Roof", 2.0f, ToolKind.PICKAXE, 1, true, false, false, false, SoundGroup.STONE, 55, 55, 55, 0xFF3E4A59, MaterialClass.MATTE),
    ;

    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.AR) arName else enName

    companion object {
        private val BY_ID = entries.associateBy { it.id }
        fun fromId(id: Byte): BlockType = BY_ID[id] ?: AIR
    }
}

enum class ItemType(
    val arName: String,
    val enName: String,
    val blockType: BlockType? = null,
    val toolKind: ToolKind = ToolKind.NONE,
    val toolTier: Int = 0,
    val maxDurability: Int = 0,
    val maxStack: Int = 64,
    val attackDamage: Float = 2f,
    val miningSpeed: Float = 1f,
    val foodRestore: Float = 0f,
    val armorValue: Float = 0f,
    val colorHex: Long = 0xFFFFFFFF,
    val shortBadge: String = "",
) {
    // Blocks
    GRASS("مكعب عشب", "Grass Block", BlockType.GRASS, colorHex = 0xFF56B847),
    DIRT("تراب", "Dirt", BlockType.DIRT, colorHex = 0xFF8C5B35),
    STONE("حجر", "Stone", BlockType.STONE, colorHex = 0xFF7D858C),
    COBBLESTONE("حجر مرصوف", "Cobblestone", BlockType.COBBLESTONE, colorHex = 0xFF6B7178),
    SAND("رمل", "Sand", BlockType.SAND, colorHex = 0xFFE3CA86),
    GRAVEL("حصى", "Gravel", BlockType.GRAVEL, colorHex = 0xFF938D89),
    OAK_WOOD("خشب البلوط", "Oak Wood", BlockType.OAK_WOOD, colorHex = 0xFF7A5332),
    LEAVES("أوراق شجر", "Leaves", BlockType.LEAVES, colorHex = 0xFF2F8A41),
    GLASS("زجاج", "Glass", BlockType.GLASS, colorHex = 0xFFB8E8F5),
    BRICKS("طوب", "Bricks", BlockType.BRICKS, colorHex = 0xFFB35340),
    PLANKS("ألواح خشب", "Planks", BlockType.PLANKS, colorHex = 0xFFC89B62),
    BEDROCK("صخر القاع", "Bedrock", BlockType.BEDROCK, colorHex = 0xFF333940),
    WATER("ماء", "Water", BlockType.WATER, colorHex = 0xFF2389DA),
    LAVA("حمم", "Lava", BlockType.LAVA, colorHex = 0xFFFF5E1A),
    COAL_ORE("خام الفحم", "Coal Ore", BlockType.COAL_ORE, colorHex = 0xFF3D4145),
    IRON_ORE("خام الحديد", "Iron Ore", BlockType.IRON_ORE, colorHex = 0xFFD0AE90),
    GOLD_ORE("خام الذهب", "Gold Ore", BlockType.GOLD_ORE, colorHex = 0xFFF7C948),
    DIAMOND_ORE("خام الألماس", "Diamond Ore", BlockType.DIAMOND_ORE, colorHex = 0xFF2FE4FF),
    EMERALD_ORE("خام الزمرد", "Emerald Ore", BlockType.EMERALD_ORE, colorHex = 0xFF39D353),
    SNOW("ثلج", "Snow", BlockType.SNOW, colorHex = 0xFFEFF6FA),
    ICE("جليد", "Ice", BlockType.ICE, colorHex = 0xFF8CD3F2),
    CACTUS("صبار", "Cactus", BlockType.CACTUS, colorHex = 0xFF2D7D3E),
    TORCH("مشعل", "Torch", BlockType.TORCH, colorHex = 0xFFFFB733),
    CHEST("صندوق كنز", "Treasure Chest", BlockType.CHEST, colorHex = 0xFFD99A3B),
    ENCHANT_TABLE("طاولة السحر", "Enchanting Table", BlockType.ENCHANT_TABLE, colorHex = 0xFF9B51E0),
    OBSIDIAN("أوبسيديان", "Obsidian", BlockType.OBSIDIAN, colorHex = 0xFF3D255E),
    GOLD_BLOCK("مكعب ذهب", "Gold Block", BlockType.GOLD_BLOCK, colorHex = 0xFFFFD54F),
    MOSSY_STONE("حجر مطحلب", "Mossy Stone", BlockType.MOSSY_STONE, colorHex = 0xFF5A785A),
    BOSS_ALTAR("مذبح الزعيم", "Boss Altar", BlockType.BOSS_ALTAR, colorHex = 0xFFFF2E63),
    CHERRY_WOOD("خشب الكرز", "Cherry Wood", BlockType.CHERRY_WOOD, colorHex = 0xFF42222B),
    CHERRY_LEAVES("أوراق الكرز", "Cherry Leaves", BlockType.CHERRY_LEAVES, colorHex = 0xFFF48FB1),
    PINK_PETALS("بتلات الكرز", "Pink Petals", BlockType.PINK_PETALS, colorHex = 0xFFFFB2D0),
    PORTAL_BLOCK("طاقة البوابة", "Portal Core", BlockType.PORTAL_BLOCK, colorHex = 0xFFC04DFF),
    CASTLE_STONE("حجر القلعة", "Castle Stone", BlockType.CASTLE_STONE, colorHex = 0xFF8A929A),
    CASTLE_ROOF("سقف القلعة", "Slate Roof", BlockType.CASTLE_ROOF, colorHex = 0xFF3E4A59),

    // Tools & Weapons
    WOODEN_PICKAXE("معول خشبي", "Wooden Pickaxe", toolKind = ToolKind.PICKAXE, toolTier = 1, maxDurability = 60, maxStack = 1, attackDamage = 3f, miningSpeed = 2.2f, colorHex = 0xFFC89B62, shortBadge = "P1"),
    STONE_PICKAXE("معول حجري", "Stone Pickaxe", toolKind = ToolKind.PICKAXE, toolTier = 2, maxDurability = 132, maxStack = 1, attackDamage = 4f, miningSpeed = 3.8f, colorHex = 0xFF9AA3AB, shortBadge = "P2"),
    IRON_PICKAXE("معول حديدي", "Iron Pickaxe", toolKind = ToolKind.PICKAXE, toolTier = 3, maxDurability = 250, maxStack = 1, attackDamage = 5f, miningSpeed = 5.8f, colorHex = 0xFFE0E6EC, shortBadge = "P3"),
    DIAMOND_PICKAXE("معول ألماس", "Diamond Pickaxe", toolKind = ToolKind.PICKAXE, toolTier = 4, maxDurability = 1200, maxStack = 1, attackDamage = 6f, miningSpeed = 8.5f, colorHex = 0xFF2FE4FF, shortBadge = "P4"),
    AXE("فأس", "Axe", toolKind = ToolKind.AXE, toolTier = 2, maxDurability = 180, maxStack = 1, attackDamage = 6f, miningSpeed = 4.5f, colorHex = 0xFFD0AE90, shortBadge = "AX"),
    SHOVEL("مجرفة", "Shovel", toolKind = ToolKind.SHOVEL, toolTier = 2, maxDurability = 180, maxStack = 1, attackDamage = 3.5f, miningSpeed = 4.5f, colorHex = 0xFFB0BEC5, shortBadge = "SH"),
    HOE("معزقة زراعة", "Farming Hoe", toolKind = ToolKind.HOE, toolTier = 2, maxDurability = 140, maxStack = 1, attackDamage = 2.5f, miningSpeed = 3f, colorHex = 0xFF81C784, shortBadge = "HO"),
    SWORD("سيف", "Sword", toolKind = ToolKind.SWORD, toolTier = 3, maxDurability = 300, maxStack = 1, attackDamage = 8f, miningSpeed = 1.6f, colorHex = 0xFF6CE5FF, shortBadge = "SW"),
    OBSIDIAN_BLADE("نصل الأوبسيديان", "Obsidian Blade", toolKind = ToolKind.SWORD, toolTier = 4, maxDurability = 1800, maxStack = 1, attackDamage = 15f, miningSpeed = 2.2f, colorHex = 0xFFFF2E63, shortBadge = "OB"),
    BOW("قوس", "Bow", toolKind = ToolKind.BOW, toolTier = 2, maxDurability = 220, maxStack = 1, attackDamage = 7f, miningSpeed = 1f, colorHex = 0xFFBC8A5F, shortBadge = "BW"),
    FISHING_ROD("صنارة صيد", "Fishing Rod", toolKind = ToolKind.FISHING_ROD, toolTier = 1, maxDurability = 80, maxStack = 1, attackDamage = 2f, miningSpeed = 1f, colorHex = 0xFF9C7850, shortBadge = "RD"),

    // Materials & Resources
    STICK("عصا", "Stick", colorHex = 0xFF9C7248, shortBadge = "ST"),
    COAL("فحم", "Coal", colorHex = 0xFF2E3136, shortBadge = "CL"),
    IRON_INGOT("سبيكة حديد", "Iron Ingot", colorHex = 0xFFDDE3EA, shortBadge = "IR"),
    GOLD_INGOT("سبيكة ذهب", "Gold Ingot", colorHex = 0xFFF7C948, shortBadge = "AU"),
    DIAMOND("ألماس", "Diamond", colorHex = 0xFF2FE4FF, shortBadge = "DM"),
    EMERALD("زمرد", "Emerald", colorHex = 0xFF39D353, shortBadge = "EM"),
    BOSS_SHARD("شظية الزعيم", "Warden Shard", colorHex = 0xFFFF2E63, shortBadge = "WS"),
    SEEDS("بذور قمح", "Wheat Seeds", colorHex = 0xFF9CCC65, shortBadge = "SD"),
    ARROW("سهم", "Arrow", colorHex = 0xFFE5DFD3, shortBadge = "AR"),
    LEATHER("جلد", "Leather", colorHex = 0xFF9B5A2D, shortBadge = "LT"),
    WOOL("صوف", "Wool", colorHex = 0xFFF1F5F8, shortBadge = "WL"),
    FEATHER("ريشة", "Feather", colorHex = 0xFFE8EEF2, shortBadge = "FT"),
    BONE("عظم", "Bone", colorHex = 0xFFEFE9DC, shortBadge = "BN"),

    // Food
    APPLE("تفاحة", "Apple", foodRestore = 5f, colorHex = 0xFFE53935, shortBadge = "AP"),
    GOLDEN_APPLE("تفاحة ذهبية", "Golden Apple", foodRestore = 12f, colorHex = 0xFFFFD54F, shortBadge = "GA"),
    BREAD("خبز طازج", "Bread", foodRestore = 7f, colorHex = 0xFFD4A373, shortBadge = "BR"),
    RAW_BEEF("لحم نيء", "Raw Beef", foodRestore = 3f, colorHex = 0xFFC94B4B, shortBadge = "BF"),
    COOKED_BEEF("لحم مشوي", "Cooked Steak", foodRestore = 8f, colorHex = 0xFF7B3F24, shortBadge = "SK"),
    FISH("سمكة", "Fresh Fish", foodRestore = 6f, colorHex = 0xFF4FC3F7, shortBadge = "FS"),

    // Armor
    LEATHER_ARMOR("درع جلدي", "Leather Armor", maxStack = 1, armorValue = 6f, colorHex = 0xFFA36234, shortBadge = "A1"),
    IRON_ARMOR("درع حديدي", "Iron Armor", maxStack = 1, armorValue = 12f, colorHex = 0xFFD5DCE3, shortBadge = "A2"),
    DIAMOND_ARMOR("درع ألماس", "Diamond Armor", maxStack = 1, armorValue = 18f, colorHex = 0xFF2FE4FF, shortBadge = "A3"),
    WARDEN_ARMOR("درع الأوبسيديان", "Warden Armor", maxStack = 1, armorValue = 20f, colorHex = 0xFFFF2E63, shortBadge = "A4"),
    ;

    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.AR) arName else enName
    val isBlock: Boolean get() = blockType != null
    val isFood: Boolean get() = foodRestore > 0f
    val isArmor: Boolean get() = armorValue > 0f

    companion object {
        fun fromBlock(block: BlockType): ItemType? = when (block) {
            BlockType.AIR, BlockType.WATER, BlockType.LAVA -> null
            BlockType.STONE -> COBBLESTONE
            BlockType.COAL_ORE -> COAL
            BlockType.IRON_ORE -> IRON_INGOT
            BlockType.GOLD_ORE -> GOLD_INGOT
            BlockType.DIAMOND_ORE -> DIAMOND
            BlockType.EMERALD_ORE -> EMERALD
            BlockType.FARMLAND -> DIRT
            BlockType.WHEAT, BlockType.TALL_GRASS -> SEEDS
            BlockType.FLOWER_RED, BlockType.FLOWER_YELLOW -> SEEDS
            BlockType.MUSHROOM -> APPLE
            BlockType.SHRUB -> STICK
            BlockType.KELP -> null
            BlockType.LEAVES, BlockType.CHERRY_LEAVES -> null
            BlockType.PORTAL_BLOCK -> null
            else -> entries.firstOrNull { it.blockType == block }
        }
    }
}
