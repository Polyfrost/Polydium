//~ identifier
package org.polyfrost.polydium.mixin.client.compat.nuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if nuit {
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.NuitSkyTextures;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 1.21.11 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;
*///?}
//?}

@Pseudo
@Mixin(targets = "me.flashyreese.mods.nuit.render.NuitRenderBackend", remap = false)
public abstract class MixinNuitTextureUse {
    //? if nuit {
    //? if >= 1.21.11 {
    @Inject(method = "resolveTextureBinding", at = @At("HEAD"))
    private static void polydium$loadOnDraw(String samplerName, Identifier texture, CallbackInfoReturnable<?> cir) {
        NuitSkyTextures.use(texture);
    }
    //?} else {
    /*@Inject(method = "drawTextured", at = @At("HEAD"))
    private static void polydium$loadOnDraw(MeshData mesh, Supplier<ShaderInstance> shader, Identifier texture, CallbackInfo ci) {
        NuitSkyTextures.use(texture);
    }
    *///?}
    //?}
}
