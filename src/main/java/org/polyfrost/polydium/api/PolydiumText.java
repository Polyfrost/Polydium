package org.polyfrost.polydium.api;

import org.polyfrost.polydium.client.perf.FontGeneration;

public final class PolydiumText {
    private PolydiumText() {
    }

    //update when cache is invalidated
    public static int generation() {
        return FontGeneration.get();
    }
}
