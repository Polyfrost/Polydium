package org.polyfrost.polydium.api;

//? if >= 1.21.8
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.polyfrost.polydium.client.perf.FontGeneration;
import org.polyfrost.polydium.client.perf.PreparedTextCache;

public final class PolydiumText {
    private PolydiumText() {
    }

    //update when cache is invalidated
    public static int generation() {
        return FontGeneration.get();
    }

    //? if >= 1.21.8 {
    public static boolean isCached(Font.PreparedText text) {
        return PreparedTextCache.held(text);
    }
    //?}

    public interface Immutable extends FormattedCharSequence {
    }
}
