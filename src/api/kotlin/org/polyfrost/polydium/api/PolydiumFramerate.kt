package org.polyfrost.polydium.api

/**
 * What Polydium changes about Minecraft's framerate limit.
 */
public object PolydiumFramerate {
    internal const val UNLIMITED_CUTOFF = 1500

    /**
     * The value of the Max Framerate option, in frames per second, at and above which the limit counts as unlimited. Vanilla uses 260.
     * It never changes while the game runs, so it can be read once, from any thread and at any time.
     *
     * Polydium leaves vanilla's 260 in place while Sodium FPS Cap Fix or Not Enough FPS is installed, but this still returns its own value.
     */
    @JvmStatic public fun unlimitedCutoff(): Int = UNLIMITED_CUTOFF
}
