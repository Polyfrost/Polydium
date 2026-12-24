package org.polyfrost.polydium.compat;

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload;

public final class FlashbackTags {
    private FlashbackTags() {
    }

    // A tag the recorded server never sent acts as empty in game, but entries that reference an absent tag fail to parse.
    public static NetworkPayload addMissing(ResourceKey<? extends Registry<?>> key, NetworkPayload recorded) {
        Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key.identifier());
        if (registry == null) return recorded;
        Map<Identifier, IntList> tags = new HashMap<>(recorded.tags);
        registry.getTags().forEach(tag -> tags.putIfAbsent(tag.key().location(), IntList.of()));
        return new NetworkPayload(tags);
    }
}
//?}
