package org.polyfrost.polydium.mixin.client.perf.tiertagger;

//? if >= 1.21.11 {
import net.minecraft.world.entity.Display;
import org.polyfrost.polydium.compat.TierTaggerNametagCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Display.TextDisplay.class)
public abstract class MixinTierTaggerNametagHolder implements TierTaggerNametagCache.Holder {
    @Unique
    private TierTaggerNametagCache.Entry polydium$tierEntry;

    @Override
    public TierTaggerNametagCache.Entry polydium$tierEntry() {
        return this.polydium$tierEntry;
    }

    @Override
    public void polydium$setTierEntry(TierTaggerNametagCache.Entry entry) {
        this.polydium$tierEntry = entry;
    }
}
//?}
