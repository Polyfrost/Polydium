package org.polyfrost.polydium.mixin.client.compat.rimulib;

//? if = 1.21.1 || = 1.21.11 || = 26.3 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if < 26.3 {
import net.minecraft.client.renderer.GameRenderer;
//?} else {
/^import net.minecraft.client.Camera;
^///?}

//? if < 26.3 {
@Mixin(value = GameRenderer.class, priority = 1500)
//?} else {
/^@Mixin(value = Camera.class, priority = 1500)
^///?}
public abstract class MixinRimulibFov {
    //? if < 26.3 {
    @TargetHandler(mixin = "cyou.rimuru.rimulib.client.mixin.GameRendererMixin", name = "rimulib$cinematicFov")
    //?} else {
    /^@TargetHandler(mixin = "cyou.rimuru.rimulib.client.mixin.CameraMixin", name = "rimulib$cinematicFov")
    ^///?}
    // setReturnValue cancels the FOV method, which skips every FOV modifier applied after Rimulib's (e.g. Zoomify).
    // Only let it through when a stage or cutscene actually changes the FOV.
    @WrapWithCondition(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;setReturnValue(Ljava/lang/Object;)V"), require = 0, expect = 0)
    private boolean polydium$onlySetChangedFov(CallbackInfoReturnable<?> cir, Object fov) {
        return ((Number) fov).floatValue() != ((Number) cir.getReturnValue()).floatValue();
    }
}
*///?}
