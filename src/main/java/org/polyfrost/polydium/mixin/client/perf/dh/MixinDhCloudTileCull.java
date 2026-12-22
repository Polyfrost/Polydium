package org.polyfrost.polydium.mixin.client.perf.dh;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.render.renderer.CloudRenderHandler", remap = false)
public abstract class MixinDhCloudTileCull {
    // The second call marks a tile as culled. Its origin and colour are set again before it is next drawn.
    @Inject(method = "preRender", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/interfaces/render/IDhApiRenderableBoxGroup;setActive(Z)V", ordinal = 1, shift = At.Shift.AFTER), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$stopAtCulledTile(CallbackInfo ci) {
        ci.cancel();
    }
}
