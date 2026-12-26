package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.minecraft.client.multiplayer.ClientChunkCache
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.SectionPos
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.ChunkAccess
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.level.chunk.LevelChunkSection
import net.minecraft.world.level.chunk.PalettedContainer
import net.minecraft.world.level.chunk.status.ChunkStatus
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

import java.lang.invoke.VarHandle

interface ParticleCollisionReach {
    fun `polydium$paletteVersion`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$bumpPaletteVersion`() {
        throw UnsupportedOperationException()
    }

    fun `polydium$detachPaletteVersion`() {
        throw UnsupportedOperationException()
    }

    fun `polydium$reachCode`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$setReachCode`(code: Int) {
        throw UnsupportedOperationException()
    }
}

object ParticleAirCollision {
    private const val EPSILON = 1.0E-7
    private const val TYPE_FACE = 1
    private const val TYPE_EDGE = 2
    private const val TYPE_CORNER = 3

    @Suppress("CyclomaticComplexMethod") // one pass over every shape type, split up it would allocate or repeat lookups
    @JvmStatic fun collide(level: Level, context: CollisionContext, box: AABB, movement: Vec3, memo: Memo?): Vec3? {
        //? if < 26.4 {
        /*if (level.isDebug)
            return null
        *///?}
        val dx = movement.x
        val dy = movement.y
        val dz = movement.z
        val minX = Mth.floor(box.minX + Math.min(dx, 0.0) - EPSILON) - 1
        val maxX = Mth.floor(box.maxX + Math.max(dx, 0.0) + EPSILON) + 1
        val minY = Mth.floor(box.minY + Math.min(dy, 0.0) - EPSILON) - 1
        val maxY = Mth.floor(box.maxY + Math.max(dy, 0.0) + EPSILON) + 1
        val minZ = Mth.floor(box.minZ + Math.min(dz, 0.0) - EPSILON) - 1
        val maxZ = Mth.floor(box.maxZ + Math.max(dz, 0.0) + EPSILON) + 1
        val clientChunks = if (level is ClientLevel) level.chunkSource else null
        if (memo != null && memo.matches(minX, minY, minZ, maxX, maxY, maxZ))
            return movement
        var only: LevelChunkSection? = null
        var onlyStates: PalettedContainer<BlockState>? = null
        var onlyVersion = 0
        var memoizable = memo != null && clientChunks != null
        var pos: BlockPos.MutableBlockPos? = null
        var swept = box
        var sweptShape: VoxelShape? = null
        var shapes: MutableList<VoxelShape>? = null

        val maxChunkX = SectionPos.blockToSectionCoord(maxX)
        val maxChunkZ = SectionPos.blockToSectionCoord(maxZ)
        for (chunkX in SectionPos.blockToSectionCoord(minX)..maxChunkX) {
            for (chunkZ in SectionPos.blockToSectionCoord(minZ)..maxChunkZ) {
                val getter = chunkAt(level, clientChunks, chunkX, chunkZ)
                if (getter == null) {
                    memoizable = false
                    continue
                }
                if (getter !is ChunkAccess)
                    return null

                val fromX = Math.max(minX, chunkX shl 4)
                val toX = Math.min(maxX, (chunkX shl 4) + 15)
                val fromZ = Math.max(minZ, chunkZ shl 4)
                val toZ = Math.min(maxZ, (chunkZ shl 4) + 15)
                //? if >= 1.21.4 {
                val bottom = Math.max(minY, getter.minY)
                val top = Math.min(maxY, getter.maxY)
                //?} else {
                /*val bottom = Math.max(minY, getter.minBuildHeight)
                val top = Math.min(maxY, getter.maxBuildHeight - 1)
                *///?}
                val sections = getter.sections
                val maxSectionY = SectionPos.blockToSectionCoord(top)
                for (sectionY in SectionPos.blockToSectionCoord(bottom)..maxSectionY) {
                    val section = sections[getter.getSectionIndexFromSectionY(sectionY)]
                    if (only != null)
                        memoizable = false
                    only = section
                    val states = section.states
                    onlyStates = states
                    onlyVersion = version(states)
                    if (section.hasOnlyAir())
                        continue

                    val inset = if (mayReachNeighborCells(states, onlyVersion, section)) 0 else 1
                    val fromY = Math.max(Math.max(bottom, minY + inset), sectionY shl 4)
                    val toY = Math.min(Math.min(top, maxY - inset), (sectionY shl 4) + 15)
                    val insetToZ = Math.min(toZ, maxZ - inset)
                    val insetToX = Math.min(toX, maxX - inset)
                    for (y in fromY..toY) {
                        val yFaces = if (y == minY || y == maxY) 1 else 0
                        for (z in Math.max(fromZ, minZ + inset)..insetToZ) {
                            val yzFaces = yFaces + (if (z == minZ || z == maxZ) 1 else 0)
                            for (x in Math.max(fromX, minX + inset)..insetToX) {
                                val type = yzFaces + (if (x == minX || x == maxX) 1 else 0)
                                if (type == TYPE_CORNER)
                                    continue
                                val state = section.getBlockState(x and 15, y and 15, z and 15)
                                if (state.isAir || (type == TYPE_FACE && !state.hasLargeCollisionShape()) || (type == TYPE_EDGE && !state.`is`(Blocks.MOVING_PISTON)))
                                    continue
                                if (pos == null) {
                                    pos = BlockPos.MutableBlockPos()
                                    swept = box.expandTowards(movement)
                                }
                                pos.set(x, y, z)
                                //? if >= 26.2 {
                                var shape = context.getCollisionShape(state, level, pos)
                                //?} else {
                                /*var shape = state.getCollisionShape(level, pos, context)
                                *///?}
                                if (!mayCollide(shape, swept, x, y, z))
                                    continue
                                val full = shape === Shapes.block()
                                shape = shape.move(x.toDouble(), y.toDouble(), z.toDouble())
                                if (!full) {
                                    if (sweptShape == null)
                                        sweptShape = Shapes.create(swept)
                                    if (!Shapes.joinIsNotEmpty(shape, sweptShape, BooleanOp.AND))
                                        continue
                                }
                                if (shapes == null)
                                    shapes = ArrayList(4)
                                shapes.add(shape)
                            }
                        }
                    }
                }
            }
        }
        if (shapes != null)
            return Entity.collideWithShapes(movement, box, shapes)
        if (memoizable && memo != null && only != null && onlyStates != null && pos == null && onlyVersion >= 0)
            memo.remember(only, onlyStates, onlyVersion, minX, minY, minZ, maxX, maxY, maxZ)
        return movement
    }

    @JvmStatic private fun chunkAt(level: Level, clientChunks: ClientChunkCache?, chunkX: Int, chunkZ: Int): BlockGetter? = if (clientChunks != null) clientChunks.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) else level.getChunkForCollisions(chunkX, chunkZ)

    class Memo {
        private var section: LevelChunkSection? = null
        private var states: PalettedContainer<BlockState>? = null
        private var version = 0
        private var minX = 0
        private var minY = 0
        private var minZ = 0
        private var maxX = 0
        private var maxY = 0
        private var maxZ = 0

        internal fun matches(minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int): Boolean {
            val section = this.section
            val states = this.states
            return section != null && states != null
                && this.minX == minX && this.minY == minY && this.minZ == minZ
                && this.maxX == maxX && this.maxY == maxY && this.maxZ == maxZ
                && section.states === states && version(states) == this.version
        }

        internal fun remember(section: LevelChunkSection, states: PalettedContainer<BlockState>, version: Int, minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int) {
            this.section = section
            this.states = states
            this.version = version
            this.minX = minX
            this.minY = minY
            this.minZ = minZ
            this.maxX = maxX
            this.maxY = maxY
            this.maxZ = maxZ
        }
    }

    @JvmStatic fun detach(chunk: LevelChunk) {
        for (section in chunk.sections)
            section.states.`polydium$detachPaletteVersion`()
    }

    @JvmStatic internal fun version(states: PalettedContainer<BlockState>): Int {
        val version = states.`polydium$paletteVersion`()
        VarHandle.acquireFence()
        return version
    }

    @JvmStatic private fun mayReachNeighborCells(states: PalettedContainer<BlockState>, paletteVersion: Int, section: LevelChunkSection): Boolean {
        val reach = states
        val version = paletteVersion and 0x3FFFFFFF
        val code = reach.`polydium$reachCode`()
        if (code ushr 1 == version)
            return (code and 1) != 0
        val reaches = section.maybeHas { state -> reachesNeighborCells(state) }
        reach.`polydium$setReachCode`((version shl 1) or (if (reaches) 1 else 0))
        return reaches
    }

    @JvmStatic private fun reachesNeighborCells(state: BlockState): Boolean = state.hasLargeCollisionShape() || state.`is`(Blocks.MOVING_PISTON)

    @JvmStatic private fun mayCollide(shape: VoxelShape, box: AABB, x: Int, y: Int, z: Int): Boolean {
        if (shape === Shapes.block())
            return box.intersects(x.toDouble(), y.toDouble(), z.toDouble(), x + 1.0, y + 1.0, z + 1.0)
        return !shape.isEmpty
            && shape.min(Direction.Axis.X) + x < box.maxX && shape.max(Direction.Axis.X) + x > box.minX
            && shape.min(Direction.Axis.Y) + y < box.maxY && shape.max(Direction.Axis.Y) + y > box.minY
            && shape.min(Direction.Axis.Z) + z < box.maxZ && shape.max(Direction.Axis.Z) + z > box.minZ
    }
}
//?}
