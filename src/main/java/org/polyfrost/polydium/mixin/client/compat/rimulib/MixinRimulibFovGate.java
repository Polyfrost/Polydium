package org.polyfrost.polydium.mixin.client.compat.rimulib;

//? if = 1.21.1 || = 1.21.11 || = 26.3 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.Camera;
//? if < 26.3
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.compat.RimulibFov;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if < 26.3 {
@Mixin(value = GameRenderer.class, priority = 1500)
//?} else {
/^@Mixin(value = Camera.class, priority = 1500)
^///?}
public abstract class MixinRimulibFovGate {
    //? if < 26.3 {
    @TargetHandler(mixin = "cyou.rimuru.rimulib.client.mixin.GameRendererMixin", name = "rimulib$cinematicFov")
    //?} else {
    /^@TargetHandler(mixin = "cyou.rimuru.rimulib.client.mixin.CameraMixin", name = "rimulib$cinematicFov")
    ^///?}
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    //? if = 1.21.1 {
    /^private void polydium$onlyFromModifyReturn(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Double> fov, CallbackInfo ci) {
        if (RimulibFov.active() && !RimulibFov.CALLBACK_ID.equals(fov.getId())) {
            ci.cancel();
        }
    }
    ^///?} else if = 1.21.11 {
    private void polydium$onlyFromModifyReturn(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> fov, CallbackInfo ci) {
        if (RimulibFov.active() && !RimulibFov.CALLBACK_ID.equals(fov.getId())) {
            ci.cancel();
        }
    }
    //?} else {
    /^private void polydium$onlyFromModifyReturn(float partialTick, CallbackInfoReturnable<Float> fov, CallbackInfo ci) {
        if (RimulibFov.active() && !RimulibFov.CALLBACK_ID.equals(fov.getId())) {
            ci.cancel();
        }
    }
    ^///?}
}
*///?}
