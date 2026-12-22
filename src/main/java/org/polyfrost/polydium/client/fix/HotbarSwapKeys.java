package org.polyfrost.polydium.client.fix;

//? if >= 26.4 {
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;

public final class HotbarSwapKeys {
    private HotbarSwapKeys() {
    }

    public static boolean keepsMouse(Minecraft minecraft, KeyEvent event) {
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen) || !minecraft.getLastInputType().isMouse()) {
            return false;
        }
        if (screen.isInputCaptured() || !screen.getMenu().getCarried().isEmpty()) {
            return false;
        }
        Options options = minecraft.options;
        if (options.keySwapOffhand.matches(event)) {
            return true;
        }
        for (KeyMapping hotbar : options.keyHotbarSlots) {
            if (hotbar.matches(event)) {
                return true;
            }
        }
        return false;
    }
}
//?}
