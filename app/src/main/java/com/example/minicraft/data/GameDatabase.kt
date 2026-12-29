package com.example.minicraft.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "worlds")
data class WorldEntity(
    @PrimaryKey val id: String,
    val name: String,
    val seed: Long,
    val mode: String,
    val timeOfDay: Float,
    val weather: String,
    val playerX: Float,
    val playerY: Float,
    val playerZ: Float,
    val yaw: Float,
    val pitch: Float,
    val health: Float,
    val hunger: Float,
    val armor: Float,
    val xp: Int,
    val level: Int,
    val lastPlayed: Long,
    val selectedHotbar: Int,
    val isFlying: Boolean,
    val armorItemName: String,
    val inventorySerialized: String,
    val entitiesSerialized: String,
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val language: String,
    val graphicsQuality: String,
    val renderDistance: Int,
    val sensitivity: Float,
    val soundEnabled: Boolean,
    val musicEnabled: Boolean,
    val soundVolume: Float,
    val musicVolume: Float,
    val showFps: Boolean,
    val invertY: Boolean,
    val hudScale: Float,
    val cameraMode: String,
    val autoGraphics: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showMinimap: Boolean = true,
    val buttonScale: Float = 1.0f,
    val joystickOffsetX: Float = 0f,
    val joystickOffsetY: Float = 0f,
    val actionOffsetX: Float = 0f,
    val actionOffsetY: Float = 0f,
    val playerName: String = "Player",
    val cinematicCamera: Boolean = true,
    val worldIntroCinematic: Boolean = true,
    val customGraphicsSerialized: String = "",
)

@Entity(tableName = "backups")
data class WorldBackupEntity(
    @PrimaryKey val id: String,
    val worldId: String,
    val worldName: String,
    val timestamp: Long,
    val checksum: String,
    val sizeBytes: Long,
    val label: String,
    val filePath: String,
)

@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val id: Int = 1,
    val blocksMined: Int = 0,
    val blocksPlaced: Int = 0,
    val creaturesDefeated: Int = 0,
    val bossesDefeated: Int = 0,
    val itemsCrafted: Int = 0,
    val fishCaught: Int = 0,
    val cropsHarvested: Int = 0,
    val treasuresFound: Int = 0,
    val tradesCompleted: Int = 0,
    val enchantmentsApplied: Int = 0,
    val playTimeSeconds: Long = 0L,
    val claimedQuestsCsv: String = "",
    val unlockedAchievementsCsv: String = "",
)

@Dao
interface GameDao {
    @Query("SELECT * FROM worlds ORDER BY lastPlayed DESC")
    fun observeWorlds(): Flow<List<WorldEntity>>

    @Query("SELECT * FROM worlds WHERE id = :id LIMIT 1")
    suspend fun getWorldById(id: String): WorldEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorld(world: WorldEntity)

    @Query("DELETE FROM worlds WHERE id = :id")
    suspend fun deleteWorld(id: String)

    @Query("SELECT * FROM settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    @Query("SELECT * FROM backups ORDER BY timestamp DESC")
    fun observeBackups(): Flow<List<WorldBackupEntity>>

    @Query("SELECT * FROM backups WHERE worldId = :worldId ORDER BY timestamp DESC")
    suspend fun getBackupsForWorld(worldId: String): List<WorldBackupEntity>

    @Query("SELECT * FROM backups WHERE id = :backupId LIMIT 1")
    suspend fun getBackupById(backupId: String): WorldBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBackup(backup: WorldBackupEntity)

    @Query("DELETE FROM backups WHERE id = :backupId")
    suspend fun deleteBackup(backupId: String)

    @Query("SELECT * FROM progress WHERE id = 1 LIMIT 1")
    suspend fun getProgress(): ProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)
}

@Database(
    entities = [WorldEntity::class, SettingsEntity::class, WorldBackupEntity::class, ProgressEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN autoGraphics INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE settings ADD COLUMN vibrationEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE settings ADD COLUMN showMinimap INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE settings ADD COLUMN buttonScale REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE settings ADD COLUMN joystickOffsetX REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE settings ADD COLUMN joystickOffsetY REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE settings ADD COLUMN actionOffsetX REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE settings ADD COLUMN actionOffsetY REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE settings ADD COLUMN playerName TEXT NOT NULL DEFAULT 'Player'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS backups (
                        id TEXT NOT NULL PRIMARY KEY,
                        worldId TEXT NOT NULL,
                        worldName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        checksum TEXT NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        filePath TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS progress (
                        id INTEGER NOT NULL PRIMARY KEY,
                        blocksMined INTEGER NOT NULL,
                        blocksPlaced INTEGER NOT NULL,
                        creaturesDefeated INTEGER NOT NULL,
                        bossesDefeated INTEGER NOT NULL,
                        itemsCrafted INTEGER NOT NULL,
                        fishCaught INTEGER NOT NULL,
                        cropsHarvested INTEGER NOT NULL,
                        treasuresFound INTEGER NOT NULL,
                        tradesCompleted INTEGER NOT NULL,
                        enchantmentsApplied INTEGER NOT NULL,
                        playTimeSeconds INTEGER NOT NULL,
                        claimedQuestsCsv TEXT NOT NULL,
                        unlockedAchievementsCsv TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN cinematicCamera INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE settings ADD COLUMN customGraphicsSerialized TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN worldIntroCinematic INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "minicraft.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
    }
}
