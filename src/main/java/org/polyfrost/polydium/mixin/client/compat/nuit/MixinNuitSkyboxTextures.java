//~ identifier
package org.polyfrost.polydium.mixin.client.compat.nuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if nuit {
import me.flashyreese.mods.nuit.api.skyboxes.Skybox;
//? if >= 1.21.11 {
import me.flashyreese.mods.nuit.api.skyboxes.SkyboxTextureProvider;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import me.flashyreese.mods.nuit.skybox.TextureRegistrar;
import org.lwjgl.opengl.GL11;
*///?}
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
//?}

@Pseudo
@Mixin(targets = "me.flashyreese.mods.nuit.SkyboxManager", remap = false)
public abstract class MixinNuitSkyboxTextures {
    //? if nuit {
    @Unique
    private static final long BUDGET_BYTES = 512L * 1024L * 1024L;

    @Unique
    private static final long EVICT_AFTER_TICKS = 200L;

    @Shadow
    @Final
    private List<Identifier> preloadedTextures;

    @Shadow
    @Final
    private List<Skybox> activeSkyboxes;

    @Unique
    private final Map<Identifier, Long> polydium$residentBytes = new HashMap<>();

    @Unique
    private long polydium$totalBytes;

    @Unique
    private final Map<Skybox, List<Identifier>> polydium$deferredSkyboxes = new IdentityHashMap<>();

    @Unique
    private final Object2LongOpenHashMap<Identifier> polydium$lastUsedTick = new Object2LongOpenHashMap<>();

    @Unique
    private long polydium$tick;

    // Nuit uploads every skybox texture on reload, which runs out of video memory on packs with hundreds of skyboxes.
    // Past the budget, a skybox's textures load on tick once it is active, so they are never uploaded inside a render pass.
    @Inject(method = "registerTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$deferPastBudget(Skybox skybox, CallbackInfo ci) {
        if (this.polydium$totalBytes < BUDGET_BYTES)
            return;
        this.polydium$deferredSkyboxes.put(skybox, List.copyOf(polydium$textures(skybox)));
        ci.cancel();
    }

    @Inject(method = "registerTextures", at = @At("TAIL"), require = 0)
    private void polydium$measurePreloaded(Skybox skybox, CallbackInfo ci) {
        for (Identifier texture : polydium$textures(skybox)) {
            this.polydium$lastUsedTick.removeLong(texture);
            if (!this.polydium$residentBytes.containsKey(texture))
                polydium$addResident(texture);
        }
    }

    // A deferred skybox never added its references to preloadedTextures, so Nuit's release would drop a preloaded skybox's reference to a shared texture.
    @Inject(method = "releaseTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$releaseDeferred(Skybox skybox, CallbackInfo ci) {
        List<Identifier> textures = this.polydium$deferredSkyboxes.remove(skybox);
        if (textures == null)
            return;
        for (Identifier texture : textures) {
            if (this.polydium$lastUsedTick.containsKey(texture) && !polydium$isDeferred(texture))
                polydium$unload(texture);
        }
        ci.cancel();
    }

    @Inject(method = "releaseTextures", at = @At("TAIL"), require = 0)
    private void polydium$forgetReleased(Skybox skybox, CallbackInfo ci) {
        for (Identifier texture : polydium$textures(skybox)) {
            if (!this.polydium$lastUsedTick.containsKey(texture) && !this.preloadedTextures.contains(texture))
                polydium$removeResident(texture);
        }
    }

    // ponytail: synchronous decode on the client tick; decode off-thread if the hitch when a large skybox turns on matters
    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void polydium$loadActiveDeferred(CallbackInfo ci) {
        if (this.polydium$deferredSkyboxes.isEmpty())
            return;

        long tick = ++this.polydium$tick;
        for (Skybox skybox : this.activeSkyboxes) {
            List<Identifier> textures = this.polydium$deferredSkyboxes.get(skybox);
            if (textures == null)
                continue;
            for (Identifier texture : textures) {
                boolean preloaded = this.polydium$residentBytes.containsKey(texture) && !this.polydium$lastUsedTick.containsKey(texture);
                if (!preloaded && this.polydium$lastUsedTick.put(texture, tick) == 0L) {
                    Minecraft.getInstance().getTextureManager().getTexture(texture);
                    polydium$addResident(texture);
                }
            }
        }

        if (this.polydium$totalBytes > BUDGET_BYTES && tick % 20L == 0L)
            polydium$evictUnused(tick);
    }

    @Unique
    private void polydium$evictUnused(long tick) {
        List<Identifier> unused = new ArrayList<>();
        for (Object2LongMap.Entry<Identifier> entry : this.polydium$lastUsedTick.object2LongEntrySet()) {
            if (tick - entry.getLongValue() > EVICT_AFTER_TICKS)
                unused.add(entry.getKey());
        }
        unused.sort(Comparator.comparingLong(this.polydium$lastUsedTick::getLong));
        for (Identifier texture : unused) {
            if (this.polydium$totalBytes <= BUDGET_BYTES)
                break;
            polydium$unload(texture);
        }
    }

    @Unique
    private boolean polydium$isDeferred(Identifier texture) {
        for (List<Identifier> textures : this.polydium$deferredSkyboxes.values()) {
            if (textures.contains(texture))
                return true;
        }
        return false;
    }

    @Unique
    private void polydium$unload(Identifier texture) {
        this.polydium$lastUsedTick.removeLong(texture);
        polydium$removeResident(texture);
        Minecraft.getInstance().getTextureManager().release(texture);
    }

    @Unique
    private void polydium$addResident(Identifier texture) {
        long bytes = polydium$bytes(Minecraft.getInstance().getTextureManager(), texture);
        this.polydium$residentBytes.put(texture, bytes);
        this.polydium$totalBytes += bytes;
    }

    @Unique
    private void polydium$removeResident(Identifier texture) {
        Long bytes = this.polydium$residentBytes.remove(texture);
        if (bytes != null)
            this.polydium$totalBytes -= bytes;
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
