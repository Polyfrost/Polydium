package org.polyfrost.polydium.client.perf

import net.minecraft.client.gui.screens.Overlay

interface HiddenReloadOverlay {
    fun `polydium$passesInput`(): Boolean

    fun `polydium$coverStaleTerrain`()

    companion object {
        @JvmStatic fun forInput(overlay: Overlay?): Overlay? = if (overlay is HiddenReloadOverlay && overlay.`polydium$passesInput`()) null else overlay
    }
}
