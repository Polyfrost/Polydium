package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import org.polyfrost.polydium.client.perf.VulkanDeferral;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanRenderBackend", remap = false)
public class MixinIrisVulkanWorldPasses {
    @Inject(method = "createRenderPass", at = @At("HEAD"), require = 0, expect = 0)
    private void polydium$beforeOwnedPass(RenderPassDescriptor descriptor, CallbackInfoReturnable<?> cir) {
        VulkanDeferral.beforeForeignPass(descriptor);
    }

    @Inject(method = "createRenderPass", at = @At("RETURN"), require = 0, expect = 0)
    private void polydium$afterOwnedPass(RenderPassDescriptor descriptor, CallbackInfoReturnable<?> cir) {
        VulkanDeferral.adoptedByForeignPass();
    }

    @Inject(method = "adaptRenderPass", at = @At("HEAD"), require = 0, expect = 0)
    private void polydium$keepAdaptedPassOpen(CallbackInfoReturnable<?> cir) {
        VulkanDeferral.adoptedByForeignPass();
    }
}
//?}
