package org.polyfrost.polydium.compat;

import eu.midnightdust.blur.Blur;
import eu.midnightdust.blur.config.BlurConfig;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public interface BlurInstantFade {
    void polydium$skipInstantFade();

    static void skipBlurRadius() {
        ((BlurInstantFade) Blur.blurRadiusAnimation).polydium$skipInstantFade();
    }

    static void skipBackgroundAlpha() {
        ((BlurInstantFade) Blur.backgroundAlphaAnimation).polydium$skipInstantFade();
    }

    static boolean canSkip(Screen screen) {
        return !(screen instanceof TitleScreen) && !BlurConfig.forceDisabledScreens.contains(screen.getClass().getCanonicalName());
    }
}
