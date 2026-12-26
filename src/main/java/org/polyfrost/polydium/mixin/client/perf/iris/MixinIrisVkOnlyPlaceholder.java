package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ShaderPackScreenPlaceholder.class, remap = false)
public class MixinIrisVkOnlyPlaceholder {

    @Inject(method = "switchToVk", at = @At("HEAD"))
    private void polydium$keepOpenGl(CallbackInfo ci) {
        EarlyVulkan.playerPickedGraphicsApi();
    }
}
*///?}
