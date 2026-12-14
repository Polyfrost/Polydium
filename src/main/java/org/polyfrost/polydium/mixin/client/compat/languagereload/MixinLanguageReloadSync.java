package org.polyfrost.polydium.mixin.client.compat.languagereload;

import net.minecraft.client.resources.language.LanguageManager;
import org.spongepowered.asm.mixin.Mixin;

//? if languagereload {
import com.bawnorton.mixinsquared.TargetHandler;
import org.polyfrost.polydium.compat.LanguageReloadSync;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}

@Mixin(value = LanguageManager.class, priority = 1500)
public abstract class MixinLanguageReloadSync {
    //? if languagereload {
    @Shadow
    private String currentCode;

    // Runs where LanguageReload adds its fallbacks, after it may have applied the system language
    @TargetHandler(mixin = "jerozgen.languagereload.mixin.LanguageManagerMixin", name = "onResourceManagerReload$addFallbacks")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"))
    private void polydium$syncConfigLanguage(CallbackInfoReturnable<Boolean> cir) {
        LanguageReloadSync.sync(this.currentCode);
    }
    //?}
}
