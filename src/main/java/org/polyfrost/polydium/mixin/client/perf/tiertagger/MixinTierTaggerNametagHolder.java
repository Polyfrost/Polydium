package org.polyfrost.polydium.mixin.client.perf.tiertagger;

//? if >= 1.21.11 {
import net.minecraft.world.entity.Display;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.compat.TierTaggerNametagCache;
import org.polyfrost.polydium.compat.TierTaggerNametagHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Display.TextDisplay.class)
public abstract class MixinTierTaggerNametagHolder implements TierTaggerNametagHolder {
    @Unique
    private TierTaggerNametagCache.@Nullable Entry polydium$tierEntry;

    @Override
    public TierTaggerNametagCache.@Nullable Entry polydium$tierEntry() {
        return this.polydium$tierEntry;
    }

    @Override
    public void polydium$setTierEntry(TierTaggerNametagCache.@Nullable Entry entry) {
        this.polydium$tierEntry = entry;
    }
}
//?}
