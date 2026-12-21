package org.polyfrost.polydium.compat;

import org.slf4j.LoggerFactory;

public final class FlashbackImGui {
    // Flashback has no ImGui native for ARM64, and Polydium only adds one for Windows
    public static final boolean AVAILABLE = load();

    private FlashbackImGui() {
    }

    private static boolean load() {
        try {
            Class.forName("imgui.moulberry90.ImGui");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            LoggerFactory.getLogger("Polydium").warn("Flashback's replay editor is unavailable, its ImGui library could not be loaded", e);
            return false;
        }
    }
}
