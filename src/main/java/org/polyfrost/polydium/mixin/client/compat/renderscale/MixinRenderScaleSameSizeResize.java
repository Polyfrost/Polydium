package org.polyfrost.polydium.mixin.client.compat.renderscale;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// RenderScale < 1.4.0-alpha.6 recreates its target in the middle of the first level frame even at the same size,
// which closes the depth texture Iris already took for that frame.
// Stock Iris on OpenGL only picks up RenderScale's depth texture because of that resize, so it is kept there.
// RenderScale 1.3.6 on 1.21.11 resizes in CommonClass instead and is not covered.
@Pseudo
@Mixin(targets = "dev.zelo.renderscale.RenderScale", remap = false)
public class MixinRenderScaleSameSizeResize {
    @WrapWithCondition(
        method = "resize",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;resize(II)V", remap = true),
        remap = false, require = 0
    )
    private boolean polydium$skipSameSize(RenderTarget target, int width, int height) {
        return !IrisVulkanGate.portRuns() || target.width != width || target.height != height;
    }
}
*///?}
