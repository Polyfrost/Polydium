package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import java.lang.ref.WeakReference
import net.minecraft.core.BlockPos
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.ChunkAccess
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

object EntityShadowBlockCache {
    private val NONE = Entry(Shapes.empty(), 0)
    private val ENTRIES = Long2ObjectOpenHashMap<Entry>()

    private var tick = -1L
    private var level = WeakReference<LevelReader>(null)

    @JvmStatic fun get(currentLevel: LevelReader, pos: BlockPos, chunk: ChunkAccess): Entry? {
        if (PerfClock.tick != tick || level.get() !== currentLevel) {
            ENTRIES.clear()
            tick = PerfClock.tick
            level = WeakReference(currentLevel)
        }
        val key = pos.asLong()
        var entry: Entry? = ENTRIES[key]
        if (entry == null) {
            entry = compute(currentLevel, pos, chunk)
            ENTRIES.put(key, entry)
        }
        return if (entry === NONE) null else entry
    }

    @JvmStatic private fun compute(level: LevelReader, pos: BlockPos, chunk: ChunkAccess): Entry {
        val belowPos = pos.below()
        val belowState = chunk.getBlockState(belowPos)
        if (belowState.renderShape == RenderShape.INVISIBLE) {
            return NONE
        }
        val brightness = level.getMaxLocalRawBrightness(pos)
        if (brightness <= 3 || !belowState.isCollisionShapeFullBlock(chunk, belowPos)) {
            return NONE
        }
        val shape = belowState.getShape(chunk, belowPos)
        return if (shape.isEmpty) NONE else Entry(shape, brightness)
    }

    @JvmRecord data class Entry(val shape: VoxelShape, val brightness: Int)
}
//?}
