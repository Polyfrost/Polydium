//~ identifier
package org.polyfrost.polydium.mixin.client.compat.nuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if nuit {
import me.flashyreese.mods.nuit.api.skyboxes.Skybox;
//? if >= 1.21.11 {
import me.flashyreese.mods.nuit.api.skyboxes.SkyboxTextureProvider;
//?} else
//import me.flashyreese.mods.nuit.skybox.TextureRegistrar;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.NuitSkyTextures;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
//?}

@Pseudo
@Mixin(targets = "me.flashyreese.mods.nuit.SkyboxManager", remap = false)
public abstract class MixinNuitSkyboxTextures {
    //? if nuit {
    @Shadow
    @Final
    private List<Skybox> activeSkyboxes;

    @Inject(method = "registerTextures", at = @At("HEAD"), cancellable = true)
    private void polydium$registerLazily(Skybox skybox, CallbackInfo ci) {
        NuitSkyTextures.register(polydium$textures(skybox));
        ci.cancel();
    }

    @Inject(method = "releaseTextures", at = @At("HEAD"), cancellable = true)
    private void polydium$release(Skybox skybox, CallbackInfo ci) {
        NuitSkyTextures.release(polydium$textures(skybox));
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void polydium$trackUse(ClientLevel level, CallbackInfo ci) {
        if (NuitSkyTextures.isTrackingUse()) {
            for (Skybox skybox : this.activeSkyboxes) {
                NuitSkyTextures.use(polydium$textures(skybox));
            }
        }
        NuitSkyTextures.tick();
    }

    @Unique
    private static Iterable<Identifier> polydium$textures(Skybox skybox) {
        //? if >= 1.21.11 {
        if (skybox instanceof SkyboxTextureProvider provider)
        //?} else
        //if (skybox instanceof TextureRegistrar provider)
            return provider.getTexturesToRegister();
        return List.of();
    }
    //?}
}
