package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.4 {
/*import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.ClearViewCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanGpuTexture.class)
public abstract class MixinVulkanClearViewCache implements ClearViewCache {
    @Shadow
    private boolean closed;

    @Unique
    private @Nullable GpuTextureView polydium$clearView;

    @Override
    public @Nullable GpuTextureView polydium$clearView() {
        return this.polydium$clearView;
    }

    @Override
    public void polydium$setClearView(GpuTextureView view) {
        GpuTextureView old = this.polydium$clearView;
        this.polydium$clearView = view;
        if (old != null && old != view) {
            old.close();
        }
    }

    @Inject(method = "close()V", at = @At("HEAD"))
    private void polydium$closeClearView(CallbackInfo ci) {
        GpuTextureView view = this.polydium$clearView;
        if (!this.closed && view != null) {
            this.polydium$clearView = null;
            view.close();
        }
    }
}
*///?}
