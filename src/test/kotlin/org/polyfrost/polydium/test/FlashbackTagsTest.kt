package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import com.google.gson.JsonParser
import com.mojang.serialization.JsonOps
import it.unimi.dsi.fastutil.ints.IntList
import java.util.stream.Stream
import net.minecraft.SharedConstants
import net.minecraft.core.HolderLookup
import net.minecraft.core.HolderLookup.RegistryLookup
import net.minecraft.core.MappedRegistry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.RegistryOps
import net.minecraft.server.Bootstrap
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.tags.TagLoader
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.level.block.Blocks
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.compat.FlashbackTags

class FlashbackTagsTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun bindRegistries() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
            for (registry in listOf(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.ENTITY_TYPE)) {
                (registry as MappedRegistry<*>).bindAllTagsToEmpty()
                registry.freeze()
            }
        }
    }

    @Test
    fun keepsRecordedTagsAndAddsMissingOnesAsEmpty() {
        val blocks = BuiltInRegistries.BLOCK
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
        assertSame(NetworkPayload.EMPTY, FlashbackTags.addMissing(Registries.ENCHANTMENT, NetworkPayload.EMPTY))
    }

    @Test
    fun createsTagsOnlyRecordedEntriesReference() {
        val items = BuiltInRegistries.ITEM
        val stone = items.wrapAsHolder(Items.STONE)
        items.prepareTagReload(TagLoader.LoadResult(Registries.ITEM, mapOf(ItemTags.SWORDS to listOf(stone)))).apply()
        val enchantment = JsonParser.parseString(
            """{"description":"Spiteful","supported_items":"#nova_structures:enchantable/combat_weapons",
            "primary_items":"#minecraft:swords","weight":1,"max_level":1,"anvil_cost":2,"slots":["mainhand"],
            "min_cost":{"base":1,"per_level_above_first":0},"max_cost":{"base":1,"per_level_above_first":0}}"""
        )
        fun parse(lookup: RegistryLookup<*>) =
            Enchantment.DIRECT_CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, HolderLookup.Provider.create(Stream.of(lookup))), enchantment)

        val error = parse(items).error().orElseThrow().message()
        assertTrue(error.contains("Missing tag: 'nova_structures:enchantable/combat_weapons'"), error)

        val parsed = parse(FlashbackTags.createMissing(items)).getOrThrow()
        assertEquals(0, parsed.definition().supportedItems().size())
        assertEquals(listOf(stone), parsed.definition().primaryItems().orElseThrow().toList())
        assertEquals(listOf(stone), items.get(ItemTags.SWORDS).orElseThrow().toList())
        assertTrue(stone.`is`(ItemTags.SWORDS))
        assertTrue(parse(items).isSuccess)
    }

    @Test
    fun createsMissingTagsFromSeveralThreads() {
        val entities = BuiltInRegistries.ENTITY_TYPE

        @Suppress("UNCHECKED_CAST") // createMissing wraps the registry it is given, so the element type stays the same
        val lookup = FlashbackTags.createMissing(entities) as RegistryLookup<EntityType<*>>
        val keys = (0 until 200).map { TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("nova_structures:tag_$it")) }
        keys.parallelStream().forEach { assertEquals(0, lookup.get(it).orElseThrow().size()) }
        keys.forEach { assertTrue(entities.get(it).isPresent) }
    }
}
//?}
