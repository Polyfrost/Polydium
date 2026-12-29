package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.blaze3d.GraphicsWorkarounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import java.util.HashSet;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The mixin plugin makes the first class the superclass of the second, whose instances never ran its real constructor.
 */
@Mixin({GlDevice.class, VulkanDevice.class})
public class MixinVulkanBackendListGlDevice {
    @Unique
    private @Nullable DirectStateAccess polydium$directStateAccess;

    @AllowInjector.CancellableInject(reason = "The Vulkan device has none of the fields that the original reads")
    @Inject(method = "directStateAccess", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$translatedAccess(CallbackInfoReturnable<DirectStateAccess> cir) {
        if (!VulkanActive.active) return;
        if (this.polydium$directStateAccess == null)
            this.polydium$directStateAccess = DirectStateAccess.create(GL.getCapabilities(), new HashSet<>(), GraphicsWorkarounds.get(RenderSystem.getDevice()));
        cir.setReturnValue(this.polydium$directStateAccess);
    }
}
