package org.polyfrost.polydium.client.perf

//? if >= 26.1 {
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry
//?} else {
/*import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry
*///?}
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids

object EnclosedFluid {
    private val NEIGHBORS = arrayOf(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)

    @JvmStatic fun enclosed(level: BlockGetter, pos: BlockPos, fluidState: FluidState, neighbor: BlockPos.MutableBlockPos): Boolean {
        val fluid = fluidState.type

        //? if >= 26.4 {
        if (fluid !== Fluids.WATER && fluid !== Fluids.LAVA)
        //?} else
        //if (!fluid.isSame(Fluids.WATER) && !fluid.isSame(Fluids.LAVA))
            return false

        //? if >= 26.1 {
        if (FluidRenderingRegistry.getOverride(fluid) != null)
        //?} else
        /*if (FluidRenderHandlerRegistry.INSTANCE.getOverride(fluid) != null)*/
            return false

        for (direction in NEIGHBORS) {
            //? if >= 26.4 {
            if (!level.getBlockState(neighbor.setWithOffset(pos, direction)).fluidState.`is`(fluid))
            //?} else
            //if (!level.getBlockState(neighbor.setWithOffset(pos, direction)).fluidState.type.isSame(fluid))
                return false
        }

        return true
    }
}
