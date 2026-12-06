package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import java.util.List;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FrameBufferCache.class)
public abstract class MixinDirectRenderingFboCache {
    //? if >= 26.3 {
    @Inject(method = "getFbo(Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;Ljava/util/List;Lcom/mojang/renderpearl/backend/opengl/FrameBufferAttachment;I)I", at = @At("HEAD"), cancellable = true)
    private void polydium$windowFbo(DirectStateAccess dsa, List<FrameBufferAttachment> colors, FrameBufferAttachment depth, int mipOffset, CallbackInfoReturnable<Integer> cir) {
    //?} else {
    /*@Inject(method = "getFbo", at = @At("HEAD"), cancellable = true)
    private void polydium$windowFbo(DirectStateAccess dsa, List<FrameBufferAttachment> colors, FrameBufferAttachment depth, CallbackInfoReturnable<Integer> cir) {
    *///?}
        Object color = null;

        if (colors.size() == 1) {
            color = polydium$texture(colors.getFirst());
        } else {
            for (FrameBufferAttachment attachment : colors)
                DirectRendering.mainRead(polydium$texture(attachment));
        }

        if (DirectRendering.targetsWindow(color, polydium$texture(depth)))
            cir.setReturnValue(0);
    }

    @Unique
    private static Object polydium$texture(FrameBufferAttachment attachment) {
        return attachment instanceof GlTextureView view ? view.texture() : attachment;
    }
}
//?}
