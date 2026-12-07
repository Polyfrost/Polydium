package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.MenuBlur;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.renderer.PostChain;
//?} else {
/*import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(GameRenderer.class)
public abstract class MixinMenuBlurDownsample {
    //? if >= 1.21.11 {
    @WrapOperation(method = "processBlurEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;)V"))
    private void polydium$downsampledBlur(PostChain chain, RenderTarget main, GraphicsResourceAllocator allocator, Operation<Void> original) {
        if (!PolydiumToggles.fastMenuBlur || !MenuBlur.process(main, allocator)) {
            original.call(chain, main, allocator);
        }
    }
    //?} else {
    /*@Inject(method = "processBlurEffect", at = @At("HEAD"), cancellable = true)
    private void polydium$downsampledBlur(float partialTick, CallbackInfo ci) {
        if (PolydiumToggles.fastMenuBlur && MenuBlur.process(partialTick)) {
            ci.cancel();
        }
    }

    @Inject(method = "loadBlurEffect", at = @At("TAIL"))
    private void polydium$loadDownsampledBlur(ResourceProvider resources, CallbackInfo ci) {
        MenuBlur.load(resources);
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void polydium$closeDownsampledBlur(CallbackInfo ci) {
        MenuBlur.close();
    }
    *///?}
}
