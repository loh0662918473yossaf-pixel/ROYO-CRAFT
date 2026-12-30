package com.example.minicraft.core

enum class AppLanguage {
    AR, EN;

    val isRtl: Boolean get() = this == AR
    val displayName: String get() = if (this == AR) "العربية" else "English"
}

data class LocalizedText(
    val ar: String,
    val en: String,
) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.AR) ar else en
}

object Strings {
    // Core Navigation
    fun play(l: AppLanguage) = LocalizedText("لعب", "PLAY").get(l)
    fun singlePlayer(l: AppLanguage) = LocalizedText("لعب فردي", "SINGLE PLAYER").get(l)
    fun multiplayer(l: AppLanguage) = LocalizedText("لعب جماعي", "MULTIPLAYER").get(l)
    fun cloudGaming(l: AppLanguage) = LocalizedText("اللعب السحابي", "CLOUD GAMING").get(l)
    fun updates(l: AppLanguage) = LocalizedText("التحديثات", "UPDATES").get(l)
    fun achievements(l: AppLanguage) = LocalizedText("الإنجازات", "ACHIEVEMENTS").get(l)
    fun worlds(l: AppLanguage) = LocalizedText("العوالم", "WORLDS").get(l)
    fun settings(l: AppLanguage) = LocalizedText("الإعدادات", "SETTINGS").get(l)
    fun about(l: AppLanguage) = LocalizedText("حول اللعبة", "ABOUT").get(l)
    fun lockedBadge(l: AppLanguage) = LocalizedText("قيد التطوير", "SOON").get(l)
    fun comingSoon(l: AppLanguage) = LocalizedText("قريباً — قيد التطوير", "COMING SOON — UNDER DEVELOPMENT").get(l)

    // World creation & management
    fun newWorld(l: AppLanguage) = LocalizedText("عالم جديد", "New World").get(l)
    fun createWorld(l: AppLanguage) = LocalizedText("إنشاء العالم", "Create World").get(l)
    fun worldName(l: AppLanguage) = LocalizedText("اسم العالم", "World Name").get(l)
    fun seedLabel(l: AppLanguage) = LocalizedText("بذرة العالم (Seed)", "World Seed").get(l)
    fun randomSeed(l: AppLanguage) = LocalizedText("بذرة عشوائية", "Random").get(l)
    fun gameMode(l: AppLanguage) = LocalizedText("نمط اللعب", "Game Mode").get(l)
    fun survival(l: AppLanguage) = LocalizedText("بقاء", "SURVIVAL").get(l)
    fun creative(l: AppLanguage) = LocalizedText("إبداعي", "CREATIVE").get(l)
    fun hardcore(l: AppLanguage) = LocalizedText("صعب جداً", "HARDCORE").get(l)
    fun survivalDesc(l: AppLanguage) = LocalizedText(
        "جمع الموارد، البقاء، التصنيع، التجارة، والزعماء.",
        "Gather resources, survive, craft, trade, and defeat bosses."
    ).get(l)
    fun creativeDesc(l: AppLanguage) = LocalizedText(
        "موارد غير محدودة، طيران، وبناء حر.",
        "Unlimited resources, flight, and free building."
    ).get(l)
    fun hardcoreDesc(l: AppLanguage) = LocalizedText(
        "تحدٍ مرتفع وموارد محدودة وبقاء شرس.",
        "High challenge, fierce mobs, tougher survival."
    ).get(l)
    fun loadWorld(l: AppLanguage) = LocalizedText("دخول العالم", "Play").get(l)
    fun deleteWorld(l: AppLanguage) = LocalizedText("حذف", "Delete").get(l)
    fun backups(l: AppLanguage) = LocalizedText("النسخ الاحتياطية", "Backups").get(l)
    fun createBackup(l: AppLanguage) = LocalizedText("إنشاء نسخة احتياطية", "Create Backup").get(l)
    fun restore(l: AppLanguage) = LocalizedText("استعادة", "Restore").get(l)
    fun noBackupsYet(l: AppLanguage) = LocalizedText(
        "لا توجد نسخ احتياطية لهذا العالم بعد.",
        "No backups for this world yet."
    ).get(l)
    fun backupCreated(l: AppLanguage) = LocalizedText("تم إنشاء نسخة احتياطية آمنة ✓", "Verified backup created ✓").get(l)
    fun backupRestored(l: AppLanguage) = LocalizedText("تمت استعادة النسخة الاحتياطية ✓", "Backup restored ✓").get(l)
    fun backupFailed(l: AppLanguage) = LocalizedText("تعذر التحقق من سلامة النسخة!", "Backup integrity check failed!").get(l)
    fun noWorldsYet(l: AppLanguage) = LocalizedText(
        "لا توجد عوالم محفوظة بعد. أنشئ عالمك الأول الآن!",
        "No saved worlds yet. Create your first world!"
    ).get(l)

    // Common Actions
    fun cancel(l: AppLanguage) = LocalizedText("إلغاء", "Cancel").get(l)
    fun confirm(l: AppLanguage) = LocalizedText("تأكيد", "Confirm").get(l)
    fun back(l: AppLanguage) = LocalizedText("رجوع", "Back").get(l)
    fun save(l: AppLanguage) = LocalizedText("حفظ", "Save").get(l)
    fun reset(l: AppLanguage) = LocalizedText("إعادة ضبط", "Reset").get(l)
    fun resume(l: AppLanguage) = LocalizedText("استئناف اللعب", "Resume").get(l)
    fun saveGame(l: AppLanguage) = LocalizedText("حفظ العالم", "Save World").get(l)
    fun loadLastSave(l: AppLanguage) = LocalizedText("إعادة تحميل آخر حفظ", "Reload Save").get(l)
    fun savedSuccess(l: AppLanguage) = LocalizedText("تم حفظ العالم بنجاح ✓", "World saved ✓").get(l)
    fun respawn(l: AppLanguage) = LocalizedText("إعادة الإحياء", "Respawn").get(l)
    fun mainMenu(l: AppLanguage) = LocalizedText("القائمة الرئيسية", "Main Menu").get(l)
    fun paused(l: AppLanguage) = LocalizedText("إيقاف مؤقت", "Paused").get(l)
    fun youDied(l: AppLanguage) = LocalizedText("لقد سقطت!", "You Died!").get(l)
    fun hardcoreDead(l: AppLanguage) = LocalizedText(
        "انتهت رحلتك في نمط التحدي الصعب!",
        "Your Hardcore journey has ended!"
    ).get(l)

    // Inventory / Crafting / Progression
    fun inventory(l: AppLanguage) = LocalizedText("المخزون", "Inventory").get(l)
    fun crafting(l: AppLanguage) = LocalizedText("التصنيع", "Crafting").get(l)
    fun creativeCatalog(l: AppLanguage) = LocalizedText("الإبداع", "Creative").get(l)
    fun trading(l: AppLanguage) = LocalizedText("التجارة", "Trade").get(l)
    fun enchanting(l: AppLanguage) = LocalizedText("التطوير", "Enchant").get(l)
    fun quests(l: AppLanguage) = LocalizedText("المهام", "Quests").get(l)
    fun stats(l: AppLanguage) = LocalizedText("الإحصائيات", "Statistics").get(l)
    fun claimReward(l: AppLanguage) = LocalizedText("استلام المكافأة", "Claim").get(l)
    fun claimed(l: AppLanguage) = LocalizedText("تم الاستلام", "Claimed").get(l)
    fun unlocked(l: AppLanguage) = LocalizedText("مكتمل", "Unlocked").get(l)
    fun locked(l: AppLanguage) = LocalizedText("مقفل", "Locked").get(l)
    fun craft(l: AppLanguage) = LocalizedText("تصنيع", "Craft").get(l)
    fun armor(l: AppLanguage) = LocalizedText("الدروع", "Armor").get(l)
    fun equip(l: AppLanguage) = LocalizedText("تجهيز", "Equip").get(l)

    // Settings & Smart Graphics
    fun graphics(l: AppLanguage) = LocalizedText("الرسومات الذكية", "Smart Graphics").get(l)
    fun autoGraphics(l: AppLanguage) = LocalizedText("الضبط التلقائي للأداء (FPS)", "Adaptive Auto Graphics").get(l)
    fun audio(l: AppLanguage) = LocalizedText("الصوت", "Audio").get(l)
    fun controls(l: AppLanguage) = LocalizedText("التحكم", "Controls").get(l)
    fun customizeControls(l: AppLanguage) = LocalizedText("تخصيص أزرار اللمس", "Customize Touch Buttons").get(l)
    fun language(l: AppLanguage) = LocalizedText("اللغة", "Language").get(l)
    fun playerName(l: AppLanguage) = LocalizedText("اسم اللاعب", "Player Name").get(l)
    fun qualityLow(l: AppLanguage) = LocalizedText("منخفضة", "Low").get(l)
    fun qualityMed(l: AppLanguage) = LocalizedText("متوسطة", "Medium").get(l)
    fun qualityHigh(l: AppLanguage) = LocalizedText("عالية", "High").get(l)
    fun qualityUltra(l: AppLanguage) = LocalizedText("فائقة", "Ultra").get(l)
    fun qualityCustom(l: AppLanguage) = LocalizedText("مخصصة", "Custom").get(l)
    fun shadowQuality(l: AppLanguage) = LocalizedText("جودة الظلال", "Shadow Quality").get(l)
    fun textureDetail(l: AppLanguage) = LocalizedText("تفاصيل الخامات والنتوءات", "Texture & Relief Detail").get(l)
    fun lightingQuality(l: AppLanguage) = LocalizedText("جودة الإضاءة الديناميكية", "Dynamic Lighting").get(l)
    fun waterQuality(l: AppLanguage) = LocalizedText("جودة المياه والأمواج", "Water & Wave Quality").get(l)
    fun vegetationDensity(l: AppLanguage) = LocalizedText("كثافة النباتات", "Vegetation Density").get(l)
    fun entityDensity(l: AppLanguage) = LocalizedText("كثافة المخلوقات والطيور", "Wildlife Density").get(l)
    fun bloomEffect(l: AppLanguage) = LocalizedText("توهج الإضاءة (Bloom)", "Emissive Glow / Bloom").get(l)
    fun dofEffect(l: AppLanguage) = LocalizedText("عمق الميدان السينمائي", "Cinematic Depth Vignette").get(l)
    fun motionEffects(l: AppLanguage) = LocalizedText("تأثيرات الحركة والسرعة", "Motion & Speed Cues").get(l)
    fun antiAliasing(l: AppLanguage) = LocalizedText("تنعيم الحواف (Filtering)", "Surface Smoothing").get(l)
    fun dynamicRes(l: AppLanguage) = LocalizedText("الدقة الديناميكية الذكية", "Dynamic Resolution Scale").get(l)
    fun cinematicCamera(l: AppLanguage) = LocalizedText("كاميرا سينمائية (FOV واهتزاز)", "Cinematic Camera (FOV & Shake)").get(l)
    fun renderDistance(l: AppLanguage) = LocalizedText("مدى الرؤية", "Render Distance").get(l)
    fun sensitivity(l: AppLanguage) = LocalizedText("حساسية الكاميرا", "Look Sensitivity").get(l)
    fun buttonScale(l: AppLanguage) = LocalizedText("حجم الأزرار", "Button Scale").get(l)
    fun soundFx(l: AppLanguage) = LocalizedText("المؤثرات الصوتية", "Sound Effects").get(l)
    fun music(l: AppLanguage) = LocalizedText("الموسيقى الخلفية", "Background Music").get(l)
    fun vibration(l: AppLanguage) = LocalizedText("الاهتزاز اللمسي", "Haptic Vibration").get(l)
    fun invertY(l: AppLanguage) = LocalizedText("عكس المحور العمودي", "Invert Y Axis").get(l)
    fun showFps(l: AppLanguage) = LocalizedText("إظهار FPS والإحداثيات", "Show FPS & Coords").get(l)
    fun showMinimap(l: AppLanguage) = LocalizedText("إظهار الخريطة المصغرة", "Show Minimap Radar").get(l)
    fun firstPerson(l: AppLanguage) = LocalizedText("منظور أول", "1st Person").get(l)
    fun thirdPerson(l: AppLanguage) = LocalizedText("منظور ثالث", "3rd Person").get(l)
    fun cameraMode(l: AppLanguage) = LocalizedText("زاوية الكاميرا", "Camera View").get(l)

    // HUD controls
    fun mine(l: AppLanguage) = LocalizedText("كسر", "MINE").get(l)
    fun place(l: AppLanguage) = LocalizedText("وضع", "USE").get(l)
    fun jump(l: AppLanguage) = LocalizedText("قفز", "JUMP").get(l)
    fun fly(l: AppLanguage) = LocalizedText("طيران", "FLY").get(l)
    fun crouch(l: AppLanguage) = LocalizedText("انحناء", "SNK").get(l)
    fun day(l: AppLanguage) = LocalizedText("نهار", "Day").get(l)
    fun sunset(l: AppLanguage) = LocalizedText("غروب", "Sunset").get(l)
    fun night(l: AppLanguage) = LocalizedText("ليل", "Night").get(l)
    fun dawn(l: AppLanguage) = LocalizedText("فجر", "Dawn").get(l)

    // Biomes
    fun biomePlains(l: AppLanguage) = LocalizedText("سهول", "Plains").get(l)
    fun biomeForest(l: AppLanguage) = LocalizedText("غابة", "Forest").get(l)
    fun biomeMountains(l: AppLanguage) = LocalizedText("جبال", "Mountains").get(l)
    fun biomeDesert(l: AppLanguage) = LocalizedText("صحراء", "Desert").get(l)
    fun biomeBeach(l: AppLanguage) = LocalizedText("شاطئ", "Beach").get(l)
    fun biomeOcean(l: AppLanguage) = LocalizedText("محيط", "Ocean").get(l)
    fun biomeRiver(l: AppLanguage) = LocalizedText("نهر", "River").get(l)
    fun biomeSnowy(l: AppLanguage) = LocalizedText("منطقة ثلجية", "Snowy").get(l)
    fun biomeIsland(l: AppLanguage) = LocalizedText("جزيرة", "Island").get(l)
    fun biomeSwamp(l: AppLanguage) = LocalizedText("مستنقع", "Swamp").get(l)
    fun biomeSavanna(l: AppLanguage) = LocalizedText("سافانا", "Savanna").get(l)
    fun biomeCherryGrove(l: AppLanguage) = LocalizedText("بستان الكرز", "Cherry Grove").get(l)

    // Weather
    fun weatherClear(l: AppLanguage) = LocalizedText("صحو", "Clear").get(l)
    fun weatherRain(l: AppLanguage) = LocalizedText("مطر", "Rain").get(l)
    fun weatherSnow(l: AppLanguage) = LocalizedText("ثلج", "Snow").get(l)
    fun weatherStorm(l: AppLanguage) = LocalizedText("عاصفة", "Storm").get(l)

    // Multiplayer
    fun mpPlayLocal(l: AppLanguage) = LocalizedText("لعب محلي (فردي)", "PLAY LOCAL").get(l)
    fun mpCreateRoom(l: AppLanguage) = LocalizedText("إنشاء غرفة LAN", "CREATE ROOM").get(l)
    fun mpJoinRoom(l: AppLanguage) = LocalizedText("الانضمام لغرفة", "JOIN ROOM").get(l)
    fun mpHostAddress(l: AppLanguage) = LocalizedText("عنوان المضيف (IP)", "HOST ADDRESS").get(l)
    fun mpConnect(l: AppLanguage) = LocalizedText("اتصال", "CONNECT").get(l)
    fun mpDisconnect(l: AppLanguage) = LocalizedText("قطع الاتصال", "DISCONNECT").get(l)
    fun mpPlayersList(l: AppLanguage) = LocalizedText("اللاعبون المتصلون", "CONNECTED PLAYERS").get(l)
    fun mpNearbyHosts(l: AppLanguage) = LocalizedText("الغرف المكتشفة على الشبكة", "DISCOVERED LAN ROOMS").get(l)
    fun mpNotice(l: AppLanguage) = LocalizedText(
        "يعمل عبر شبكة Wi-Fi المحلية أو نقطة الاتصال (Hotspot) بدون إنترنت. يلزم وجود جهازين فعليين لاختبار الاتصال المتعدد.",
        "Works offline over local Wi-Fi or mobile Hotspot. Two physical devices are required for live multi-device testing."
    ).get(l)

    // About
    fun aboutTitle(l: AppLanguage) = LocalizedText("عن ROYO CRAFT", "About ROYO CRAFT").get(l)
    fun aboutBody(l: AppLanguage) = LocalizedText(
        "ROYO CRAFT — عالم مفتوح ثلاثي الأبعاد للمغامرة والبناء والبقاء يعمل بمحرك OpenGL ES 3.0 الأصلي مع مسار احتياطي ES 2.0 (الإصدار 7.0.0 — تحديث البستان والقلعة والواجهات الكلاسيكية).\n\n" +
            "أبرز ترقيات v7.0.0:\n" +
            "• محرك OpenGL ES 3.0 أصلي بذاكرة VRAM VBO، خرائط ظلال ناعمة PCF 3×3، إضاءة GGX PBR، انعكاسات مياه لغروب الشمس والبوابات المضيئة، Bloom وأشعة شمس حجمية وFXAA وACES.\n" +
            "• أطلس خامات إجرائي 1024×1024 (64×64 لكل مكعب) مع خريطة ارتفاعات Sobel Normal عالية التفصيل.\n" +
            "• منطقة بستان الكرز الوردية بتساقط البتلات، قلعة حجرية ملكية متعددة الأبراج، وبوابة أوبسيديان مضيئة بجانب البحيرة.\n" +
            "• واجهات حقيبة وإبداعي وكتاب وصفات وطاولة سحر كلاسيكية رمادية محفورة بحواف 3D وشخصية حية وتلميح سحر بنفسجي داكن.\n" +
            "• جميع أنظمة اللعب واللعب الجماعي المحلي والنسخ الاحتياطي SHA-256 والأنظمة المقفلة (السحابي والتحديثات) محفوظة بالكامل.",
        "ROYO CRAFT — A 3D open-world voxel survival & building sandbox powered by native OpenGL ES 3.0 with an ES 2.0 fallback path (v7.0.0 — Cherry Grove, Castle & Classic GUI Update).\n\n" +
            "Highlights of v7.0.0:\n" +
            "• Native OpenGL ES 3.0 engine with VRAM VBOs, 3×3 PCF shadows, GGX PBR shading, sunset & portal water reflections, Bloom, radial God Rays, FXAA and ACES.\n" +
            "• Procedural 1024×1024 texture atlas (64×64 per tile) paired with crisp Sobel normal maps.\n" +
            "• Pink Cherry Grove biome with falling petals, multi-tower medieval Castle citadel, and glowing Obsidian Portal shrine by the water.\n" +
            "• Classic pixel-beveled gray Inventory, Creative Catalog, Recipe Book and Enchanting Table GUI with live player portrait and dark-purple tooltip.\n" +
            "• All gameplay, offline LAN multiplayer, SHA-256 backups and locked Cloud/Updates panels remain intact.",
    ).get(l)

    fun worldIntroCinematic(l: AppLanguage) = LocalizedText("مقدمة سينمائية عند دخول العالم", "World Entry Cinematic Flyover").get(l)
    fun skipIntro(l: AppLanguage) = LocalizedText("تخطي المقدمة", "SKIP INTRO").get(l)
    fun settingsCatGraphics(l: AppLanguage) = LocalizedText("الرسومات", "Graphics").get(l)
    fun settingsCatCamera(l: AppLanguage) = LocalizedText("الكاميرا والإضاءة", "Camera").get(l)
    fun settingsCatAudio(l: AppLanguage) = LocalizedText("الصوت", "Audio").get(l)
    fun settingsCatControls(l: AppLanguage) = LocalizedText("التحكم", "Controls").get(l)
    fun settingsCatSystem(l: AppLanguage) = LocalizedText("النظام واللغة", "System").get(l)

    // Feedback & Events
    fun levelLabel(l: AppLanguage, lvl: Int) = LocalizedText("مستوى $lvl", "LVL $lvl").get(l)
    fun fishCaught(l: AppLanguage) = LocalizedText("اصطدت سمكة!", "Caught a fish!").get(l)
    fun fishingCast(l: AppLanguage) = LocalizedText("ألقيت الصنارة...", "Cast line...").get(l)
    fun craftedMsg(l: AppLanguage, name: String) = LocalizedText("تم تصنيع: $name", "Crafted: $name").get(l)
    fun cannotPlaceInside(l: AppLanguage) = LocalizedText("لا يمكن البناء داخل جسمك", "Blocked by player").get(l)
    fun cannotBreakBedrock(l: AppLanguage) = LocalizedText("لا يمكن كسر صخر القاع", "Indestructible").get(l)
    fun worldDeleted(l: AppLanguage) = LocalizedText("تم حذف العالم", "World deleted").get(l)
    fun treasureOpened(l: AppLanguage) = LocalizedText("عثرت على كنز ثمين!", "Treasure chest looted!").get(l)
    fun bossSummoned(l: AppLanguage) = LocalizedText("ظهر حارس الأوبسيديان!", "Obsidian Warden summoned!").get(l)
    fun bossDefeated(l: AppLanguage) = LocalizedText("هزمت حارس الأوبسيديان! +شظية الزعيم", "Obsidian Warden defeated!").get(l)
    fun tradeDone(l: AppLanguage) = LocalizedText("تمت الصفقة بنجاح ✓", "Trade completed ✓").get(l)
    fun tradeMissing(l: AppLanguage) = LocalizedText("الموارد غير كافية للتجارة", "Not enough items").get(l)
    fun enchantedMsg(l: AppLanguage, lvl: Int) = LocalizedText("تم تطوير الأداة إلى مستوى +$lvl!", "Enchanted to +$lvl!").get(l)
    fun enchantNeedXp(l: AppLanguage) = LocalizedText("تحتاج مستوى خبرة أعلى", "Need more XP levels").get(l)
    fun questRewarded(l: AppLanguage) = LocalizedText("تم استلام مكافأة المهمة!", "Quest reward claimed!").get(l)
    fun farmingTilled(l: AppLanguage) = LocalizedText("تم حرث الأرض للزراعة", "Soil tilled for farming").get(l)

    // v6.0.0 World Discovery, Exploration Map & Preloading
    fun discoveryTitle(l: AppLanguage) = LocalizedText("دليل الاستكشاف والموارد", "Discovery & Map").get(l)
    fun resourceGuideTab(l: AppLanguage) = LocalizedText("دليل الموارد", "Resource Guide").get(l)
    fun explorationMapTab(l: AppLanguage) = LocalizedText("خريطة العالم", "Exploration Map").get(l)
    fun discoveredLabel(l: AppLanguage) = LocalizedText("مُكتشف", "Discovered").get(l)
    fun undiscoveredLabel(l: AppLanguage) = LocalizedText("غير مُكتشف", "Undiscovered").get(l)
    fun filterAll(l: AppLanguage) = LocalizedText("الكل", "All").get(l)
    fun loadingPreparing(l: AppLanguage) = LocalizedText("جارٍ تجهيز العالم...", "Preparing world...").get(l)
    fun loadingEta(l: AppLanguage, seconds: Int) = LocalizedText("الوقت المتبقي التقريبي: ${seconds}ث", "Estimated time left: ${seconds}s").get(l)
    fun loadingChunks(l: AppLanguage, done: Int, total: Int) = LocalizedText("المناطق المُحمّلة: $done / $total", "Chunks warmed: $done / $total").get(l)
    fun noExactCoordsHint(l: AppLanguage) = LocalizedText(
        "المناطق النادرة لا تكشف إحداثياتها الدقيقة — استكشف البيوم والعمق المناسب!",
        "Rare resources never reveal exact coordinates — explore matching biomes and depths!"
    ).get(l)
}
