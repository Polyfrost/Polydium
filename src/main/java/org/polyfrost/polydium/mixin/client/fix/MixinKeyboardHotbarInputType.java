package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.polyfrost.polydium.client.fix.HoveredSlotKeys;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class MixinKeyboardHotbarInputType {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void polydium$checkSlotKey(long handle, int action, KeyEvent event, CallbackInfo ci) {
        if (action == InputConstants.PRESS)
            HoveredSlotKeys.press(this.minecraft, event);
    }

    @WrapWithCondition(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setLastInputType(Lnet/minecraft/client/InputType;)V"))
    private boolean polydium$keepMouseForSwapKeys(Minecraft minecraft, InputType type, long handle, int action, KeyEvent event) {
        return !HoveredSlotKeys.isHeld(event);
    }
}
//?}
