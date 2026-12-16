package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyboardHandler.class)
public abstract class MixinKeyboardHotbarInputType {
    @WrapWithCondition(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setLastInputType(Lnet/minecraft/client/InputType;)V"))
    private boolean polydium$keepMouseForSwapKeys(Minecraft minecraft, InputType type, long handle, int action, KeyEvent event) {
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreen<?>) || !minecraft.getLastInputType().isMouse()) {
            return true;
        }
        Options options = minecraft.options;
        if (options.keySwapOffhand.matches(event)) {
            return false;
        }
        for (KeyMapping hotbar : options.keyHotbarSlots) {
            if (hotbar.matches(event)) {
                return false;
            }
        }
        return true;
    }
}
//?}
