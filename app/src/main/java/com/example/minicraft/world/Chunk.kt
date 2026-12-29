package com.example.minicraft.world

import com.example.minicraft.core.BlockType

class Chunk(val chunkX: Int, val chunkZ: Int) {
    val blocks = ByteArray(SIZE_X * SIZE_Y * SIZE_Z)
    @Volatile
    var isDirty: Boolean = true
    @Volatile
    var isMeshUploaded: Boolean = false

    fun getBlock(lx: Int, y: Int, lz: Int): BlockType {
        if (lx !in 0 until SIZE_X || y !in 0 until SIZE_Y || lz !in 0 until SIZE_Z) {
            return BlockType.AIR
        }
        return BlockType.fromId(blocks[index(lx, y, lz)])
    }

    fun getBlockId(lx: Int, y: Int, lz: Int): Byte {
        if (lx !in 0 until SIZE_X || y !in 0 until SIZE_Y || lz !in 0 until SIZE_Z) {
            return 0
        }
        return blocks[index(lx, y, lz)]
    }

    fun setBlock(lx: Int, y: Int, lz: Int, type: BlockType) {
        if (lx !in 0 until SIZE_X || y !in 0 until SIZE_Y || lz !in 0 until SIZE_Z) return
        val idx = index(lx, y, lz)
        if (blocks[idx] != type.id) {
            blocks[idx] = type.id
            isDirty = true
        }
    }

    companion object {
        const val SIZE_X = 16
        const val SIZE_Y = 64
        const val SIZE_Z = 16
        const val SEA_LEVEL = 22

        fun index(lx: Int, y: Int, lz: Int): Int = (y * SIZE_Z + lz) * SIZE_X + lx

        fun key(cx: Int, cz: Int): Long = (cx.toLong() shl 32) or (cz.toLong() and 0xFFFFFFFFL)
        fun keyX(key: Long): Int = (key shr 32).toInt()
        fun keyZ(key: Long): Int = key.toInt()
    }
}
