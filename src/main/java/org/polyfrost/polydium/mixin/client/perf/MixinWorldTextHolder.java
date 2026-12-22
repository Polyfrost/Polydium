package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import org.polyfrost.polydium.client.perf.WorldTextBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "net.minecraft.client.gui.Font$PreparedTextBuilder")
public abstract class MixinWorldTextHolder implements WorldTextBlocks.Holder {
    @Unique private Object polydium$textBlocks;

    @Override
    public Object polydium$textBlocks() {
        return this.polydium$textBlocks;
    }

    @Override
    public void polydium$setTextBlocks(Object blocks) {
        this.polydium$textBlocks = blocks;
    }
}
//?}
