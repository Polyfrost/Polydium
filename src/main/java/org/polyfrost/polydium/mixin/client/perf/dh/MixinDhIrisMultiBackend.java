package org.polyfrost.polydium.mixin.client.perf.dh;

//? if >= 1.21.11 && < 26.3 {
/*import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.fabric.wrappers.modAccessor.IrisAccessor", remap = false)
public class MixinDhIrisMultiBackend {
    // DH builds before 26.3 hardcode false here and force OpenGL whenever Iris is present
    @Inject(method = "supportsMultiBackend()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$nestedIrisVulkan(CallbackInfoReturnable<Boolean> cir) {
        if (IrisVulkanGate.applied && !IrisVulkanGate.placeholder())
            cir.setReturnValue(true);
    }
}
*///?}
