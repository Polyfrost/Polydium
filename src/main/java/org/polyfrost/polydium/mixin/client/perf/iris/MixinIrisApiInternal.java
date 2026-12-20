package org.polyfrost.polydium.mixin.client.perf.iris;

//? if iris && >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.loader.api.FabricLoader;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// On Vulkan the nested port renders, so other mods must reach the port's API instead of stock Iris'
@Pseudo
@Mixin(targets = "net.irisshaders.iris.api.v0.IrisApiInternal", remap = false)
public class MixinIrisApiInternal {

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "CONSTANT", args = "stringValue=net.irisshaders.iris.apiimpl.IrisApiV0Impl"))
    private static String polydium$vulkanPort(String original) {
        return IrisVulkanGate.applied && FabricLoader.getInstance().isModLoaded("polydium-iris-vulkan")
                ? "org.polyfrost.polydium.iris.apiimpl.IrisApiV0Impl" : original;
    }
}
*///?}
