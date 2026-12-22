package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class MixinSmallVertexRenderer {
    @Shadow
    public abstract void reload();

    @Inject(method = "initRenderer", at = @At("HEAD"), require = 0, expect = 0)
    private void polydium$chooseVertexFormat(CallbackInfo ci) {
        SmallTerrainVertex.beginRenderer();
    }

    // Sodium rebuilds the renderer at this same point when the render distance changes
    @Inject(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/SodiumWorldRenderer;processChunkEvents()V", shift = At.Shift.AFTER), require = 0, expect = 0)
    private void polydium$switchVertexFormat(CallbackInfo ci) {
        if (SmallTerrainVertex.stale())
            this.reload();
    }
}
//?}
