package org.polyfrost.polydium.mixin.client.perf.dh;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.fabric.wrappers.modAccessor.IrisAccessor", remap = false)
public class MixinDhIrisMultiBackend {
    @ModifyReturnValue(method = "supportsMultiBackend()Z", at = @At("RETURN"), require = 0)
    private boolean polydium$nestedIrisVulkan(boolean original) {
        return original || IrisVulkanGate.portRuns();
    }
}
*///?}
