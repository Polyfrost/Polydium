package org.polyfrost.polydium.client.fix

//? if >= 26.4 {
import it.unimi.dsi.fastutil.ints.IntOpenHashSet
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.input.KeyEvent
import org.polyfrost.polydium.mixin.client.fix.AbstractContainerScreenAccessor

object HoveredSlotKeys {
    private val SLOT_KEYS = IntOpenHashSet()

    @JvmStatic fun press(minecraft: Minecraft, event: KeyEvent) {
        if (actsOnHoveredSlot(minecraft, event))
            SLOT_KEYS.add(event.key())
        else
            SLOT_KEYS.remove(event.key())
    }

    @JvmStatic fun isHeld(event: KeyEvent): Boolean = SLOT_KEYS.contains(event.key())

    private fun actsOnHoveredSlot(minecraft: Minecraft, event: KeyEvent): Boolean {
        val screen = minecraft.gui.screen()
        if (screen !is AbstractContainerScreen<*> || !minecraft.lastInputType.isMouse) {
            return false
        }
        if (screen.isInputCaptured || !screen.menu.carried.isEmpty || (screen as AbstractContainerScreenAccessor).`polydium$getHoveredSlot`() == null) {
            return false
        }
        val options = minecraft.options
        return options.keySwapOffhand.matches(event)
            || options.keyDrop.matches(event)
            || (options.keyPickItem.matches(event) && minecraft.player?.hasInfiniteMaterials() == true)
            || options.keyHotbarSlots.any { it.matches(event) }
    }
}
//?}
