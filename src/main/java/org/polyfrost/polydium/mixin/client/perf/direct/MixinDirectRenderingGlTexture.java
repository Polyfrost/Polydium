package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 1.21.5 && < 26.2 {
/*import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlTexture.class)
public abstract class MixinDirectRenderingGlTexture {
    @Inject(method = "getFbo", at = @At("HEAD"), cancellable = true)
    private void polydium$windowFbo(DirectStateAccess dsa, GpuTexture depth, CallbackInfoReturnable<Integer> cir) {
        if (DirectRendering.targetsWindow(this, depth))
            cir.setReturnValue(0);
    }
}
*///?}
