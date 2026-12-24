package org.polyfrost.polydium.client.perf;

import net.minecraft.client.gui.screens.Overlay;
import org.jetbrains.annotations.Nullable;

public interface HiddenReloadOverlay {
    boolean polydium$passesInput();

    void polydium$finishBeforeNextFrame();

    static @Nullable Overlay forInput(@Nullable Overlay overlay) {
        return overlay instanceof HiddenReloadOverlay hidden && hidden.polydium$passesInput() ? null : overlay;
    }
}
