package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 && < 26.2 {
/*import org.polyfrost.polydium.client.perf.GlPassDepthClear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * See {@link MixinGlPassDepthClear}: notes which depth texture a color view's framebuffer was made with.
 ^/
@Mixin(targets = "com.mojang.blaze3d.opengl.GlTextureView")
public abstract class MixinGlPassDepthClearView {
    @Inject(method = "createFbo", at = @At("RETURN"), require = 0)
    private void polydium$noteDepth(CallbackInfoReturnable<Integer> cir) {
        GlPassDepthClear.created(cir.getReturnValue());
    }
}
*///?}
