package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.client.perf.VulkanLegacyRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanWorldCommands", remap = false)
public class MixinIrisLegacyRenderPass {
    @Unique
    @ModifyExpressionValue(
            method = "bindPipeline",
            at = @At(value = "FIELD", target = "Lnet/irisshaders/iris/vulkan/VulkanWorldCommands;owned:Z")
    )
    private boolean polydium$useRenderPassPipeline(boolean owned) {
        return owned || !VulkanLegacyRendering.dynamicRendering;
    }
}
*///?}
