//~ identifier
package org.polyfrost.polydium.mixin.client.compat.nuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if nuit {
/*import me.flashyreese.mods.nuit.api.skyboxes.Skybox;
//? if >= 1.21.11 {
import me.flashyreese.mods.nuit.api.skyboxes.SkyboxTextureProvider;
//?} else
//import me.flashyreese.mods.nuit.skybox.TextureRegistrar;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
//? if >= 26.3
import java.util.function.Consumer;
*///?}

@Pseudo
@Mixin(targets = "me.flashyreese.mods.nuit.SkyboxManager", remap = false)
public abstract class MixinNuitSkyboxTextures {
    //? if nuit {
    /*@Unique
    private final List<Identifier> polydium$requestedTextures = new ArrayList<>();

    //? if >= 26.3 {
    @Unique
    private static final boolean polydium$hostedInMainPass = polydium$hostedInMainPass();
    //?}

    @Inject(method = "registerTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipPreload(Skybox skybox, CallbackInfo ci) {
        //? if >= 26.3 {
        if (polydium$hostedInMainPass)
            return;
        //?}
        this.polydium$requestedTextures.addAll(polydium$textures(skybox));
        ci.cancel();
    }

    @Inject(method = "releaseTextures", at = @At("HEAD"), require = 0)
    private void polydium$releaseLoadedOnDemand(Skybox skybox, CallbackInfo ci) {
        for (Identifier texture : polydium$textures(skybox)) {
            if (this.polydium$requestedTextures.remove(texture) && !this.polydium$requestedTextures.contains(texture))
                Minecraft.getInstance().getTextureManager().release(texture);
        }
    }

    @Unique
    private static Collection<Identifier> polydium$textures(Skybox skybox) {
        //? if >= 1.21.11 {
        if (skybox instanceof SkyboxTextureProvider provider)
        //?} else
        //if (skybox instanceof TextureRegistrar provider)
            return provider.getTexturesToRegister();
        return List.of();
    }

    //? if >= 26.3 {
    @Unique
    private static boolean polydium$hostedInMainPass() {
        try {
            Class.forName("me.flashyreese.mods.nuit.render.NuitRenderBackend", false, Minecraft.class.getClassLoader()).getDeclaredMethod("withRenderPass", String.class, Consumer.class);
            return true;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
    //?}
    *///?}
}
