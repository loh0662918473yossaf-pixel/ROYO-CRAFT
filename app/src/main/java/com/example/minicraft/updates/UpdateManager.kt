package com.example.minicraft.updates

import java.security.MessageDigest

enum class UpdateLockState {
    LOCKED_UNDER_DEVELOPMENT,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOAD_FAILED,
}

data class ReleaseNoteEntry(
    val version: String,
    val dateLabel: String,
    val titleAr: String,
    val titleEn: String,
    val itemsAr: List<String>,
    val itemsEn: List<String>,
)

data class UpdateManifest(
    val versionName: String,
    val versionCode: Int,
    val sha256Checksum: String,
    val signatureBase64: String,
    val sizeBytes: Long,
    val releaseNotesAr: String,
    val releaseNotesEn: String,
)

interface UpdateSignatureVerifier {
    fun verifySignature(payload: ByteArray, signatureBase64: String): Boolean
}

class DefaultUpdateManager(
    val currentVersionName: String = "2.0.0",
    val currentVersionCode: Int = 200,
) {
    val state: UpdateLockState = UpdateLockState.LOCKED_UNDER_DEVELOPMENT
    val isDownloadAllowed: Boolean = false
    val isInstallAllowed: Boolean = false
    val rollbackVersionName: String = "1.0.0"

    val changelog: List<ReleaseNoteEntry> = listOf(
        ReleaseNoteEntry(
            version = "2.0.0",
            dateLabel = "2026-12",
            titleAr = "التحديث المتقدم — المرحلة 2",
            titleEn = "Advanced Phase 2 Release",
            itemsAr = listOf(
                "لعب جماعي محلي حقيقي عبر Wi-Fi / Hotspot دون إنترنت.",
                "محرك الرسومات الذكي (LOW / MEDIUM / HIGH / ULTRA) ومراقبة FPS.",
                "نظام النسخ الاحتياطي للعوالم مع التحقق بـ SHA-256.",
                "قرى ومعابد ومناجم وصناديق كنوز، وتجارة قرويين، وزعيم Obsidian Warden.",
                "مهام وإنجازات وإحصائيات وتخصيص أزرار التحكم باللمس.",
                "بنية Cloud Gaming والتحديث الداخلي (قيد التطوير ومغلقة).",
            ),
            itemsEn = listOf(
                "Real offline LAN / Wi-Fi Hotspot multiplayer.",
                "Smart Graphics Engine (LOW/MEDIUM/HIGH/ULTRA) & adaptive FPS monitor.",
                "Atomic world backup system with SHA-256 integrity checksums.",
                "Villages, temples, mineshafts, treasure chests, villager trading & Warden Boss.",
                "Quests, achievements, stats, farming, enchanting & touch control editor.",
                "Locked Cloud Gaming & In-Game Update architectures.",
            ),
        ),
        ReleaseNoteEntry(
            version = "1.0.0",
            dateLabel = "2026-12",
            titleAr = "الإطلاق الأول لـ ROYO CRAFT ™",
            titleEn = "ROYO CRAFT ™ Initial Launch",
            itemsAr = listOf(
                "محرك OpenGL ES 2.0 ثلاثي الأبعاد مع 24+ مكعباً وإضاءة ديناميكية.",
                "9 بيئات طبيعية وكهوف ومحيطات وطقس متغير.",
                "نظام بقاء وتصنيع وأدوات بمتانة و10 كائنات بذكاء اصطناعي.",
            ),
            itemsEn = listOf(
                "Native OpenGL ES 2.0 3D voxel engine with 24+ blocks & dynamic lighting.",
                "9 biomes, 3D caves, oceans, and dynamic weather.",
                "Survival, crafting, tool durability, and 10 AI creatures.",
            ),
        ),
    )

    val upcomingVersionInfo: UpdateManifest = UpdateManifest(
        versionName = "2.1.0-planned",
        versionCode = 210,
        sha256Checksum = "PENDING_OFFICIAL_BUILD",
        signatureBase64 = "PENDING_RELEASE_SIGNATURE",
        sizeBytes = 0L,
        releaseNotesAr = "المخطط القادم: تحسينات الإضاءة الحجمية، حيوانات إضافية، وخرائط متقدمة.",
        releaseNotesEn = "Planned: volumetric lighting polish, extra mobs, and advanced world maps.",
    )

    fun checkForUpdates(): Result<UpdateManifest?> =
        Result.failure(UnsupportedOperationException("In-game updates are locked (under development)."))

    fun startDownload(manifest: UpdateManifest): Result<Unit> =
        Result.failure(UnsupportedOperationException("Downloading updates is disabled while locked."))

    fun verifyFileIntegrity(bytes: ByteArray, expectedSha256Hex: String): Boolean {
        if (expectedSha256Hex.isBlank()) return false
        val actual = sha256Hex(bytes)
        return actual.equals(expectedSha256Hex.trim(), ignoreCase = true)
    }

    fun isNewerVersion(candidateCode: Int): Boolean = candidateCode > currentVersionCode

    companion object {
        fun sha256Hex(bytes: ByteArray): String {
            val md = MessageDigest.getInstance("SHA-256")
            return md.digest(bytes).joinToString("") { "%02x".format(it) }
        }
    }
}
