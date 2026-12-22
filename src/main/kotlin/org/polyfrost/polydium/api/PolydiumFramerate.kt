package org.polyfrost.polydium.api

import org.polyfrost.polydium.client.PolydiumConstants

object PolydiumFramerate {
    /**
     * The framerate limit at and above which Polydium treats the limit as unlimited, in place of vanilla's 260.
     */
    @JvmStatic fun unlimitedCutoff(): Int = PolydiumConstants.UNLIMITED_FRAMERATE_CUTOFF
}
