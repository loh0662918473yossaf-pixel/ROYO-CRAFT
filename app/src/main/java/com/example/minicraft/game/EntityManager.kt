package com.example.minicraft.game

import com.example.minicraft.core.BlockType
import com.example.minicraft.core.EntityKind
import com.example.minicraft.core.GameMode
import com.example.minicraft.core.ItemType
import com.example.minicraft.world.VoxelWorld
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class AiState {
    IDLE, WANDER, FLEE, CHASE, ATTACK
}

class WorldEntity(
    val id: Int,
    val kind: EntityKind,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float = 0f,
    var health: Float = kind.maxHealth,
) {
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var aiState: AiState = AiState.IDLE
    var stateTimer: Float = 2f
    var hurtTimer: Float = 0f
    var attackCooldown: Float = 0f
    var animPhase: Float = 0f
    var provoked: Boolean = false
    val isDead: Boolean get() = health <= 0f
}

class DroppedItemEntity(
    val id: Int,
    val item: ItemType,
    val count: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var age: Float = 0f,
)

class ArrowProjectile(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float = 4f,
)

data class CombatEvent(
    val playerDamage: Float = 0f,
    val xpGained: Int = 0,
    val killedEntityKind: EntityKind? = null,
    val pickedUpItems: List<Pair<ItemType, Int>> = emptyList(),
)

class EntityManager {
    val entities = mutableListOf<WorldEntity>()
    val drops = mutableListOf<DroppedItemEntity>()
    val arrows = mutableListOf<ArrowProjectile>()

    private var nextId = 1
    private var spawnTimer = 0f
    private val rng = Random(991)

    fun clear() {
        entities.clear()
        drops.clear()
        arrows.clear()
    }

    fun spawnEntity(kind: EntityKind, x: Float, y: Float, z: Float, health: Float = kind.maxHealth): WorldEntity {
        val e = WorldEntity(nextId++, kind, x, y, z, rng.nextFloat() * 360f, health)
        entities.add(e)
        return e
    }

    fun spawnDrop(item: ItemType, count: Int, x: Float, y: Float, z: Float) {
        drops.add(
            DroppedItemEntity(
                id = nextId++,
                item = item,
                count = count,
                x = x,
                y = y,
                z = z,
                vx = (rng.nextFloat() - 0.5f) * 2.2f,
                vy = 2.8f + rng.nextFloat() * 1.4f,
                vz = (rng.nextFloat() - 0.5f) * 2.2f,
            )
        )
    }

    fun shootArrow(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float) {
        val speed = 22f
        arrows.add(ArrowProjectile(ox + dx * 0.6f, oy + dy * 0.6f, oz + dz * 0.6f, dx * speed, dy * speed + 1.4f, dz * speed))
    }

    fun findTargetedEntity(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float = 4.5f): WorldEntity? {
        var best: WorldEntity? = null
        var bestDist = maxDist
        for (e in entities) {
            if (e.isDead) continue
            val ex = e.x - ox
            val ey = (e.y + 0.75f) - oy
            val ez = e.z - oz
            val proj = ex * dx + ey * dy + ez * dz
            if (proj < 0.2f || proj > bestDist) continue
            val px = ex - dx * proj
            val py = ey - dy * proj
            val pz = ez - dz * proj
            val perpSq = px * px + py * py + pz * pz
            if (perpSq < 0.9f) {
                bestDist = proj
                best = e
            }
        }
        return best
    }

    fun damageEntity(e: WorldEntity, damage: Float, fromX: Float, fromZ: Float): Int {
        if (e.kind == EntityKind.VILLAGER) return 0 // protect village traders
        e.health -= damage
        e.hurtTimer = 0.28f
        val d = hypot(e.x - fromX, e.z - fromZ).coerceAtLeast(0.01f)
        val kb = if (e.kind.isBoss) 1.8f else 4.5f
        e.vx = ((e.x - fromX) / d) * kb
        e.vz = ((e.z - fromZ) / d) * kb
        e.vy = if (e.kind.isBoss) 1.6f else 3.5f

        if (!e.kind.isHostile) {
            if (e.kind == EntityKind.WOLF) {
                e.provoked = true
                e.aiState = AiState.CHASE
            } else {
                e.aiState = AiState.FLEE
                e.stateTimer = 4.0f
            }
        } else {
            e.aiState = AiState.CHASE
        }

        if (e.isDead) {
            dropLoot(e)
            return when {
                e.kind.isBoss -> 150
                e.kind.isHostile -> 18
                else -> 6
            }
        }
        return 0
    }

    fun findActiveBoss(): WorldEntity? = entities.firstOrNull { it.kind.isBoss && !it.isDead }

    private fun dropLoot(e: WorldEntity) {
        when (e.kind) {
            EntityKind.COW -> {
                spawnDrop(ItemType.RAW_BEEF, 2, e.x, e.y + 0.5f, e.z)
                spawnDrop(ItemType.LEATHER, 2, e.x, e.y + 0.5f, e.z)
            }
            EntityKind.SHEEP -> {
                spawnDrop(ItemType.WOOL, 2, e.x, e.y + 0.5f, e.z)
                spawnDrop(ItemType.RAW_BEEF, 1, e.x, e.y + 0.5f, e.z)
            }
            EntityKind.PIG -> spawnDrop(ItemType.RAW_BEEF, 2, e.x, e.y + 0.5f, e.z)
            EntityKind.CHICKEN -> {
                spawnDrop(ItemType.FEATHER, 2, e.x, e.y + 0.5f, e.z)
                spawnDrop(ItemType.APPLE, 1, e.x, e.y + 0.5f, e.z)
            }
            EntityKind.WOLF -> spawnDrop(ItemType.LEATHER, 1, e.x, e.y + 0.5f, e.z)
            EntityKind.HORSE -> spawnDrop(ItemType.LEATHER, 3, e.x, e.y + 0.5f, e.z)
            EntityKind.VILLAGER -> Unit
            EntityKind.SKELETON -> {
                spawnDrop(ItemType.BONE, 2, e.x, e.y + 0.5f, e.z)
                spawnDrop(ItemType.ARROW, 3, e.x, e.y + 0.5f, e.z)
            }
            EntityKind.NIGHT_CRAWLER -> spawnDrop(ItemType.COAL, 2, e.x, e.y + 0.5f, e.z)
            EntityKind.SHADOW_MONSTER -> spawnDrop(ItemType.EMERALD, 1, e.x, e.y + 0.5f, e.z)
            EntityKind.CAVE_CREATURE -> spawnDrop(ItemType.IRON_INGOT, 1, e.x, e.y + 0.5f, e.z)
            EntityKind.OBSIDIAN_WARDEN -> {
                spawnDrop(ItemType.BOSS_SHARD, 2, e.x, e.y + 0.8f, e.z)
                spawnDrop(ItemType.DIAMOND, 3, e.x, e.y + 0.8f, e.z)
                spawnDrop(ItemType.EMERALD, 4, e.x, e.y + 0.8f, e.z)
                spawnDrop(ItemType.GOLD_INGOT, 4, e.x, e.y + 0.8f, e.z)
            }
        }
    }

    fun update(
        dt: Float,
        world: VoxelWorld,
        player: PlayerController,
        isNight: Boolean,
        mode: GameMode,
    ): CombatEvent {
        var totalPlayerDamage = 0f
        var xpGained = 0
        var killedKind: EntityKind? = null
        val pickedUp = mutableListOf<Pair<ItemType, Int>>()

        spawnTimer += dt
        if (spawnTimer > 3.2f) {
            spawnTimer = 0f
            maintainPopulation(world, player, isNight, mode)
        }

        val it = entities.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.isDead) {
                killedKind = e.kind
                it.remove()
                continue
            }
            val dist = hypot(e.x - player.x, e.z - player.z)
            if (dist > 68f && !e.kind.isBoss) {
                it.remove()
                continue
            }

            if (e.hurtTimer > 0f) e.hurtTimer -= dt
            if (e.attackCooldown > 0f) e.attackCooldown -= dt
            e.stateTimer -= dt

            val hostileActive = (e.kind.isHostile || e.provoked) && mode != GameMode.CREATIVE
            val aggroRange = if (e.kind.isBoss) 32f else 16f
            val attackRange = if (e.kind.isBoss) 2.65f else 1.85f
            if (hostileActive && dist < aggroRange && (isNight || e.y < 18f || e.provoked || e.kind.isBoss)) {
                e.aiState = if (dist < attackRange && kotlin.math.abs(e.y - player.y) < 2.4f) AiState.ATTACK else AiState.CHASE
            } else if (e.aiState == AiState.CHASE || e.aiState == AiState.ATTACK) {
                e.aiState = AiState.WANDER
                e.stateTimer = 2f
            }

            var targetSpeed = 0f
            when (e.aiState) {
                AiState.IDLE -> {
                    if (e.stateTimer <= 0f) {
                        e.aiState = AiState.WANDER
                        e.yaw = rng.nextFloat() * 360f
                        e.stateTimer = 2.5f + rng.nextFloat() * 3f
                    }
                }
                AiState.WANDER -> {
                    targetSpeed = when (e.kind) {
                        EntityKind.HORSE -> 2.2f
                        EntityKind.VILLAGER -> 0.85f
                        else -> 1.4f
                    }
                    if (e.stateTimer <= 0f) {
                        e.aiState = if (rng.nextFloat() < 0.45f) AiState.IDLE else AiState.WANDER
                        e.yaw = rng.nextFloat() * 360f
                        e.stateTimer = 2f + rng.nextFloat() * 3f
                    }
                }
                AiState.FLEE -> {
                    val awayYaw = Math.toDegrees(atan2((e.x - player.x).toDouble(), -(e.z - player.z).toDouble())).toFloat()
                    e.yaw = awayYaw
                    targetSpeed = 3.2f
                    if (e.stateTimer <= 0f) {
                        e.aiState = AiState.IDLE
                        e.stateTimer = 2f
                    }
                }
                AiState.CHASE -> {
                    val toYaw = Math.toDegrees(atan2((player.x - e.x).toDouble(), -(player.z - e.z).toDouble())).toFloat()
                    e.yaw = toYaw
                    targetSpeed = when (e.kind) {
                        EntityKind.OBSIDIAN_WARDEN -> 2.75f
                        EntityKind.SHADOW_MONSTER -> 3.0f
                        EntityKind.NIGHT_CRAWLER -> 2.6f
                        else -> 2.4f
                    }
                }
                AiState.ATTACK -> {
                    val toYaw = Math.toDegrees(atan2((player.x - e.x).toDouble(), -(player.z - e.z).toDouble())).toFloat()
                    e.yaw = toYaw
                    if (e.attackCooldown <= 0f && mode != GameMode.CREATIVE) {
                        val mult = if (mode == GameMode.HARDCORE) 1.55f else 1.0f
                        totalPlayerDamage += when (e.kind) {
                            EntityKind.OBSIDIAN_WARDEN -> 7.5f * mult
                            EntityKind.SHADOW_MONSTER -> 4.5f * mult
                            EntityKind.NIGHT_CRAWLER -> 3.5f * mult
                            EntityKind.CAVE_CREATURE -> 3.5f * mult
                            EntityKind.SKELETON -> 2.8f * mult
                            else -> 2.5f * mult
                        }
                        e.attackCooldown = if (e.kind.isBoss) 1.45f else 1.25f
                    }
                }
            }

            val rad = Math.toRadians(e.yaw.toDouble())
            val wishVx = sin(rad).toFloat() * targetSpeed
            val wishVz = -cos(rad).toFloat() * targetSpeed
            e.vx += (wishVx - e.vx) * (6f * dt).coerceAtMost(1f)
            e.vz += (wishVz - e.vz) * (6f * dt).coerceAtMost(1f)

            val inWater = world.isLiquid(floor(e.x).toInt(), floor(e.y + 0.3f).toInt(), floor(e.z).toInt())
            e.vy -= if (inWater) 5f * dt else 18f * dt
            if (inWater && e.vy < 0.5f) e.vy += 9f * dt

            val nextX = e.x + e.vx * dt
            val nextZ = e.z + e.vz * dt
            val blocked = world.isSolid(floor(nextX).toInt(), floor(e.y + 0.25f).toInt(), floor(nextZ).toInt())
            if (blocked) {
                val headClear = !world.isSolid(floor(nextX).toInt(), floor(e.y + 1.35f).toInt(), floor(nextZ).toInt())
                if (headClear && e.vy <= 0.1f) {
                    e.vy = 6.2f
                } else {
                    e.yaw += 110f
                }
            } else {
                e.x = nextX
                e.z = nextZ
            }

            val nextY = e.y + e.vy * dt
            if (world.isSolid(floor(e.x).toInt(), floor(nextY).toInt(), floor(e.z).toInt())) {
                e.y = floor(nextY).toFloat() + 1f
                e.vy = 0f
            } else {
                e.y = nextY
            }

            if (targetSpeed > 0.1f) {
                e.animPhase += dt * (4f + targetSpeed * 2.2f)
            }
        }

        // Update Arrows
        val aIt = arrows.iterator()
        while (aIt.hasNext()) {
            val a = aIt.next()
            a.life -= dt
            a.vy -= 14f * dt
            a.x += a.vx * dt
            a.y += a.vy * dt
            a.z += a.vz * dt
            if (a.life <= 0f || world.isSolid(floor(a.x).toInt(), floor(a.y).toInt(), floor(a.z).toInt())) {
                aIt.remove()
                continue
            }
            val hit = entities.firstOrNull {
                !it.isDead && it.kind != EntityKind.VILLAGER &&
                    hypot(it.x - a.x, it.z - a.z) < (if (it.kind.isBoss) 1.25f else 0.75f) &&
                    kotlin.math.abs(it.y + 0.85f - a.y) < (if (it.kind.isBoss) 1.6f else 0.9f)
            }
            if (hit != null) {
                xpGained += damageEntity(hit, 7f, a.x, a.z)
                aIt.remove()
            }
        }

        // Update Dropped Items + Magnetic Pickup
        val dIt = drops.iterator()
        while (dIt.hasNext()) {
            val d = dIt.next()
            d.age += dt
            if (d.age > 120f) {
                dIt.remove()
                continue
            }
            d.vy -= 12f * dt
            val ny = d.y + d.vy * dt
            if (world.isSolid(floor(d.x).toInt(), floor(ny).toInt(), floor(d.z).toInt())) {
                d.y = floor(ny).toFloat() + 1.05f
                d.vy = 0f
                d.vx *= 0.8f
                d.vz *= 0.8f
            } else {
                d.x += d.vx * dt
                d.y = ny
                d.z += d.vz * dt
            }
            val dist = hypot(d.x - player.x, d.z - player.z)
            if (d.age > 0.35f && dist < 2.2f && kotlin.math.abs(d.y - (player.y + 0.8f)) < 2.2f) {
                pickedUp.add(d.item to d.count)
                dIt.remove()
            }
        }

        return CombatEvent(totalPlayerDamage, xpGained, killedKind, pickedUp)
    }

    private fun maintainPopulation(world: VoxelWorld, player: PlayerController, isNight: Boolean, mode: GameMode) {
        val passiveCount = entities.count { !it.kind.isHostile && it.kind != EntityKind.VILLAGER }
        val hostileCount = entities.count { it.kind.isHostile && !it.kind.isBoss }

        if (passiveCount < 7) {
            val kinds = listOf(EntityKind.COW, EntityKind.SHEEP, EntityKind.PIG, EntityKind.CHICKEN, EntityKind.WOLF, EntityKind.HORSE)
            val kind = kinds[rng.nextInt(kinds.size)]
            val sx = (player.x + (rng.nextFloat() - 0.5f) * 32f).toInt()
            val sz = (player.z + (rng.nextFloat() - 0.5f) * 32f).toInt()
            if (hypot((sx - player.x), (sz - player.z)) > 7f) {
                val sy = world.getHighestSolidY(sx, sz)
                val b = world.getBlock(sx, sy, sz)
                if (b == BlockType.GRASS || b == BlockType.SNOW || b == BlockType.SAND) {
                    spawnEntity(kind, sx + 0.5f, sy + 1.1f, sz + 0.5f)
                }
            }
        }

        if (mode != GameMode.CREATIVE && isNight && hostileCount < 5) {
            val kinds = listOf(EntityKind.NIGHT_CRAWLER, EntityKind.SHADOW_MONSTER, EntityKind.SKELETON, EntityKind.CAVE_CREATURE)
            val kind = kinds[rng.nextInt(kinds.size)]
            val sx = (player.x + (rng.nextFloat() - 0.5f) * 34f).toInt()
            val sz = (player.z + (rng.nextFloat() - 0.5f) * 34f).toInt()
            if (hypot((sx - player.x), (sz - player.z)) > 11f) {
                val sy = world.getHighestSolidY(sx, sz)
                if (world.getBlock(sx, sy, sz).isSolid) {
                    spawnEntity(kind, sx + 0.5f, sy + 1.1f, sz + 0.5f)
                }
            }
        }
    }

    fun seedInitialCreatures(world: VoxelWorld, cx: Float, cz: Float) {
        val initial = listOf(
            EntityKind.COW to Pair(7, -8),
            EntityKind.SHEEP to Pair(-9, -6),
            EntityKind.PIG to Pair(11, 5),
            EntityKind.CHICKEN to Pair(-6, 9),
            EntityKind.HORSE to Pair(14, -12),
            EntityKind.WOLF to Pair(-13, -10),
        )
        for ((kind, offset) in initial) {
            val x = (cx + offset.first).toInt()
            val z = (cz + offset.second).toInt()
            val y = world.getHighestSolidY(x, z)
            if (world.getBlock(x, y, z).isSolid) {
                spawnEntity(kind, x + 0.5f, y + 1.1f, z + 0.5f)
            }
        }
        // Friendly Village Trader right outside spawn leading toward the village at chunk (1,0)
        val vx = 8
        val vz = 2
        val vy = world.getHighestSolidY(vx, vz)
        spawnEntity(EntityKind.VILLAGER, vx + 0.5f, vy + 1.1f, vz + 0.5f)
    }
}
