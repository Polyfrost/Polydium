//~ identifier
package org.polyfrost.polydium.mixin.client.compat.nuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if nuit {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.flashyreese.mods.nuit.api.skyboxes.Skybox;
//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.flashyreese.mods.nuit.api.skyboxes.RenderableSkybox;
import me.flashyreese.mods.nuit.api.skyboxes.SkyboxTextureProvider;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.PoseStack;
import me.flashyreese.mods.nuit.mixin.SkyRendererAccessor;
import me.flashyreese.mods.nuit.skybox.TextureRegistrar;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.NuitTextureLoad;
import org.polyfrost.polydium.mixin.client.perf.TextureManagerAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
//?}

@Pseudo
@Mixin(targets = "me.flashyreese.mods.nuit.SkyboxManager", remap = false)
public abstract class MixinNuitSkyboxTextures {
    //? if nuit {
    @Unique
    private static final long BUDGET_BYTES = 512L * 1024L * 1024L;

    @Shadow
    @Final
    private List<Skybox> activeSkyboxes;

    @Unique
    private long polydium$preloadedBytes;

    @Unique
    private final Map<Skybox, List<Identifier>> polydium$deferredSkyboxes = new IdentityHashMap<>();

    @Unique
    private final Map<Identifier, NuitTextureLoad> polydium$pendingLoads = new HashMap<>();

    @Unique
    private final Set<Identifier> polydium$loadedTextures = new HashSet<>();

    @Unique
    private final Set<Skybox> polydium$notReady = new HashSet<>();

    // Nuit uploads every skybox texture on reload, which runs out of video memory on packs with hundreds of skyboxes.
    @Inject(method = "registerTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$deferPastBudget(Skybox skybox, CallbackInfo ci) {
        if (this.polydium$preloadedBytes < BUDGET_BYTES)
            return;
        this.polydium$deferredSkyboxes.put(skybox, List.copyOf(polydium$textures(skybox)));
        ci.cancel();
    }

    @Inject(method = "registerTextures", at = @At("TAIL"), require = 0)
    private void polydium$measurePreloaded(Skybox skybox, CallbackInfo ci) {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        for (Identifier texture : polydium$textures(skybox))
            this.polydium$preloadedBytes += polydium$bytes(textureManager, texture);
    }

    @Inject(method = "releaseTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$releaseDeferred(Skybox skybox, CallbackInfo ci) {
        List<Identifier> textures = this.polydium$deferredSkyboxes.remove(skybox);
        if (textures == null)
            return;
        for (Identifier texture : textures)
            polydium$release(texture);
        ci.cancel();
    }

    @Inject(method = "clearSkyboxes", at = @At("HEAD"), require = 0)
    private void polydium$resetBudget(CallbackInfo ci) {
        this.polydium$preloadedBytes = 0L;
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void polydium$loadActiveDeferred(CallbackInfo ci) {
        if (this.polydium$deferredSkyboxes.isEmpty() && this.polydium$loadedTextures.isEmpty())
            return;

        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        Iterator<Map.Entry<Identifier, NuitTextureLoad>> loads = this.polydium$pendingLoads.entrySet().iterator();
        while (loads.hasNext()) {
            Map.Entry<Identifier, NuitTextureLoad> load = loads.next();
            if (!load.getValue().isDone())
                continue;
            loads.remove();
            load.getValue().finish(textureManager);
            this.polydium$loadedTextures.add(load.getKey());
        }

        Map<Identifier, ?> registered = ((TextureManagerAccessor) textureManager).polydium$byPath();
        Set<Identifier> needed = new HashSet<>();
        this.polydium$notReady.clear();
        for (Skybox skybox : this.activeSkyboxes) {
            List<Identifier> textures = this.polydium$deferredSkyboxes.get(skybox);
            if (textures == null)
                continue;
            for (Identifier texture : textures) {
                needed.add(texture);
                if (!this.polydium$loadedTextures.contains(texture) && !registered.containsKey(texture)) {
                    this.polydium$notReady.add(skybox);
                    this.polydium$pendingLoads.computeIfAbsent(texture, NuitTextureLoad::new);
                }
            }
        }

        for (Identifier texture : List.copyOf(this.polydium$loadedTextures)) {
            if (!needed.contains(texture))
                polydium$release(texture);
        }
        this.polydium$pendingLoads.keySet().removeIf(texture -> {
            if (needed.contains(texture))
                return false;
            this.polydium$pendingLoads.get(texture).discard();
            return true;
        });
    }

    //? if >= 1.21.11 {
    @WrapOperation(method = "extract", at = @At(value = "CONSTANT", args = "classValue=me/flashyreese/mods/nuit/api/skyboxes/RenderableSkybox"), require = 0)
    private boolean polydium$skipNotReady(Object skybox, Operation<Boolean> original) {
        return original.call(skybox) && !this.polydium$notReady.contains(skybox);
    }

    @ModifyReturnValue(method = "hasActiveRenderableSkyboxes", at = @At("RETURN"), require = 0)
    private boolean polydium$anyReady(boolean original) {
        if (!original || this.polydium$notReady.isEmpty())
            return original;
        for (Skybox skybox : this.activeSkyboxes) {
            if (skybox instanceof RenderableSkybox && !this.polydium$notReady.contains(skybox))
                return true;
        }
        return false;
    }
    //?} else {
    /*@WrapOperation(method = "renderSkyboxes", at = @At(value = "INVOKE", target = "Lme/flashyreese/mods/nuit/api/skyboxes/Skybox;render"), require = 0)
    private void polydium$skipNotReady(Skybox skybox, SkyRendererAccessor access, PoseStack poseStack, Matrix4f projection, float tickDelta, Camera camera, boolean thickFog, Runnable fogCallback, Operation<Void> original) {
        if (!this.polydium$notReady.contains(skybox))
            original.call(skybox, access, poseStack, projection, tickDelta, camera, thickFog, fogCallback);
    }
    *///?}

    @Unique
    private void polydium$release(Identifier texture) {
        NuitTextureLoad load = this.polydium$pendingLoads.remove(texture);
        if (load != null)
            load.discard();
        if (!this.polydium$loadedTextures.remove(texture))
            return;
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        //? if < 1.21.11 {
        /*Map<Identifier, ?> registered = ((TextureManagerAccessor) textureManager).polydium$byPath();
        if (registered.get(texture) == MissingTextureAtlasSprite.getTexture()) {
            registered.remove(texture);
            return;
        }
        *///?}
        textureManager.release(texture);
    }

    @Unique
    private static long polydium$bytes(TextureManager textureManager, Identifier texture) {
        //? if >= 26.4 {
        var view = textureManager.getTexture(texture).textureView();
        //?} else if >= 1.21.11 {
        /*var view = textureManager.getTexture(texture).getTextureView();
        *///?}
        //? if >= 1.21.11 {
        return 4L * view.getWidth(0) * view.getHeight(0);
        //?} else {
        /*GlStateManager._bindTexture(textureManager.getTexture(texture).getId());
        return 4L * GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH)
            * GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        *///?}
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
    //?}
}
