package org.polyfrost.polydium.client.perf

import net.minecraft.client.gui.screens.Overlay

interface HiddenReloadOverlay {
    fun `polydium$beforeDraw`()

    fun `polydium$passesInput`(): Boolean

    companion object {
        @JvmStatic fun beforeDraw(overlay: Overlay): Overlay {
            if (overlay is HiddenReloadOverlay) overlay.`polydium$beforeDraw`()
            return overlay
        }

        @JvmStatic fun forInput(overlay: Overlay?): Overlay? = if (overlay is HiddenReloadOverlay && overlay.`polydium$passesInput`()) null else overlay
    }
}
