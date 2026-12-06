package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
//?} else
/*import com.mojang.blaze3d.systems.CommandEncoderBackend;*/
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = /*? if >= 26.3 {*/"com.mojang.renderpearl.frontend.FrontendCommandEncoder"/*?} else {*//*"com.mojang.renderpearl.api.commands.CommandEncoder"*//*?}*/)
public abstract class MixinVulkanEncoderRenderThread {
    @Shadow
    @Final
    private CommandEncoderBackend backend;

    @Inject(method = {"clearColorTexture", "clearColorAndDepthTextures", "clearDepthTexture", "writeToBuffer", "copyToBuffer", "writeToTexture",
        "copyBufferToTexture", "copyTextureToBuffer", "copyTextureToTexture"}, at = @At("HEAD"), order = 0)
    private void polydium$requireRenderThread(CallbackInfo ci) {
        if (this.backend instanceof VulkanCommandEncoder) {
            RenderSystem.assertOnRenderThread();
        }
    }
}
//?}
