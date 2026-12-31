package org.polyfrost.polydium.irisvk.mixin.irisextra;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.polyfrost.polydium.iris.shadows.ShadowRenderingState;
import org.polyfrost.polydium.irisvk.irisextra.ShadowFaceCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = DefaultChunkRenderer.class, remap = false)
public class MixinDefaultChunkRenderer {
    @ModifyVariable(method = "fillCommandBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static boolean polydium$cullShadowFaces(boolean useBlockFaceCulling, @Local(argsOnly = true) TerrainRenderPass pass) {
        if (!ShadowRenderingState.areShadowsCurrentlyBeingRendered()
                || !SodiumClientMod.options().performance.useBlockFaceCulling) return useBlockFaceCulling;
        return ShadowFaceCulling.cullsFaces(pass.getPipeline());
    }

    @ModifyExpressionValue(method = "fillCommandBuffer", at = @At(value = "INVOKE",
            target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer;getVisibleFaces(IIIIII)I"))
    private static int polydium$facesTowardsLight(int original) {
        return ShadowRenderingState.areShadowsCurrentlyBeingRendered() ? ShadowFaceCulling.visibleFaces() : original;
    }
}
