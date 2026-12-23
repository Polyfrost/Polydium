package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.ints.IntList
import net.minecraft.SharedConstants
import net.minecraft.core.MappedRegistry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.server.Bootstrap
import net.minecraft.tags.BlockTags
import net.minecraft.tags.TagLoader
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload
import net.minecraft.world.level.block.Blocks
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.compat.FlashbackTags

class FlashbackTagsTest {
    @Test
    fun keepsRecordedTagsAndAddsMissingOnesAsEmpty() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val blocks = BuiltInRegistries.BLOCK
        (blocks as MappedRegistry<*>).bindAllTagsToEmpty()
        blocks.freeze()
        val stone = blocks.wrapAsHolder(Blocks.STONE)
        val local = mapOf(BlockTags.SOUL_SPEED_BLOCKS to listOf(stone), BlockTags.CLIMBABLE to listOf(stone))
        blocks.prepareTagReload(TagLoader.LoadResult(Registries.BLOCK, local)).apply()

        val recorded = NetworkPayload(mapOf(BlockTags.CLIMBABLE.location() to IntList.of(5)))
        val filled = FlashbackTags.addMissing(Registries.BLOCK, recorded)
        assertEquals(IntList.of(5), filled.tags[BlockTags.CLIMBABLE.location()])
        assertEquals(IntList.of(), filled.tags[BlockTags.SOUL_SPEED_BLOCKS.location()])

        blocks.prepareTagReload(filled.resolve(blocks)).apply()
        assertTrue(blocks.get(BlockTags.SOUL_SPEED_BLOCKS).isPresent)
        assertTrue(blocks.get(BlockTags.SOUL_SPEED_BLOCKS).get().none())
    }

    @Test
    fun leavesDatapackRegistriesAlone() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        assertSame(NetworkPayload.EMPTY, FlashbackTags.addMissing(Registries.ENCHANTMENT, NetworkPayload.EMPTY))
    }
}
//?}
