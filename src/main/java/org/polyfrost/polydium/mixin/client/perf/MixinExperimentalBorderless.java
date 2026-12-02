package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.Window;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.BorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Window.class)
public class MixinExperimentalBorderless {
    @ModifyReturnValue(method = "useBorderlessFullscreenWindow", at = @At("RETURN"))
    private boolean polydium$exactBorderless(boolean original) {
        boolean exact = original && PolydiumToggles.experimentalBorderless && !BorderlessPresent.vulkanDeviceUnsupported;
        BorderlessPresent.exactBorderless = exact;
        return original && !exact;
    }

    @ModifyReturnValue(method = "applyWindowed", at = @At("RETURN"))
    private boolean polydium$clearExactBorderless(boolean left) {
        if (left)
            BorderlessPresent.exactBorderless = false;
        return left;
    }
}
//?}
