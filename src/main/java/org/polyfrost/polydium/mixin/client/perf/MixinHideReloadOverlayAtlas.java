package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(TextureAtlas.class)
public abstract class MixinHideReloadOverlayAtlas {
    @Shadow
    private Map<?, TextureAtlasSprite> texturesByName;

    @SuppressWarnings("deprecation") // still the API this Minecraft version offers for it
    @Inject(method = "upload", at = @At("HEAD"))
    private void polydium$holdFrameOverStaleTerrain(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(((TextureAtlas) (Object) this).location())) return;
        HiddenReloadOverlay overlay = HiddenReloadOverlay.current();
        if (overlay != null && overlay.polydium$canHoldFrame() && this.polydium$movesSprites(preparations.regions())) {
            overlay.polydium$holdFrame();
        }
    }

    @Unique
    private boolean polydium$movesSprites(Map<?, TextureAtlasSprite> regions) {
        for (Map.Entry<?, TextureAtlasSprite> entry : this.texturesByName.entrySet()) {
            TextureAtlasSprite before = entry.getValue();
            TextureAtlasSprite after = regions.get(entry.getKey());
            if (after == null || before.getU0() != after.getU0() || before.getU1() != after.getU1()
                    || before.getV0() != after.getV0() || before.getV1() != after.getV1()) {
                return true;
            }
        }
        return false;
    }
}
