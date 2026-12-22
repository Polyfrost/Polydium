package org.polyfrost.polydium.client.perf

import net.minecraft.SharedConstants
import net.minecraft.core.BlockPos
import net.minecraft.server.Bootstrap
import net.minecraft.world.level.EmptyBlockGetter
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.RedstoneLampBlock
import net.minecraft.world.level.block.StairBlock
import net.minecraft.world.level.block.state.BlockState
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InvisibleBlockUpdatesTest {
    private fun same(old: BlockState, current: BlockState) =
        InvisibleBlockUpdates.sameMeshInputs(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, old, current)

    @Test
    fun `only states that light and occlude alike match`() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val leaves = Blocks.OAK_LEAVES.defaultBlockState()
        val lamp = Blocks.REDSTONE_LAMP.defaultBlockState()
        val stairs = Blocks.OAK_STAIRS.defaultBlockState()
        assertTrue(same(leaves, leaves.cycle(LeavesBlock.DISTANCE)))
        assertFalse(same(lamp, lamp.cycle(RedstoneLampBlock.LIT)))
        assertFalse(same(stairs, stairs.cycle(StairBlock.FACING)))
    }
}
