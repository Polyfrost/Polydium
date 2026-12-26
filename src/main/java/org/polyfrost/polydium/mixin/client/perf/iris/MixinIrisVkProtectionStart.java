package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import net.minecraft.client.main.Main;
import org.polyfrost.polydium.client.perf.IrisVulkanProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Main.class)
public class MixinIrisVkProtectionStart {
    @Inject(method = "main", at = @At("HEAD"), require = 0)
    private static void polydium$offerOpenGl(CallbackInfo ci) {
        IrisVulkanProtection.offerOpenGl();
    }
}
*///?}
