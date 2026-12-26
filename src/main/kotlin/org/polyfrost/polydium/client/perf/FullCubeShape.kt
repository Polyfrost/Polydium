package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.minecraft.core.Direction
import net.minecraft.world.level.block.Block
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

object FullCubeShape {
    private val AXES = Direction.Axis.values()

    @JvmStatic fun canonical(face: VoxelShape): VoxelShape {
        if (face === Shapes.block() || face.isEmpty) {
            return face
        }
        for (axis in AXES) {
            if (face.min(axis) > 1.0E-7 || face.max(axis) < 1.0 - 1.0E-7) {
                return face
            }
        }
        return if (Block.isShapeFullBlock(face)) Shapes.block() else face
    }
}
//?}
