package org.polyfrost.polydium.mixin.client.compat.rimulib;

//? if = 1.21.1 || = 1.21.11 || = 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
//? if < 26.3
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.compat.RimulibFov;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if < 26.3 {
@Mixin(value = GameRenderer.class, priority = 500)
//?} else {
/^@Mixin(value = Camera.class, priority = 500)
^///?}
public abstract class MixinRimulibFov {
    //? if = 1.21.1 {
    /^@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private double polydium$applyRimulibFov(double fov, Camera camera, float partialTick, boolean useFovSetting) {
        return RimulibFov.apply((GameRenderer) (Object) this, camera, partialTick, useFovSetting, fov);
    }
    ^///?} else if = 1.21.11 {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float polydium$applyRimulibFov(float fov, Camera camera, float partialTick, boolean useFovSetting) {
        return RimulibFov.apply((GameRenderer) (Object) this, camera, partialTick, useFovSetting, fov);
    }
    //?} else {
    /^@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float polydium$applyRimulibFov(float fov, float partialTick) {
        return RimulibFov.apply((Camera) (Object) this, partialTick, fov);
    }
    ^///?}
}
*///?}
