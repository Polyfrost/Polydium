package org.polyfrost.polydium.client.perf

import net.minecraft.client.gui.screens.Overlay

fun interface HiddenReloadOverlay {
    fun `polydium$passesInput`(): Boolean

    companion object {
        @JvmStatic fun forInput(overlay: Overlay?): Overlay? = if (overlay is HiddenReloadOverlay && overlay.`polydium$passesInput`()) null else overlay
    }
}
