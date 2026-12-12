package org.polyfrost.polydium.api;

import org.polyfrost.polydium.client.PolydiumConstants;

public final class PolydiumFramerate {
    private PolydiumFramerate() {
    }

    /** The framerate limit at and above which Polydium treats the limit as unlimited, in place of vanilla's 260. */
    public static int unlimitedCutoff() {
        return PolydiumConstants.UNLIMITED_FRAMERATE_CUTOFF;
    }
}
