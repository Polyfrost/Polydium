package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.mojang.renderpearl.api.textures.GpuTextureView;
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
//?} else
/*import com.mojang.blaze3d.systems.CommandEncoderBackend;*/
//? if >= 26.4
import com.mojang.renderpearl.backend.vulkan.D3D12GpuSurface;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface;
import org.polyfrost.polydium.client.perf.VulkanDeferral;
import org.spongepowered.asm.mixin.Mixin;
//? if < 26.4 {
/*import org.lwjgl.vulkan.VK10;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.4 {
@Mixin({VulkanGpuSurface.class, D3D12GpuSurface.class})
//?} else
//@Mixin(VulkanGpuSurface.class)
public abstract class MixinVulkanBlitLayout {
    //? if >= 26.4 {
    @Inject(method = "blitFromTexture", at = @At("HEAD"))
    private void polydium$generalForBlit(CommandEncoderBackend commandEncoder, GpuTextureView textureView, CallbackInfo ci) {
        if (commandEncoder instanceof VulkanDeferral.Host host) {
            host.polydium$general(textureView.texture());
        }
    }
    //?} else {
    /*@Unique
    private int polydium$sourceLayout = VK10.VK_IMAGE_LAYOUT_GENERAL;

    @Inject(method = "blitFromTexture", at = @At("HEAD"))
    private void polydium$sourceForBlit(CommandEncoderBackend commandEncoder, GpuTextureView textureView, CallbackInfo ci) {
        this.polydium$sourceLayout = commandEncoder instanceof VulkanDeferral.Host host ? host.polydium$transferSource(textureView.texture()) : VK10.VK_IMAGE_LAYOUT_GENERAL;
    }

    @ModifyArg(method = "blitFromTexture", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBlitImage(Lorg/lwjgl/vulkan/VkCommandBuffer;JIJILorg/lwjgl/vulkan/VkImageBlit$Buffer;I)V"), index = 2)
    private int polydium$blitSourceLayout(int layout) {
        return this.polydium$sourceLayout;
    }
    *///?}
}
//?}
