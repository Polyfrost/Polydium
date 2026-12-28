package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelManager;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelManager.class)
public abstract class MixinHideReloadOverlayModels {
    /**
     * Terrain meshes point into the replaced block atlas. Vanilla rebuilds them when the whole reload ends, behind its
     * opaque overlay. With the overlay hidden, they have to go before the next frame.
     */
    @Inject(method = "apply", at = @At("TAIL"))
    private void polydium$dropStaleTerrain(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft./*? if >= 26.2 {*/gui.overlay()/*?} else {*//*getOverlay()*//*?}*/ instanceof HiddenReloadOverlay overlay) || !overlay.polydium$passesInput()) {
            return;
        }
        //? if >= 1.21.11 && < 26.1
        /*minecraft.getBlockRenderer().onResourceManagerReload(minecraft.getResourceManager());*/
        minecraft./*? if >= 26.2 {*/levelExtractor/*?} else {*//*levelRenderer*//*?}*/.allChanged();
    }
}
//?}
