package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class MixinHideReloadOverlayAtlas {
    @SuppressWarnings("deprecation") // still the API this Minecraft version offers for it
    @Inject(method = "upload", at = @At("TAIL"))
    private void polydium$coverStaleTerrain(CallbackInfo ci) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(((TextureAtlas) (Object) this).location())) return;
        Minecraft minecraft = Minecraft.getInstance();
        Overlay overlay = minecraft./*? if >= 26.2 {*/gui.overlay()/*?} else {*//*getOverlay()*//*?}*/;
        if (overlay instanceof HiddenReloadOverlay hidden) {
            hidden.polydium$coverStaleTerrain();
        }
    }
}
