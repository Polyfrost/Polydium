package org.polyfrost.polydium.mixin.client.compat.mytotemdoll;

//? if >= 1.21.8 {
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.lopymine.mtd.doll.renderer.special.TotemDollGuiElementRenderer", remap = false)
public abstract class MixinTotemDollClosedRenderers {
    @Shadow
    @Final
    public static Map<?, ?> PROPERTIES_RENDERERS;

    @Inject(method = "closeTotemRenderers", at = @At("TAIL"), remap = false, require = 0)
    private static void polydium$forgetClosedRenderers(CallbackInfo ci) {
        PROPERTIES_RENDERERS.clear();
    }
}
//?}
