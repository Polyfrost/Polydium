package org.polyfrost.polydium.mixin.client.compat.armorhud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.armor.hud.mc.Config.ArmorConfig", remap = false)
public abstract class MixinArmorHudConfigCache {
    @Unique
    private static Object polydium$cached;

    @Inject(method = "load()Lcom/armor/hud/mc/Config/ArmorConfig;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void polydium$returnCached(CallbackInfoReturnable<Object> cir) {
        if (polydium$cached != null)
            cir.setReturnValue(polydium$cached);
    }

    @Inject(method = "load()Lcom/armor/hud/mc/Config/ArmorConfig;", at = @At("RETURN"), remap = false, require = 0)
    private static void polydium$storeCached(CallbackInfoReturnable<Object> cir) {
        polydium$cached = cir.getReturnValue();
    }

    @Inject(method = "save()V", at = @At("RETURN"), remap = false, require = 0)
    private void polydium$updateCached(CallbackInfo ci) {
        polydium$cached = this;
    }
}
