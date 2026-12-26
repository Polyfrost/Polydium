package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.11 {
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.vulkan.VulkanCommandBridge", "org.polyfrost.polydium.iris.vulkan.VulkanCommandBridge"}, remap = false)
public class MixinIrisVulkanRawCommands {
    @Inject(method = "commandBuffer", at = @At("HEAD"), require = 0)
    private static void polydium$forgetDynamicState(CallbackInfoReturnable<Object> cir) {
        VulkanDynamicState.reset();
    }
}
//?}
