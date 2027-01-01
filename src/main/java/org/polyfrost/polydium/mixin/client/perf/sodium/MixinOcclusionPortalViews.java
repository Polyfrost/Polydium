package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.8 {
import org.polyfrost.polydium.client.perf.OcclusionCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "qouteall.imm_ptl.core.render.context_management.WorldRenderInfo", remap = false)
public abstract class MixinOcclusionPortalViews {
    @Shadow
    public static boolean isRendering() {
        throw new AssertionError();
    }

    // Views without a portal layer, such as a third person camera behind a portal, draw from the main view's batches.
    @Inject(method = "pushRenderInfo", at = @At("TAIL"))
    private static void polydium$beginNestedView(CallbackInfo ci) {
        OcclusionCuller.beginNestedView(!PortalRenderingInvoker.polydium$isRendering());
    }

    @Inject(method = "popRenderInfo", at = @At("TAIL"))
    private static void polydium$endNestedView(CallbackInfo ci) {
        OcclusionCuller.endNestedView(isRendering());
    }
}
//?}
