package org.polyfrost.polydium.mixin.client.fix;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.ToggleKeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ToggleKeyMapping.class)
public abstract class MixinMouseToggleRestore {
    @ModifyExpressionValue(method = "shouldRestoreStateOnScreenClosed", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/InputConstants$Key;getType()Lcom/mojang/blaze3d/platform/InputConstants$Type;"))
    private InputConstants.Type polydium$restoreAnyKeyType(InputConstants.Type type) {
        //? if >= 26.3 {
        return InputConstants.Type.KEYBOARD;
        //?} else
        /*return InputConstants.Type.KEYSYM;*/
    }
}
//?}
