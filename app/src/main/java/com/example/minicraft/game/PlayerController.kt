package com.example.minicraft.game

import com.example.minicraft.core.CameraMode
import com.example.minicraft.world.Chunk
import com.example.minicraft.world.VoxelWorld
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

class PlayerController {
    var x: Float = 0.5f
    var y: Float = 30f
    var z: Float = 0.5f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f

    var yaw: Float = 0f // degrees, 0 = -Z
    var pitch: Float = -10f // degrees, positive = up
    var smoothYaw: Float = 0f
    var smoothPitch: Float = -10f
    var currentFov: Float = 68f
    var cameraShakeAmount: Float = 0f
    private var shakePhase: Float = 0f

    var onGround: Boolean = false
    var isInWater: Boolean = false
    var isEyeUnderwater: Boolean = false
    var isInLava: Boolean = false
    var isCrouching: Boolean = false
    var isSprinting: Boolean = false
    var isFlying: Boolean = false

    var headBobPhase: Float = 0f
    var headBobAmount: Float = 0f
    var walkAnimPhase: Float = 0f
    var swingProgress: Float = 0f
    var stepAccumulator: Float = 0f
    var lastFootstepTriggered: Boolean = false
    var lastFallDamage: Float = 0f
    var justEnteredWater: Boolean = false
    private var peakFallY: Float = 30f

    val width = 0.6f
    val halfWidth = width / 2f
    val height: Float get() = if (isCrouching) 1.48f else 1.82f
    val eyeHeight: Float get() = if (isCrouching) 1.32f else 1.62f

    fun eyeX(): Float = x
    fun eyeY(): Float = y + eyeHeight + if (onGround && !isFlying) sin(headBobPhase * 2f) * 0.045f * headBobAmount else 0f
    fun eyeZ(): Float = z

    fun lookDirX(): Float {
        val yawRad = Math.toRadians(yaw.toDouble())
        val pitchRad = Math.toRadians(pitch.toDouble())
        return (sin(yawRad) * cos(pitchRad)).toFloat()
    }

    fun lookDirY(): Float {
        val pitchRad = Math.toRadians(pitch.toDouble())
        return sin(pitchRad).toFloat()
    }

    fun lookDirZ(): Float {
        val yawRad = Math.toRadians(yaw.toDouble())
        val pitchRad = Math.toRadians(pitch.toDouble())
        return (-cos(yawRad) * cos(pitchRad)).toFloat()
    }

    fun addCameraShake(intensity: Float) {
        cameraShakeAmount = (cameraShakeAmount + intensity).coerceIn(0f, 1.0f)
    }

    fun updateCameraEffects(dt: Float, cinematicEnabled: Boolean, bossNearby: Boolean) {
        shakePhase += dt * 38f
        cameraShakeAmount = (cameraShakeAmount - dt * 2.8f).coerceAtLeast(0f)

        // Smooth angular interpolation while handling 360° wraparound
        var dYaw = yaw - smoothYaw
        while (dYaw > 180f) dYaw -= 360f
        while (dYaw < -180f) dYaw += 360f
        val blend = if (cinematicEnabled) (dt * 18f).coerceIn(0f, 1f) else 1f
        smoothYaw += dYaw * blend
        smoothPitch += (pitch - smoothPitch) * blend

        val targetFov = when {
            !cinematicEnabled -> 68f
            isEyeUnderwater -> 58f
            bossNearby && isSprinting -> 79f
            isSprinting -> 75f
            isFlying -> 74f
            bossNearby -> 72f
            else -> 68f
        }
        currentFov += (targetFov - currentFov) * (dt * 7.5f).coerceIn(0f, 1f)
    }

    fun computeCameraPosition(world: VoxelWorld, cameraMode: CameraMode): Triple<Float, Float, Float> {
        val sx = sin(shakePhase) * 0.09f * cameraShakeAmount
        val sy = cos(shakePhase * 1.3f) * 0.08f * cameraShakeAmount
        val ex = eyeX() + sx
        val ey = eyeY() + sy
        val ez = eyeZ()
        if (cameraMode == CameraMode.FIRST_PERSON) return Triple(ex, ey, ez)
        val dx = lookDirX()
        val dy = lookDirY()
        val dz = lookDirZ()
        var dist = 4.2f
        val hit = world.raycast(ex, ey, ez, -dx, -dy, -dz, dist)
        if (hit != null) {
            dist = (hit.distance - 0.35f).coerceAtLeast(0.8f)
        }
        return Triple(ex - dx * dist, ey - dy * dist + 0.35f, ez - dz * dist)
    }

    fun turn(deltaYaw: Float, deltaPitch: Float, invertY: Boolean) {
        yaw = (yaw + deltaYaw) % 360f
        val pDelta = if (invertY) deltaPitch else -deltaPitch
        pitch = (pitch + pDelta).coerceIn(-86f, 86f)
    }

    fun intersectsBlock(bx: Int, by: Int, bz: Int): Boolean {
        val pMinX = x - halfWidth + 0.02f
        val pMaxX = x + halfWidth - 0.02f
        val pMinY = y + 0.02f
        val pMaxY = y + height - 0.02f
        val pMinZ = z - halfWidth + 0.02f
        val pMaxZ = z + halfWidth - 0.02f
        return pMaxX > bx && pMinX < bx + 1 &&
            pMaxY > by && pMinY < by + 1 &&
            pMaxZ > bz && pMinZ < bz + 1
    }

    fun triggerSwing() {
        if (swingProgress <= 0f) swingProgress = 1f
    }

    fun update(
        dt: Float,
        world: VoxelWorld,
        moveForward: Float,
        moveRight: Float,
        jumpHeld: Boolean,
        crouchHeld: Boolean,
        allowFlying: Boolean,
    ) {
        lastFootstepTriggered = false
        lastFallDamage = 0f

        if (!allowFlying) isFlying = false
        isCrouching = crouchHeld && !isFlying

        val feetBlock = world.getBlock(floor(x).toInt(), floor(y + 0.15f).toInt(), floor(z).toInt())
        val midBlock = world.getBlock(floor(x).toInt(), floor(y + 0.85f).toInt(), floor(z).toInt())
        val eyeBlock = world.getBlock(floor(x).toInt(), floor(eyeY()).toInt(), floor(z).toInt())

        val wasInWater = isInWater
        isInWater = feetBlock == com.example.minicraft.core.BlockType.WATER || midBlock == com.example.minicraft.core.BlockType.WATER
        justEnteredWater = !wasInWater && isInWater
        isInLava = feetBlock == com.example.minicraft.core.BlockType.LAVA || midBlock == com.example.minicraft.core.BlockType.LAVA
        isEyeUnderwater = eyeBlock == com.example.minicraft.core.BlockType.WATER

        val yawRad = Math.toRadians(yaw.toDouble())
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = -cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        var wishX = fwdX * moveForward + rightX * moveRight
        var wishZ = fwdZ * moveForward + rightZ * moveRight
        val wishLen = sqrt(wishX * wishX + wishZ * wishZ)
        if (wishLen > 1f) {
            wishX /= wishLen
            wishZ /= wishLen
        }

        isSprinting = moveForward > 0.85f && !isCrouching && !isInWater
        val baseSpeed = when {
            isFlying -> 10.5f
            isInWater -> 3.4f
            isCrouching -> 2.4f
            isSprinting -> 6.8f
            else -> 4.7f
        }

        val accel = if (onGround || isFlying) 18f else 7f
        vx += (wishX * baseSpeed - vx) * (accel * dt).coerceAtMost(1f)
        vz += (wishZ * baseSpeed - vz) * (accel * dt).coerceAtMost(1f)

        if (isFlying) {
            var targetVy = 0f
            if (jumpHeld) targetVy = 7.2f
            if (crouchHeld) targetVy = -7.2f
            vy += (targetVy - vy) * (10f * dt).coerceAtMost(1f)
            peakFallY = y
        } else if (isInWater || isInLava) {
            vy -= 6.5f * dt
            if (jumpHeld) vy = if (isInWater) 4.4f else 3.2f
            vy = vy.coerceIn(-4.2f, 5.2f)
            peakFallY = y
        } else {
            vy -= 22.5f * dt
            if (jumpHeld && onGround) {
                vy = 8.4f
                onGround = false
                peakFallY = y
            }
            if (vy < -32f) vy = -32f
        }

        // Axis-separated collision resolution
        val wasOnGround = onGround
        onGround = false

        val dx = vx * dt
        val newX = x + dx
        if (!collides(world, newX, y, z)) {
            if (!(isCrouching && wasOnGround && !hasGroundBelow(world, newX, y, z))) {
                x = newX
            } else {
                vx = 0f
            }
        } else {
            vx = 0f
        }

        val dz = vz * dt
        val newZ = z + dz
        if (!collides(world, x, y, newZ)) {
            if (!(isCrouching && wasOnGround && !hasGroundBelow(world, x, y, newZ))) {
                z = newZ
            } else {
                vz = 0f
            }
        } else {
            vz = 0f
        }

        val dy = vy * dt
        val newY = y + dy
        if (!collides(world, x, newY, z)) {
            y = newY
            if (vy > 0f || isFlying) peakFallY = y
        } else {
            if (vy < 0f) {
                onGround = true
                // Compute fall damage if fell > 3.8 blocks
                val fallDist = peakFallY - y
                if (!wasOnGround && fallDist > 3.8f && !isInWater && !isFlying) {
                    lastFallDamage = ((fallDist - 3.2f) * 1.6f).coerceAtMost(18f)
                }
                y = floor(y).toFloat() + 0.001f
            }
            vy = 0f
            peakFallY = y
        }

        // World bottom safety
        if (y < 1f) {
            y = world.getHighestSolidY(floor(x).toInt(), floor(z).toInt()) + 2f
            vy = 0f
            peakFallY = y
        }
        if (y > Chunk.SIZE_Y + 24f) {
            y = Chunk.SIZE_Y + 24f
            vy = 0f
        }

        // Animations
        val horizSpeed = sqrt(vx * vx + vz * vz)
        if (horizSpeed > 0.25f && (onGround || isInWater)) {
            val rate = if (isSprinting) 9.5f else 6.8f
            headBobPhase += dt * rate
            walkAnimPhase += dt * rate
            headBobAmount += (1f - headBobAmount) * (10f * dt).coerceAtMost(1f)
            if (onGround) {
                stepAccumulator += horizSpeed * dt
                if (stepAccumulator >= 1.85f) {
                    stepAccumulator = 0f
                    lastFootstepTriggered = true
                }
            }
        } else {
            headBobAmount *= (1f - 8f * dt).coerceAtLeast(0f)
        }

        if (swingProgress > 0f) {
            swingProgress = (swingProgress - dt * 4.8f).coerceAtLeast(0f)
        }
    }

    private fun hasGroundBelow(world: VoxelWorld, px: Float, py: Float, pz: Float): Boolean {
        return collides(world, px, py - 0.35f, pz)
    }

    private fun collides(world: VoxelWorld, px: Float, py: Float, pz: Float): Boolean {
        val minX = floor(px - halfWidth).toInt()
        val maxX = floor(px + halfWidth).toInt()
        val minY = floor(py).toInt()
        val maxY = floor(py + height - 0.01f).toInt()
        val minZ = floor(pz - halfWidth).toInt()
        val maxZ = floor(pz + halfWidth).toInt()
        for (by in minY..maxY) {
            for (bz in minZ..maxZ) {
                for (bx in minX..maxX) {
                    if (world.isSolid(bx, by, bz)) return true
                }
            }
        }
        return false
    }

    fun speedRatio(): Float = (abs(vx) + abs(vz)).coerceIn(0f, 10f) / 10f
}
