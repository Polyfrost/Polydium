package org.polyfrost.polydium.compat

import org.slf4j.LoggerFactory

object FlashbackImGui {
    // Flashback has no ImGui native for ARM64, and Polydium only adds one for Windows
    @JvmField val AVAILABLE: Boolean = load()

    private fun load(): Boolean {
        try {
            Class.forName("imgui.moulberry90.ImGui")
            return true
        } catch (e: ClassNotFoundException) {
            LoggerFactory.getLogger("Polydium").warn("Flashback's replay editor is unavailable, its ImGui library could not be loaded", e)
            return false
        } catch (e: LinkageError) {
            LoggerFactory.getLogger("Polydium").warn("Flashback's replay editor is unavailable, its ImGui library could not be loaded", e)
            return false
        }
    }
}
