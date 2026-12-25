package org.polyfrost.polydium.mixin.client.compat.languagereload;

//? if languagereload {
/*import net.minecraft.client.resources.language.LanguageManager;
import org.polyfrost.polydium.compat.LanguageReloadSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LanguageManager.class)
public abstract class MixinLanguageReloadSync {
    @Shadow
    private String currentCode;

    @Inject(method = "onResourceManagerReload", at = @At("HEAD"))
    private void polydium$syncConfigLanguage(CallbackInfo ci) {
        LanguageReloadSync.sync(this.currentCode);
    }
}
*///?}
