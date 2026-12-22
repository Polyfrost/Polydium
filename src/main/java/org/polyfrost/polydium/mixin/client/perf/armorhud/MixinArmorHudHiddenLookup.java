package org.polyfrost.polydium.mixin.client.perf.armorhud;

//? if >= 26.2 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.saolghra.armor_hud.client.ArmorHudOverlay", remap = false)
public abstract class MixinArmorHudHiddenLookup {
    // The mod probes Options for five members that this version doesn't have, so every frame throws five exceptions and ends in false
    @Inject(method = "isHudHidden", at = @At(value = "INVOKE", target = "Ljava/lang/Class;getField(Ljava/lang/String;)Ljava/lang/reflect/Field;", remap = false), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$skipMissingMembers(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
//?}
