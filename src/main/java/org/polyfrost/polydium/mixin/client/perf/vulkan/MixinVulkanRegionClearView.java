package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import org.polyfrost.polydium.client.perf.ClearViewCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanCommandEncoder.class)
public abstract class MixinVulkanRegionClearView {
    //? if >= 26.3 {
    @WrapOperation(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;DIIIII)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDevice;createTextureView(Lcom/mojang/renderpearl/api/textures/GpuTexture;II)Lcom/mojang/renderpearl/api/textures/GpuTextureView;"))
    private GpuTextureView polydium$reuseClearView(VulkanDevice device, GpuTexture texture, int baseMipLevel, int mipLevels, Operation<GpuTextureView> original) {
        GpuTextureView view = ClearViewCache.find(texture, baseMipLevel, mipLevels);
        if (view == null) {
            view = original.call(device, texture, baseMipLevel, mipLevels);
            ClearViewCache.store(texture, view);
        }
        return view;
    }

    @WrapWithCondition(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;DIIIII)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/textures/GpuTextureView;close()V"))
    private boolean polydium$keepClearView(GpuTextureView view) {
        return !ClearViewCache.isCached(view);
    }
    //?} else {
    /^@WrapOperation(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;DIIII)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDevice;createTextureView(Lcom/mojang/renderpearl/api/textures/GpuTexture;)Lcom/mojang/renderpearl/api/textures/GpuTextureView;"))
    private GpuTextureView polydium$reuseClearView(VulkanDevice device, GpuTexture texture, Operation<GpuTextureView> original) {
        GpuTextureView view = ClearViewCache.find(texture, 0, texture.getMipLevels());
        if (view == null) {
            view = original.call(device, texture);
            ClearViewCache.store(texture, view);
        }
        return view;
    }

    @WrapWithCondition(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;DIIII)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/textures/GpuTextureView;close()V"))
    private boolean polydium$keepClearView(GpuTextureView view) {
        return !ClearViewCache.isCached(view);
    }
    ^///?}
}
*///?}
