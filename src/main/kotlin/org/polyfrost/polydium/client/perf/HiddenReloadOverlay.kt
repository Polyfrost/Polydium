package org.polyfrost.polydium.client.perf

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Overlay

interface HiddenReloadOverlay {
    fun `polydium$passesInput`(): Boolean

    fun `polydium$canHoldFrame`(): Boolean

    fun `polydium$holdFrame`()

    fun `polydium$holdsFrame`(): Boolean

    companion object {
        @JvmStatic fun forInput(overlay: Overlay?): Overlay? = if (overlay is HiddenReloadOverlay && overlay.`polydium$passesInput`()) null else overlay

        @JvmStatic fun current(): HiddenReloadOverlay? = Minecraft.getInstance()./*? if >= 26.2 {*/gui.overlay()/*?} else {*//*getOverlay()*//*?}*/ as? HiddenReloadOverlay

        @JvmStatic fun holdsFrame(): Boolean = current()?.`polydium$holdsFrame`() == true
    }
}
