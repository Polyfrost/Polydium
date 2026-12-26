package org.polyfrost.polydium.compat

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.ints.IntList
import java.util.Optional
import net.minecraft.core.Holder
import net.minecraft.core.HolderLookup.RegistryLookup
import net.minecraft.core.HolderSet
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.TagKey
import net.minecraft.tags.TagLoader
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload

object FlashbackTags {
    // A tag the recorded server never sent acts as empty in game, but entries that reference an absent tag fail to parse.
    @JvmStatic fun addMissing(key: ResourceKey<out Registry<*>>, recorded: NetworkPayload): NetworkPayload {
        val registry = BuiltInRegistries.REGISTRY.getValue(key.identifier())
        if (registry == null) return recorded
        val tags = HashMap<Identifier, IntList>(recorded.tags)
        registry.tags.forEach { tag -> tags.putIfAbsent(tag.key().location(), IntList.of()) }
        return NetworkPayload(tags)
    }

    // Recorded datapack entries can reference tags that neither the recording nor the local game has.
    @JvmStatic fun createMissing(lookup: RegistryLookup<*>): RegistryLookup<*> =
        if (lookup is Registry<*>) CreatingLookup(lookup) else lookup

    // The tags go into the registry itself because the replay client parses the same entries again, against the same built-in registries.
    private class CreatingLookup<T : Any>(private val registry: Registry<T>) : RegistryLookup.Delegate<T> {
        override fun parent(): RegistryLookup<T> = registry

        @Synchronized
        override fun get(id: TagKey<T>): Optional<HolderSet.Named<T>> {
            val existing = registry.get(id)
            if (existing.isPresent) return existing
            val tags = HashMap<TagKey<T>, List<Holder<T>>>()
            registry.tags.forEach { tag -> tags[tag.key()] = tag.stream().toList() }
            tags[id] = emptyList()
            registry.prepareTagReload(TagLoader.LoadResult(registry.key(), tags)).apply()
            return registry.get(id)
        }
    }
}
//?}
