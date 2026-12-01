package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.MenuBlur;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.4 {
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
//? if >= 1.21.5 && < 1.21.8 {
/*import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.function.Consumer;
*///?}

@Mixin(GameRenderer.class)
public abstract class MixinMenuBlurDownsample {
    //? if >= 1.21.8 || (>= 1.21.4 && < 1.21.5) {
    @WrapOperation(method = "processBlurEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;)V"))
    private void polydium$downsampledBlur(PostChain chain, RenderTarget main, GraphicsResourceAllocator allocator, Operation<Void> original) {
        if (!PolydiumToggles.fastMenuBlur || !MenuBlur.process(main, allocator)) {
            original.call(chain, main, allocator);
        }
    }
    //?} else if >= 1.21.5 {
    /*@WrapOperation(method = "processBlurEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Ljava/util/function/Consumer;)V"))
    private void polydium$downsampledBlur(PostChain chain, RenderTarget main, GraphicsResourceAllocator allocator, Consumer<RenderPass> uniforms, Operation<Void> original) {
        if (!PolydiumToggles.fastMenuBlur || !MenuBlur.process(main, allocator)) {
            original.call(chain, main, allocator, uniforms);
        }
    }
    *///?} else {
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
