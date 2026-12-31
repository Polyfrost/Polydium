package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import org.polyfrost.polydium.client.perf.MainPassSwap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FrontendCommandEncoder.class)
public abstract class MixinMainPassSuspend {
    @Inject(
            method = {
                    "clearColorTexture",
                    "clearColorAndDepthTextures*",
                    "clearDepthTexture",
                    //? if >= 26.4
                    "clearStencilTexture",
                    "writeToBuffer",
                    "copyToBuffer",
                    "writeToTexture*",
                    "copyBufferToTexture",
                    "copyTextureToBuffer*",
                    "copyTextureToTexture"
            },
            at = @At("HEAD")
    )
    private void polydium$suspendReopenedMainPass(CallbackInfo ci) {
        MainPassSwap.suspend();
    }

    @Inject(
            method = {
                    "createRenderPass(Lcom/mojang/renderpearl/api/commands/RenderPassDescriptor;)Lcom/mojang/renderpearl/api/commands/RenderPass;",
                    "createFence"
            },
            at = @At("HEAD")
    )
    private void polydium$suspendReopenedMainPassFor(CallbackInfoReturnable<?> cir) {
        MainPassSwap.suspend();
    }
}
//?}
