package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import net.minecraft.client.renderer.LevelRenderer;
import org.polyfrost.polydium.client.perf.IrisVulkanProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinIrisVkProtectionReset {
    @Unique
    private static int polydium$frames;

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void polydium$levelRendered(CallbackInfo ci) {
        if (polydium$frames < 3 && ++polydium$frames == 3)
            IrisVulkanProtection.clear();
    }
}
*///?}
