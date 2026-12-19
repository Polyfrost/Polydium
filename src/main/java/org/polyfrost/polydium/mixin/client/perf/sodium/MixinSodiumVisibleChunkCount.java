package org.polyfrost.polydium.mixin.client.perf.sodium;

import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class MixinSodiumVisibleChunkCount {
    @Shadow
    private RenderSectionManager renderSectionManager;

    @WrapMethod(method = "getVisibleChunkCount")
    private int polydium$noLevelNoSections(Operation<Integer> original) {
        return this.renderSectionManager == null ? 0 : original.call();
    }
}
