package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import net.minecraft.client.renderer.ShaderManager;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.Configs.class)
public abstract class MixinLegacyCoreShaderConfigsClose {
    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closeFallback(CallbackInfo ci) {
        LegacyCoreShaders.close((ShaderManager.Configs) (Object) this);
    }
}
//?}
