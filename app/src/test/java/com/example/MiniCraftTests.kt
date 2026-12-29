package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.InventorySlot
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ScreenRoute
import com.example.minicraft.core.WeatherType
import com.example.minicraft.core.WorldSummary
import com.example.minicraft.data.GameDatabase
import com.example.minicraft.data.WorldRepository
import com.example.minicraft.game.AiState
import com.example.minicraft.game.CraftingSystem
import com.example.minicraft.game.EntityManager
import com.example.minicraft.game.GameEngine
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.VoxelWorld
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniCraftTests {

    @Test
    fun `procedural world generation is deterministic for same seed`() {
        val w1 = VoxelWorld(123456L)
        val w2 = VoxelWorld(123456L)
        val c1 = w1.getOrGenerateChunk(0, 0)
        val c2 = w2.getOrGenerateChunk(0, 0)
        for (i in c1.blocks.indices) {
            assertEquals("Block mismatch at index $i", c1.blocks[i], c2.blocks[i])
        }
        // Bedrock must always be present at y = 0
        assertEquals(BlockType.BEDROCK, c1.getBlock(4, 0, 4))
    }

    @Test
    fun `world generates diverse biomes across large coordinates`() {
        val world = VoxelWorld(987654L)
        val seenBiomes = mutableSetOf<String>()
        for (x in -300..300 step 40) {
            for (z in -300..300 step 40) {
                seenBiomes.add(world.getBiome(x, z).name)
            }
        }
        assertTrue("Expected at least 4 biomes, got $seenBiomes", seenBiomes.size >= 4)
    }

    @Test
    fun `raycast hits solid block and reports adjacent placement face`() {
        val world = VoxelWorld(42L)
        world.getOrGenerateChunk(0, 0)
        world.setBlock(5, 35, 5, BlockType.STONE)
        world.setBlock(5, 36, 5, BlockType.AIR)
        val hit = world.raycast(5.5f, 38.0f, 5.5f, 0f, -1f, 0f, maxDist = 6f)
        assertNotNull(hit)
        assertEquals(5, hit!!.blockX)
        assertEquals(35, hit.blockY)
        assertEquals(5, hit.blockZ)
        assertEquals(BlockType.STONE, hit.blockType)
        assertEquals(36, hit.placeY)
    }

    @Test
    fun `block placement rejects placing inside player body`() {
        val engine = GameEngine(context = null)
        engine.startNewWorld(
            WorldSummary(
                id = "t1", name = "Test", seed = 111L, mode = GameMode.SURVIVAL,
                timeOfDay = 0.4f, weather = WeatherType.CLEAR,
                playerX = 0.5f, playerY = 30f, playerZ = 0.5f,
                yaw = 0f, pitch = 0f, health = 20f, hunger = 20f, armor = 0f,
                xp = 0, level = 1, lastPlayed = 0L, selectedHotbar = 0
            )
        )
        val px = kotlin.math.floor(engine.player.x).toInt()
        val py = kotlin.math.floor(engine.player.y).toInt()
        val pz = kotlin.math.floor(engine.player.z).toInt()
        assertTrue(engine.player.intersectsBlock(px, py, pz))
        assertFalse(engine.player.intersectsBlock(px + 5, py, pz))
    }

    @Test
    fun `crafting system consumes ingredients and produces output`() {
        val slots = MutableList<InventorySlot?>(36) { null }
        slots[0] = InventorySlot(ItemType.OAK_WOOD, 2)
        val planksRecipe = CraftingSystem.recipes.first { it.id == "planks" }
        assertTrue(CraftingSystem.canCraft(slots, planksRecipe))
        assertTrue(CraftingSystem.craft(slots, planksRecipe))
        assertEquals(1, CraftingSystem.countItem(slots, ItemType.OAK_WOOD))
        assertEquals(4, CraftingSystem.countItem(slots, ItemType.PLANKS))

        val sticksRecipe = CraftingSystem.recipes.first { it.id == "sticks" }
        assertTrue(CraftingSystem.craft(slots, sticksRecipe))
        assertEquals(4, CraftingSystem.countItem(slots, ItemType.STICK))
    }

    @Test
    fun `entity AI transitions to flee for cow and chase for hostile`() {
        val world = VoxelWorld(77L)
        world.getOrGenerateChunk(0, 0)
        val mgr = EntityManager()
        val cow = mgr.spawnEntity(EntityKind.COW, 2.5f, 30f, 2.5f)
        val zombie = mgr.spawnEntity(EntityKind.NIGHT_CRAWLER, 5.5f, 30f, 2.5f)

        mgr.damageEntity(cow, 3f, 0f, 0f)
        assertEquals(AiState.FLEE, cow.aiState)
        assertTrue(cow.health < cow.kind.maxHealth)

        mgr.damageEntity(zombie, 4f, 0f, 0f)
        assertEquals(AiState.CHASE, zombie.aiState)
    }

    @Test
    fun `day night cycle and survival damage respawn work properly`() {
        val engine = GameEngine(null)
        engine.startNewWorld(
            WorldSummary(
                id = "t2", name = "Surv", seed = 55L, mode = GameMode.SURVIVAL,
                timeOfDay = 0.4f, weather = WeatherType.CLEAR,
                playerX = 0.5f, playerY = 30f, playerZ = 0.5f,
                yaw = 0f, pitch = 0f, health = 20f, hunger = 20f, armor = 0f,
                xp = 0, level = 1, lastPlayed = 0L, selectedHotbar = 0
            )
        )
        val startTod = engine.timeOfDay
        engine.tick(1.0f, 60)
        assertTrue(engine.timeOfDay > startTod)

        engine.applyPlayerDamage(25f)
        assertEquals(ScreenRoute.DEAD, engine.screenRoute)
        engine.respawnPlayer()
        assertEquals(ScreenRoute.PLAYING, engine.screenRoute)
        assertEquals(20f, engine.health, 0.01f)
    }

    @Test
    fun `room repository saves and loads world deltas inventory and entities`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = WorldRepository(context, db.gameDao())

        val world = VoxelWorld(999L)
        world.getOrGenerateChunk(0, 0)
        world.setBlock(3, 32, 3, BlockType.DIAMOND_ORE)

        val summary = WorldSummary(
            id = "save_test", name = "عالم الحفظ", seed = 999L, mode = GameMode.SURVIVAL,
            timeOfDay = 0.62f, weather = WeatherType.RAIN,
            playerX = 3.5f, playerY = 33f, playerZ = 3.5f,
            yaw = 45f, pitch = -12f, health = 16f, hunger = 18f, armor = 12f,
            xp = 14, level = 2, lastPlayed = System.currentTimeMillis(), selectedHotbar = 2,
            armorItemName = ItemType.IRON_ARMOR.name
        )
        val slots = MutableList<InventorySlot?>(36) { null }
        slots[0] = InventorySlot(ItemType.DIAMOND_PICKAXE, 1, 950)
        slots[1] = InventorySlot(ItemType.TORCH, 24)
        val mobs = listOf(com.example.minicraft.game.WorldEntity(1, EntityKind.HORSE, 8f, 28f, 8f, 90f, 14f))

        repo.saveWorld(summary, slots, mobs, world.exportDeltas())

        val loaded = repo.loadWorld("save_test")
        assertNotNull(loaded)
        assertEquals("عالم الحفظ", loaded!!.summary.name)
        assertEquals(999L, loaded.summary.seed)
        assertEquals(WeatherType.RAIN, loaded.summary.weather)
        assertEquals(ItemType.DIAMOND_PICKAXE, loaded.slots[0]?.item)
        assertEquals(950, loaded.slots[0]?.durability)
        assertEquals(1, loaded.savedEntities.size)
        assertEquals(EntityKind.HORSE, loaded.savedEntities[0].kind)

        val restoredWorld = VoxelWorld(loaded.summary.seed)
        restoredWorld.importDeltas(loaded.chunkDeltas)
        restoredWorld.getOrGenerateChunk(0, 0)
        assertEquals(BlockType.DIAMOND_ORE, restoredWorld.getBlock(3, 32, 3))

        repo.deleteWorld("save_test")
        assertNull(repo.loadWorld("save_test"))
        db.close()
    }
}
