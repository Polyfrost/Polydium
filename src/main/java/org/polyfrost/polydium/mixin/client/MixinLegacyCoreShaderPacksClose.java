package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPackResourceManager.class)
public abstract class MixinLegacyCoreShaderPacksClose {
    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$stopFallbackSearch(CallbackInfo ci) {
        LegacyCoreShaders.packsClosed((MultiPackResourceManager) (Object) this);
    }
}
//?}
