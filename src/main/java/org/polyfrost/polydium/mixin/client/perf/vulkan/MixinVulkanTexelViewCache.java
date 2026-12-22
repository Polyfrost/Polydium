package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.client.perf.TexelViewCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(VulkanGpuBuffer.Direct.class)
public abstract class MixinVulkanTexelViewCache implements TexelViewCache {
    @Shadow
    @Final
    protected VulkanDevice device;

    @Unique
    private TexelViewCache.@Nullable Views polydium$texelViews;

    @Override
    public TexelViewCache.Views polydium$texelViews() {
        if (this.polydium$texelViews == null) {
            this.polydium$texelViews = new TexelViewCache.Views();
        }
        return this.polydium$texelViews;
    }

    @Inject(method = "destroy()V", at = @At("HEAD"))
    private void polydium$destroyTexelViews(CallbackInfo ci) {
        if (this.polydium$texelViews != null) {
            this.polydium$texelViews.destroy(this.device.vkDevice());
            this.polydium$texelViews = null;
        }
    }
}
//?}
