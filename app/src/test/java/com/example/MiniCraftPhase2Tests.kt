package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.minicraft.cloud.CloudFeatureStatus
import com.example.minicraft.cloud.LockedCloudGamingGateway
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.GraphicsQuality
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.PlayerStatsUi
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.GameDatabase
import com.example.minicraft.data.WorldRepository
import com.example.minicraft.game.CraftingSystem
import com.example.minicraft.game.EntityManager
import com.example.minicraft.game.GameEngine
import com.example.minicraft.game.ProgressionSystem
import com.example.minicraft.graphics.SmartGraphicsEngine
import com.example.minicraft.multiplayer.LanMultiplayerManager
import com.example.minicraft.updates.DefaultUpdateManager
import com.example.minicraft.updates.UpdateLockState
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.StructureType
import com.example.minicraft.world.VoxelWorld
import com.example.minicraft.world.WorldGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftPhase2Tests {

    @Test
    fun cloudGaming_isStrictlyLocked() {
        val gw = LockedCloudGamingGateway()
        assertEquals(CloudFeatureStatus.LOCKED_UNDER_DEVELOPMENT, gw.status)
        assertFalse(gw.isEnabled)
        assertTrue(gw.requestSignIn().isFailure)
        assertTrue(gw.requestSession("me-central").isFailure)
        assertTrue(gw.listRegions().all { !it.available })
    }

    @Test
    fun updateManager_isLockedAndVerifiesSha256() {
        val um = DefaultUpdateManager("2.0.0", 200)
        assertEquals(UpdateLockState.LOCKED_UNDER_DEVELOPMENT, um.state)
        assertFalse(um.isDownloadAllowed)
        assertFalse(um.isInstallAllowed)
        assertTrue(um.checkForUpdates().isFailure)
        assertTrue(um.startDownload(um.upcomingVersionInfo).isFailure)
        assertTrue(um.isNewerVersion(210))
        assertFalse(um.isNewerVersion(200))

        val payload = "minicraft-release-test".toByteArray()
        val digest = DefaultUpdateManager.sha256Hex(payload)
        assertTrue(um.verifyFileIntegrity(payload, digest))
        assertFalse(um.verifyFileIntegrity(payload, "0000deadbeef"))
    }

    @Test
    fun smartGraphics_classifiesHardwareAndAdapts() {
        assertEquals(GraphicsQuality.LOW, SmartGraphicsEngine.classifyHardware(2, 2048L, 1280 * 720, "Mali-400"))
        assertEquals(GraphicsQuality.MEDIUM, SmartGraphicsEngine.classifyHardware(8, 12000L, 2400 * 1080, "SwiftShader"))
        assertEquals(GraphicsQuality.ULTRA, SmartGraphicsEngine.classifyHardware(8, 8192L, 1920 * 1080, "Adreno 740"))

        val engine = SmartGraphicsEngine(null)
        engine.setGlRenderer("Adreno 740")
        val initial = engine.adaptiveQuality
        // Feed 50 slow frames (> 45ms) and verify gradual downgrade when auto enabled
        repeat(50) {
            engine.recordFrame(48f, 0.05f, autoEnabled = true, GraphicsQuality.ULTRA, 5)
        }
        assertTrue(engine.adaptiveQuality.ordinal <= initial.ordinal)
    }

    @Test
    fun worldStructures_generateDeterministicallyWithLootAndAltar() {
        val gen = WorldGenerator(123456L)
        assertEquals(StructureType.VILLAGE, gen.structureInChunk(1, 0))
        assertEquals(StructureType.BOSS_ARENA, gen.structureInChunk(2, 2))
        assertEquals(StructureType.TEMPLE, gen.structureInChunk(0, -2))
        assertEquals(StructureType.RUIN, gen.structureInChunk(-1, 1))

        val villageChunk = gen.generateChunk(1, 0)
        val arenaChunk = gen.generateChunk(2, 2)
        assertTrue(chunkContains(villageChunk, BlockType.CHEST))
        assertTrue(chunkContains(villageChunk, BlockType.WHEAT))
        assertTrue(chunkContains(villageChunk, BlockType.ENCHANT_TABLE))
        assertTrue(chunkContains(arenaChunk, BlockType.BOSS_ALTAR))
        assertTrue(chunkContains(arenaChunk, BlockType.OBSIDIAN))
    }

    @Test
    fun progression_tradingEnchantingQuestsAndBossDrops() {
        val slots = MutableList<InventorySlot?>(36) { null }
        slots[0] = InventorySlot(ItemType.EMERALD, 5)
        slots[1] = InventorySlot(ItemType.SWORD, 1)

        // Villager Trade
        val breadTrade = ProgressionSystem.villagerTrades.first { it.id == "t_bread" }
        assertTrue(ProgressionSystem.executeTrade(slots, breadTrade))
        assertEquals(4, CraftingSystem.countItem(slots, ItemType.EMERALD))
        assertEquals(4, CraftingSystem.countItem(slots, ItemType.BREAD))

        // Enchanting & Engine Integration
        val engine = GameEngine(null)
        engine.allSlots[0] = InventorySlot(ItemType.SWORD, 1)
        engine.level = 5
        assertTrue(engine.enchantSlot(0))
        assertEquals(1, engine.allSlots[0]?.enchantLevel)
        assertEquals(1, engine.playerStats.enchantmentsApplied)

        // Quests & Achievements
        engine.playerStats = PlayerStatsUi(blocksMined = 25, bossesDefeated = 1)
        assertTrue(engine.claimQuest("q_mine_20"))
        assertFalse(engine.claimQuest("q_mine_20")) // cannot double-claim
        val achs = ProgressionSystem.buildAchievementStates(engine.playerStats, engine.unlockedAchievements)
        assertTrue(achs.first { it.id == "a_warden" }.unlocked)

        // Boss defeat drops Boss Shard + big XP
        val em = EntityManager()
        val boss = em.spawnEntity(EntityKind.OBSIDIAN_WARDEN, 0f, 25f, 0f)
        val xp = em.damageEntity(boss, 500f, 1f, 1f)
        assertEquals(150, xp)
        assertTrue(em.drops.any { it.item == ItemType.BOSS_SHARD })
    }

    @Test
    fun backupSystem_savesRestoresAndRejectsCorruptedChecksum() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, GameDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = WorldRepository(ctx, db.gameDao())
            val summary = WorldSummary(
                id = "w_test_bk",
                name = "Backup World",
                seed = 777L,
                mode = GameMode.SURVIVAL,
                timeOfDay = 0.5f,
                weather = WeatherType.CLEAR,
                playerX = 4.5f, playerY = 27f, playerZ = 6.5f,
                yaw = 10f, pitch = 0f,
                health = 18f, hunger = 19f, armor = 6f,
                xp = 12, level = 2,
                lastPlayed = 1000L, selectedHotbar = 0,
            )
            val world = VoxelWorld(777L)
            world.setBlock(2, 26, 2, BlockType.GOLD_BLOCK)
            val slots = MutableList<InventorySlot?>(36) { null }
            slots[0] = InventorySlot(ItemType.DIAMOND_PICKAXE, 1, 1000, enchantLevel = 2)

            repo.saveWorld(summary, slots, emptyList(), world.exportDeltas())
            val loaded = repo.loadWorld("w_test_bk")
            assertNotNull(loaded)
            assertEquals(2, loaded?.slots?.get(0)?.enchantLevel)

            // Create verified backup
            val bkRes = repo.createBackup("w_test_bk", "SafePoint")
            assertTrue(bkRes.isSuccess)
            val bk = bkRes.getOrThrow()

            // Restore succeeds when checksum matches
            val restoreOk = repo.restoreBackup(bk.id)
            assertTrue(restoreOk.isSuccess)

            // Corrupt the backup file on disk and verify restore rejects it
            val bkFile = File(ctx.filesDir, "backups/${bk.id}.mcbk")
            val tampered = bkFile.readBytes()
            tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
            bkFile.writeBytes(tampered)

            val restoreBad = repo.restoreBackup(bk.id)
            assertTrue(restoreBad.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun lanMultiplayer_loopbackTcpHandshakeAndBlockSync() {
        val host = LanMultiplayerManager()
        val guest = LanMultiplayerManager()
        val syncLatch = CountDownLatch(1)
        val blockLatch = CountDownLatch(1)
        val editedBlock = AtomicReference<BlockType?>()

        host.onRequestInitialSync = { 0.45f to emptyList() }
        host.onRemoteBlockEdit = { _, _, _, b ->
            editedBlock.set(b)
            blockLatch.countDown()
        }
        guest.onWorldSyncReceived = { seed, _, _ ->
            if (seed == 9999L) syncLatch.countDown()
        }

        val port = host.startHosting("HostPlayer", "TestArena", 9999L, port = 0)
        assertTrue("Host failed to bind local socket", port > 0)

        try {
            guest.joinHost("127.0.0.1", "GuestPlayer", port = port)
            assertTrue("Guest did not receive WELCOME world sync", syncLatch.await(5, TimeUnit.SECONDS))

            guest.sendBlockEdit(3, 26, 4, BlockType.GOLD_BLOCK)
            assertTrue("Host did not receive synced block edit", blockLatch.await(5, TimeUnit.SECONDS))
            assertEquals(BlockType.GOLD_BLOCK, editedBlock.get())
        } finally {
            guest.release()
            host.release()
        }
    }

    private fun chunkContains(chunk: Chunk, target: BlockType): Boolean {
        for (y in 0 until Chunk.SIZE_Y) {
            for (z in 0 until Chunk.SIZE_Z) {
                for (x in 0 until Chunk.SIZE_X) {
                    if (chunk.getBlock(x, y, z) == target) return true
                }
            }
        }
        return false
    }
}
