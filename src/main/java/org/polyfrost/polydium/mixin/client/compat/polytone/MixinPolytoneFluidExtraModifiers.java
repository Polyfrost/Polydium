package org.polyfrost.polydium.mixin.client.compat.polytone;

//? if < 26.3 {
/*import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "net.mehvahdjukaar.polytone.content.fluid.FluidPropertiesManager",
    "net.mehvahdjukaar.polytone.fluid.FluidPropertiesManager"
}, remap = false)
public abstract class MixinPolytoneFluidExtraModifiers {
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private Map<?, ?> extraModifiers;
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private Map<?, ?> extraImages;

    @Inject(method = "resetWithLevel", at = @At("HEAD"), remap = false, require = 0)
    private void polydium$resetExtras(boolean logOff, CallbackInfo ci) {
        extraModifiers = Map.of();
        extraImages = Map.of();
    }
}
*///?}
