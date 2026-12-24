package org.polyfrost.polydium.client.fix;

//? if >= 26.4 {
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import org.polyfrost.polydium.mixin.client.fix.AbstractContainerScreenAccessor;

public final class HoveredSlotKeys {
    private static final IntSet SLOT_KEYS = new IntOpenHashSet();

    private HoveredSlotKeys() {
    }

    public static void press(Minecraft minecraft, KeyEvent event) {
        if (actsOnHoveredSlot(minecraft, event))
            SLOT_KEYS.add(event.key());
        else
            SLOT_KEYS.remove(event.key());
    }

    public static boolean isHeld(KeyEvent event) {
        return SLOT_KEYS.contains(event.key());
    }

    private static boolean actsOnHoveredSlot(Minecraft minecraft, KeyEvent event) {
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen) || !minecraft.getLastInputType().isMouse()) {
            return false;
        }
        if (screen.isInputCaptured() || !screen.getMenu().getCarried().isEmpty()) {
            return false;
        }
        if (((AbstractContainerScreenAccessor) screen).polydium$getHoveredSlot() == null) {
            return false;
        }
        Options options = minecraft.options;
        if (options.keySwapOffhand.matches(event) || options.keyDrop.matches(event)) {
            return true;
        }
        if (options.keyPickItem.matches(event) && minecraft.player.hasInfiniteMaterials()) {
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
