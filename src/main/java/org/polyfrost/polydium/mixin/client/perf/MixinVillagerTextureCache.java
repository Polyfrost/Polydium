package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
//? if >= 1.21.11 {
import net.minecraft.resources.Identifier;
//?} else
/*import net.minecraft.resources.ResourceLocation;*/
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;

@Mixin(VillagerProfessionLayer.class)
public abstract class MixinVillagerTextureCache {
    //? if >= 1.21.11 {
    @Unique
    private final Map<String, Map<Identifier, Identifier>> polydium$textures = new HashMap<>();
    //?} else {
    /*@Unique
    private final Map<String, Map<ResourceLocation, ResourceLocation>> polydium$textures = new HashMap<>();
    *///?}

    // Vanilla rebuilds the texture path for every villager layer each frame
    //? if >= 1.21.11 {
    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "getIdentifier(Ljava/lang/String;Lnet/minecraft/resources/Identifier;)Lnet/minecraft/resources/Identifier;")
    private Identifier polydium$inline$cachedTexture(String type, Identifier key, Operation<Identifier> original) {
    //?} else {
    /*@AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "getResourceLocation(Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;")
    private ResourceLocation polydium$inline$cachedTexture(String type, ResourceLocation key, Operation<ResourceLocation> original) {
    *///?}
        var textures = this.polydium$textures.get(type);
        if (textures == null) {
            textures = new HashMap<>();
            this.polydium$textures.put(type, textures);
        }
        var texture = textures.get(key);
        if (texture == null) {
            texture = original.call(type, key);
            textures.put(key, texture);
        }
        return texture;
    }
}
