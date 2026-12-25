package org.polyfrost.polydium.mixin.client.compat.mountopacity;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "dev.microcontrollers.mountopacity.hook.EntityHook", remap = false)
public abstract class MixinMountOpacityAlpha {
    @AllowInjector.OriginalCall(reason = "Replaces Mount Opacity's colour math with vanilla's alpha multiply")
    @WrapOperation(method = "setOpacity(I)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I", remap = true), remap = false)
    private static int polydium$multiplyAlpha(float alpha, float red, float green, float blue, Operation<Integer> original, int color) {
        return ARGB.multiplyAlpha(color, alpha);
    }
}
//?}
