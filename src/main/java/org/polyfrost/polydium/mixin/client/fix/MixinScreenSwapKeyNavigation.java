package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.4 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.polyfrost.polydium.client.fix.HoveredSlotKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Screen.class)
public abstract class MixinScreenSwapKeyNavigation {
    @ModifyVariable(method = "keyPressed", at = @At("STORE"))
    private FocusNavigationEvent polydium$skipNavigationForSwapKeys(FocusNavigationEvent navigationEvent, KeyEvent event) {
        return navigationEvent != null && HoveredSlotKeys.keepsMouse(Minecraft.getInstance(), event, false) ? null : navigationEvent;
    }
}
//?}
