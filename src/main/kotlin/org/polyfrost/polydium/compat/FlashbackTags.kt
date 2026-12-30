package org.polyfrost.polydium.compat

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.ints.IntList
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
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
}
//?}
