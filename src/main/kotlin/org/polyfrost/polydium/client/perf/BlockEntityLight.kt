package org.polyfrost.polydium.client.perf

import com.mojang.blaze3d.systems.RenderSystem
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

import java.util.Arrays

// Ported from Argentum with permission from rdh
object BlockEntityLight {
    interface Access {
        fun `polydium$cachedLight`(generation: Int, state: BlockState): Int

        fun `polydium$cacheLight`(generation: Int, state: BlockState, light: Int)
    }

    private val LIMIT: Int = Integer.getInteger("polydium.blockEntityLightSections", 1 shl 19)
    internal const val GROW_SLACK = 8

    private val COLUMNS = Long2ObjectOpenHashMap<Column>()
    private var sections = 0
    private var counter = 0
    private var floor = 0

    @JvmStatic @Synchronized fun generation(blockX: Int, blockY: Int, blockZ: Int): Int {
        val column = COLUMNS[columnKey(blockX shr 4, blockZ shr 4)]
        return Math.max(if (column == null) 0 else column.get(blockY shr 4), floor)
    }

    @JvmStatic fun invalidateAround(sectionX: Int, sectionY: Int, sectionZ: Int) {
        invalidate(sectionX - 1, sectionY - 1, sectionZ - 1, sectionX + 1, sectionY + 1, sectionZ + 1)
    }

    @JvmStatic @Synchronized fun invalidate(minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int) {
        if (sections > LIMIT) {
            clear()
        }
        if (minY > maxY) {
            return
        }
        val generation = ++counter
        for (x in minX..maxX) {
            for (z in minZ..maxZ) {
                val key = columnKey(x, z)
                var column: Column? = COLUMNS[key]
                if (column == null) {
                    column = Column()
                    COLUMNS.put(key, column)
                }
                sections += column.fill(minY, maxY, generation)
            }
        }
    }

    @JvmStatic @Synchronized fun forgetChunk(chunkX: Int, chunkZ: Int) {
        val column = COLUMNS.remove(columnKey(chunkX, chunkZ))
        if (column != null) {
            sections -= column.generations.size
        }
    }

    @JvmStatic @Synchronized fun clear() {
        COLUMNS.clear()
        COLUMNS.trim()
        sections = 0
        floor = ++counter
    }

    @JvmStatic private fun columnKey(sectionX: Int, sectionZ: Int): Long = (sectionX.toLong() shl 32) or (sectionZ.toLong() and 0xFFFFFFFFL)

    private class Column {
        private var minY = 0

        @JvmField var generations = IntArray(0)

        fun get(y: Int): Int {
            val index = y - minY
            return if (index >= 0 && index < generations.size) generations[index] else 0
        }

        fun fill(fromY: Int, toY: Int, generation: Int): Int {
            var grown = 0
            val maxY = minY + generations.size - 1
            if (generations.size == 0) {
                minY = fromY
                generations = IntArray(toY - fromY + 1)
                grown = generations.size
            } else if (fromY < minY || toY > maxY) {
                val newMin = if (fromY < minY) fromY - GROW_SLACK else minY
                val newMax = if (toY > maxY) toY + GROW_SLACK else maxY
                val resized = IntArray(newMax - newMin + 1)
                System.arraycopy(generations, 0, resized, minY - newMin, generations.size)
                grown = resized.size - generations.size
                minY = newMin
                generations = resized
            }
            Arrays.fill(generations, fromY - minY, toY - minY + 1, generation)
            return grown
        }
    }

    @JvmStatic fun generation(blockEntity: BlockEntity): Int {
        if (!usable(blockEntity)) {
            return -1
        }
        val pos = blockEntity.blockPos
        return generation(pos.x, pos.y, pos.z)
    }

    @JvmStatic fun cached(blockEntity: BlockEntity): Int = cached(blockEntity, generation(blockEntity))

    @JvmStatic fun cached(blockEntity: BlockEntity, generation: Int): Int = if (generation == -1) -1 else blockEntity.uncheckedCast<Access>().`polydium$cachedLight`(generation, blockEntity.blockState)

    @JvmStatic fun store(blockEntity: BlockEntity, generation: Int, light: Int) {
        if (generation != -1) {
            blockEntity.uncheckedCast<Access>().`polydium$cacheLight`(generation, blockEntity.blockState, light)
        }
    }

    @JvmStatic private fun usable(blockEntity: BlockEntity): Boolean = blockEntity is Access && blockEntity.level === Minecraft.getInstance().level && RenderSystem.isOnRenderThread()
}
