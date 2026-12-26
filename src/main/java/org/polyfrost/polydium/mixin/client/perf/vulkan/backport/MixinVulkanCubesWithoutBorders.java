package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.OptionalInt;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "dev.kir.cubeswithoutborders.client.util.FramebufferUtil", remap = false)
public class MixinVulkanCubesWithoutBorders {
    // replaces a raw GL framebuffer blit that casts attachments to GlTexture
    @AllowInjector.CancellableInject(reason = "Replaces Cubes Without Borders' raw OpenGL blit, which crashes on the Vulkan backend")
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$blit(RenderTarget source, RenderTarget window, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        ci.cancel();
        GpuTextureView target = window.getColorTextureView();
        if (target == null) return;
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Cubes Without Borders blit", target, OptionalInt.empty())) {
            pass.setPipeline(RenderPipelines.TRACY_BLIT);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("InSampler", source.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }
}
