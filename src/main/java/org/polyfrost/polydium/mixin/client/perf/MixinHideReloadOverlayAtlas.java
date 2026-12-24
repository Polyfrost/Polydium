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
    /**
     * Chunk meshes keep pointing into the replaced block atlas until the reload finishes, so no frame may render before that.
     */
    @Inject(method = "upload", at = @At("TAIL"))
    private void polydium$finishReloadBeforeNextFrame(CallbackInfo ci) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(((TextureAtlas) (Object) this).location())) return;
        Minecraft minecraft = Minecraft.getInstance();
        Overlay overlay = minecraft./*? if >= 26.2 {*/gui.overlay()/*?} else {*//*getOverlay()*//*?}*/;
        if (overlay instanceof HiddenReloadOverlay hidden) {
            hidden.polydium$finishBeforeNextFrame();
        }
    }
}
